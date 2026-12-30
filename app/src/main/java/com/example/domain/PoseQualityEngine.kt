package com.example.domain

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

enum class CaptureStep {
    FRONT,
    SIDE,
    DONE
}

enum class PoseFeedbackCode {
    SEARCHING,
    FULL_BODY_MISSING,
    TOO_CLOSE,
    TOO_FAR,
    NOT_CENTERED,
    TILTED_POSTURE,
    TURN_SIDEWAYS,
    FACE_FRONT,
    HOLD_STILL,
    READY
}

data class PoseQualityAssessment(
    val isFullBodyVisible: Boolean,
    val isCentered: Boolean,
    val isDistanceGood: Boolean,
    val isPostureStraight: Boolean,
    val isOrientationCorrect: Boolean,
    val isStable: Boolean,
    val confidenceScore: Int,
    val bodyHeightFraction: Float,
    val shoulderTiltDeg: Float,
    val orientationRatio: Float,
    val feedbackCode: PoseFeedbackCode,
    val isReadyToCapture: Boolean
)

/**
 * Pure Kotlin landmark IDs matching ML Kit PoseLandmark constants so the engine
 * stays JVM unit-testable without requiring Android runtime classes.
 */
object BodyLandmarkIds {
    const val NOSE = 0
    const val LEFT_EYE = 2
    const val RIGHT_EYE = 5
    const val LEFT_EAR = 7
    const val RIGHT_EAR = 8
    const val LEFT_SHOULDER = 11
    const val RIGHT_SHOULDER = 12
    const val LEFT_ELBOW = 13
    const val RIGHT_ELBOW = 14
    const val LEFT_WRIST = 15
    const val RIGHT_WRIST = 16
    const val LEFT_HIP = 23
    const val RIGHT_HIP = 24
    const val LEFT_KNEE = 25
    const val RIGHT_KNEE = 26
    const val LEFT_ANKLE = 27
    const val RIGHT_ANKLE = 28

    val SKELETON_EDGES: List<Pair<Int, Int>> = listOf(
        LEFT_SHOULDER to RIGHT_SHOULDER,
        LEFT_SHOULDER to LEFT_ELBOW,
        LEFT_ELBOW to LEFT_WRIST,
        RIGHT_SHOULDER to RIGHT_ELBOW,
        RIGHT_ELBOW to RIGHT_WRIST,
        LEFT_SHOULDER to LEFT_HIP,
        RIGHT_SHOULDER to RIGHT_HIP,
        LEFT_HIP to RIGHT_HIP,
        LEFT_HIP to LEFT_KNEE,
        LEFT_KNEE to LEFT_ANKLE,
        RIGHT_HIP to RIGHT_KNEE,
        RIGHT_KNEE to RIGHT_ANKLE
    )
}

/**
 * Exponential Moving Average smoother for 2D pose landmarks.
 * Prevents frame-to-frame skeleton jitter and reports motion stability.
 */
class PoseLandmarkSmoother(
    private val alpha: Float = 0.35f,
    private val maxJitterFraction: Float = 0.018f
) {
    private val smoothed = mutableMapOf<Int, PosePoint>()
    private var lastAvgMotionFraction: Float = 1f

    val averageMotionFraction: Float
        get() = lastAvgMotionFraction

    fun isStable(): Boolean = smoothed.isNotEmpty() && lastAvgMotionFraction <= maxJitterFraction

    fun reset() {
        smoothed.clear()
        lastAvgMotionFraction = 1f
    }

    fun update(
        rawLandmarks: Map<Int, PosePoint>,
        viewportHeight: Float
    ): Map<Int, PosePoint> {
        if (rawLandmarks.isEmpty()) {
            lastAvgMotionFraction = 1f
            return emptyMap()
        }
        val safeH = viewportHeight.coerceAtLeast(1f)
        var totalDelta = 0f
        var count = 0

        val keysToRemove = smoothed.keys - rawLandmarks.keys
        keysToRemove.forEach { smoothed.remove(it) }

        rawLandmarks.forEach { (id, pt) ->
            val prev = smoothed[id]
            if (prev == null) {
                smoothed[id] = pt
                totalDelta += safeH * 0.05f
            } else {
                val dx = pt.x - prev.x
                val dy = pt.y - prev.y
                totalDelta += hypot(dx.toDouble(), dy.toDouble()).toFloat()
                // Adaptive alpha: move faster for deliberate large motion, smoother when still
                val normDist = hypot(dx.toDouble(), dy.toDouble()).toFloat() / safeH
                val effectiveAlpha = if (normDist > 0.06f) 0.65f else alpha
                smoothed[id] = PosePoint(
                    x = prev.x + dx * effectiveAlpha,
                    y = prev.y + dy * effectiveAlpha
                )
            }
            count++
        }

        lastAvgMotionFraction = if (count > 0) (totalDelta / count) / safeH else 1f
        return smoothed.toMap()
    }
}

/**
 * Smooths single scalar values (e.g. virtual try-on overlay scale/position/rotation)
 * using EMA while handling angle wrap-around properly.
 */
class TransformSmoother(private val alpha: Float = 0.28f) {
    var centerX: Float = 0f
        private set
    var centerY: Float = 0f
        private set
    var scale: Float = 1f
        private set
    var rotationDeg: Float = 0f
        private set
    private var initialized = false

    fun reset() {
        initialized = false
    }

    fun update(targetCx: Float, targetCy: Float, targetScale: Float, targetRotDeg: Float) {
        if (!initialized) {
            centerX = targetCx
            centerY = targetCy
            scale = targetScale
            rotationDeg = targetRotDeg
            initialized = true
            return
        }
        centerX += (targetCx - centerX) * alpha
        centerY += (targetCy - centerY) * alpha
        scale += (targetScale - scale) * alpha
        var deltaAngle = targetRotDeg - rotationDeg
        while (deltaAngle > 180f) deltaAngle -= 360f
        while (deltaAngle < -180f) deltaAngle += 360f
        rotationDeg += deltaAngle * alpha
    }
}

/**
 * Collects recent stable PoseFrameMetrics and averages them to suppress single-frame noise.
 */
class PoseMetricsAccumulator(private val maxSamples: Int = 8) {
    private val samples = ArrayDeque<PoseFrameMetrics>()

    val sampleCount: Int
        get() = samples.size

    fun clear() {
        samples.clear()
    }

    fun add(metrics: PoseFrameMetrics) {
        if (samples.size >= maxSamples) {
            samples.removeFirst()
        }
        samples.addLast(metrics)
    }

    fun averageOrNull(): PoseFrameMetrics? {
        if (samples.isEmpty()) return null
        fun avgOf(selector: (PoseFrameMetrics) -> Float): Float {
            val values = samples.map(selector).sorted()
            // Trimmed mean when enough samples exist to drop outliers
            return if (values.size >= 5) {
                values.subList(1, values.size - 1).average().toFloat()
            } else {
                values.average().toFloat()
            }
        }
        return PoseFrameMetrics(
            bodyPixelHeight = avgOf { it.bodyPixelHeight },
            shoulderPixelWidth = avgOf { it.shoulderPixelWidth },
            sleevePixelLength = avgOf { it.sleevePixelLength },
            legPixelLength = avgOf { it.legPixelLength },
            chestPixelSpan = avgOf { it.chestPixelSpan },
            waistPixelSpan = avgOf { it.waistPixelSpan },
            hipPixelSpan = avgOf { it.hipPixelSpan }
        )
    }
}

object PoseQualityEngine {

    private const val CORE_MIN_LIKELIHOOD = 0.50f
    private const val LIMB_MIN_LIKELIHOOD = 0.40f

    fun assessPoseQuality(
        landmarks: Map<Int, PosePoint>,
        likelihoods: Map<Int, Float>,
        viewportWidth: Float,
        viewportHeight: Float,
        expectSideView: Boolean,
        isStable: Boolean = true
    ): PoseQualityAssessment {
        val safeW = viewportWidth.coerceAtLeast(1f)
        val safeH = viewportHeight.coerceAtLeast(1f)

        val nose = landmarks[BodyLandmarkIds.NOSE]
        val lShoulder = landmarks[BodyLandmarkIds.LEFT_SHOULDER]
        val rShoulder = landmarks[BodyLandmarkIds.RIGHT_SHOULDER]
        val lHip = landmarks[BodyLandmarkIds.LEFT_HIP]
        val rHip = landmarks[BodyLandmarkIds.RIGHT_HIP]
        val lKnee = landmarks[BodyLandmarkIds.LEFT_KNEE]
        val rKnee = landmarks[BodyLandmarkIds.RIGHT_KNEE]
        val lAnkle = landmarks[BodyLandmarkIds.LEFT_ANKLE]
        val rAnkle = landmarks[BodyLandmarkIds.RIGHT_ANKLE]

        fun ok(id: Int, threshold: Float): Boolean = (likelihoods[id] ?: 0f) >= threshold

        val hasCore = nose != null &&
            lShoulder != null && rShoulder != null &&
            lHip != null && rHip != null &&
            ok(BodyLandmarkIds.NOSE, CORE_MIN_LIKELIHOOD) &&
            ok(BodyLandmarkIds.LEFT_SHOULDER, CORE_MIN_LIKELIHOOD) &&
            ok(BodyLandmarkIds.RIGHT_SHOULDER, CORE_MIN_LIKELIHOOD) &&
            ok(BodyLandmarkIds.LEFT_HIP, CORE_MIN_LIKELIHOOD) &&
            ok(BodyLandmarkIds.RIGHT_HIP, CORE_MIN_LIKELIHOOD)

        if (!hasCore || nose == null || lShoulder == null || rShoulder == null || lHip == null || rHip == null) {
            return PoseQualityAssessment(
                isFullBodyVisible = false,
                isCentered = false,
                isDistanceGood = false,
                isPostureStraight = false,
                isOrientationCorrect = false,
                isStable = false,
                confidenceScore = 0,
                bodyHeightFraction = 0f,
                shoulderTiltDeg = 0f,
                orientationRatio = 0f,
                feedbackCode = PoseFeedbackCode.SEARCHING,
                isReadyToCapture = false
            )
        }

        val hasKnees = (lKnee != null && ok(BodyLandmarkIds.LEFT_KNEE, LIMB_MIN_LIKELIHOOD)) ||
            (rKnee != null && ok(BodyLandmarkIds.RIGHT_KNEE, LIMB_MIN_LIKELIHOOD))
        val hasAnkles = (lAnkle != null && ok(BodyLandmarkIds.LEFT_ANKLE, LIMB_MIN_LIKELIHOOD)) ||
            (rAnkle != null && ok(BodyLandmarkIds.RIGHT_ANKLE, LIMB_MIN_LIKELIHOOD))

        val lowestAnkleY = when {
            lAnkle != null && rAnkle != null && ok(BodyLandmarkIds.LEFT_ANKLE, LIMB_MIN_LIKELIHOOD) && ok(BodyLandmarkIds.RIGHT_ANKLE, LIMB_MIN_LIKELIHOOD) ->
                (lAnkle.y + rAnkle.y) / 2f
            lAnkle != null && ok(BodyLandmarkIds.LEFT_ANKLE, LIMB_MIN_LIKELIHOOD) -> lAnkle.y
            rAnkle != null && ok(BodyLandmarkIds.RIGHT_ANKLE, LIMB_MIN_LIKELIHOOD) -> rAnkle.y
            else -> null
        }

        val shoulderWidth = hypot(
            (lShoulder.x - rShoulder.x).toDouble(),
            (lShoulder.y - rShoulder.y).toDouble()
        ).toFloat()
        val shoulderCy = (lShoulder.y + rShoulder.y) / 2f
        val hipCy = (lHip.y + rHip.y) / 2f
        val torsoHeight = abs(hipCy - shoulderCy).coerceAtLeast(1f)

        val orientationRatio = shoulderWidth / torsoHeight

        val headTopY = nose.y - torsoHeight * 0.24f
        val bodyInsideY = lowestAnkleY != null &&
            headTopY >= safeH * 0.01f &&
            lowestAnkleY <= safeH * 0.99f

        val isFullBodyVisible = hasKnees && hasAnkles && bodyInsideY
        val bodyHeightFraction = if (lowestAnkleY != null) {
            ((lowestAnkleY - headTopY) / safeH).coerceIn(0f, 1.5f)
        } else {
            0f
        }

        val isDistanceGood = isFullBodyVisible && bodyHeightFraction in 0.48f..0.92f
        val isTooClose = isFullBodyVisible && bodyHeightFraction > 0.92f
        val isTooFar = isFullBodyVisible && bodyHeightFraction < 0.48f

        val bodyCx = ((lShoulder.x + rShoulder.x) + (lHip.x + rHip.x)) / 4f
        val isCentered = bodyCx in (safeW * 0.24f)..(safeW * 0.76f)

        // Normalize shoulder tilt angle relative to horizontal (-90..90 deg)
        val rawTilt = Math.toDegrees(
            atan2((rShoulder.y - lShoulder.y).toDouble(), (rShoulder.x - lShoulder.x).toDouble())
        ).toFloat()
        val shoulderTiltDeg = when {
            rawTilt > 90f -> rawTilt - 180f
            rawTilt < -90f -> rawTilt + 180f
            else -> rawTilt
        }

        val isOrientationCorrect = if (expectSideView) {
            // Side view: shoulders overlap horizontally so width/torso ratio is narrow
            orientationRatio <= 0.56f
        } else {
            // Front view: both shoulders spread clearly across frame
            orientationRatio >= 0.48f
        }

        val isPostureStraight = if (expectSideView) {
            // In side profile, check torso leans close to vertical
            val bodyLeanDeg = Math.toDegrees(
                atan2(
                    ((lShoulder.x + rShoulder.x) / 2f - (lHip.x + rHip.x) / 2f).toDouble(),
                    torsoHeight.toDouble()
                )
            ).toFloat()
            abs(bodyLeanDeg) <= 16f
        } else {
            abs(shoulderTiltDeg) <= 12f
        }

        // Compute confidence percentage from landmark likelihoods & checks
        val keyIds = listOf(
            BodyLandmarkIds.NOSE,
            BodyLandmarkIds.LEFT_SHOULDER,
            BodyLandmarkIds.RIGHT_SHOULDER,
            BodyLandmarkIds.LEFT_HIP,
            BodyLandmarkIds.RIGHT_HIP,
            BodyLandmarkIds.LEFT_KNEE,
            BodyLandmarkIds.RIGHT_KNEE,
            BodyLandmarkIds.LEFT_ANKLE,
            BodyLandmarkIds.RIGHT_ANKLE
        )
        val avgLikelihood = keyIds.map { likelihoods[it] ?: 0f }.average().toFloat()
        val checkBonus = (if (isFullBodyVisible) 20 else 0) +
            (if (isDistanceGood) 15 else 0) +
            (if (isCentered) 10 else 0) +
            (if (isPostureStraight) 10 else 0) +
            (if (isOrientationCorrect) 10 else 0)
        val confidenceScore = ((avgLikelihood * 35f) + checkBonus).roundToInt().coerceIn(0, 100)

        val feedbackCode = when {
            !isFullBodyVisible -> PoseFeedbackCode.FULL_BODY_MISSING
            !isCentered -> PoseFeedbackCode.NOT_CENTERED
            isTooClose -> PoseFeedbackCode.TOO_CLOSE
            isTooFar -> PoseFeedbackCode.TOO_FAR
            !isOrientationCorrect -> if (expectSideView) PoseFeedbackCode.TURN_SIDEWAYS else PoseFeedbackCode.FACE_FRONT
            !isPostureStraight -> PoseFeedbackCode.TILTED_POSTURE
            !isStable -> PoseFeedbackCode.HOLD_STILL
            else -> PoseFeedbackCode.READY
        }

        val isReady = isFullBodyVisible &&
            isCentered &&
            isDistanceGood &&
            isPostureStraight &&
            isOrientationCorrect &&
            isStable

        return PoseQualityAssessment(
            isFullBodyVisible = isFullBodyVisible,
            isCentered = isCentered,
            isDistanceGood = isDistanceGood,
            isPostureStraight = isPostureStraight,
            isOrientationCorrect = isOrientationCorrect,
            isStable = isStable,
            confidenceScore = confidenceScore,
            bodyHeightFraction = bodyHeightFraction,
            shoulderTiltDeg = shoulderTiltDeg,
            orientationRatio = orientationRatio,
            feedbackCode = feedbackCode,
            isReadyToCapture = isReady
        )
    }

    /**
     * Builds reliable PoseFrameMetrics from smoothed landmarks, only falling back carefully
     * when optional wrist/elbow landmarks are missing — never collapsing leg length to zero silently.
     */
    fun buildMetricsSafely(landmarks: Map<Int, PosePoint>): PoseFrameMetrics? {
        val nose = landmarks[BodyLandmarkIds.NOSE] ?: return null
        val lShoulder = landmarks[BodyLandmarkIds.LEFT_SHOULDER] ?: return null
        val rShoulder = landmarks[BodyLandmarkIds.RIGHT_SHOULDER] ?: return null
        val lHip = landmarks[BodyLandmarkIds.LEFT_HIP] ?: return null
        val rHip = landmarks[BodyLandmarkIds.RIGHT_HIP] ?: return null
        val lAnkle = landmarks[BodyLandmarkIds.LEFT_ANKLE] ?: landmarks[BodyLandmarkIds.RIGHT_ANKLE] ?: return null
        val rAnkle = landmarks[BodyLandmarkIds.RIGHT_ANKLE] ?: landmarks[BodyLandmarkIds.LEFT_ANKLE] ?: return null

        val lKnee = landmarks[BodyLandmarkIds.LEFT_KNEE] ?: PosePoint(
            (lHip.x + lAnkle.x) / 2f,
            (lHip.y + lAnkle.y) / 2f
        )
        val rKnee = landmarks[BodyLandmarkIds.RIGHT_KNEE] ?: PosePoint(
            (rHip.x + rAnkle.x) / 2f,
            (rHip.y + rAnkle.y) / 2f
        )
        val lElbow = landmarks[BodyLandmarkIds.LEFT_ELBOW] ?: PosePoint(
            lShoulder.x,
            (lShoulder.y + lHip.y) / 2f
        )
        val rElbow = landmarks[BodyLandmarkIds.RIGHT_ELBOW] ?: PosePoint(
            rShoulder.x,
            (rShoulder.y + rHip.y) / 2f
        )
        val lWrist = landmarks[BodyLandmarkIds.LEFT_WRIST] ?: PosePoint(lElbow.x, lHip.y)
        val rWrist = landmarks[BodyLandmarkIds.RIGHT_WRIST] ?: PosePoint(rElbow.x, rHip.y)

        return TailorCalculations.buildPoseMetricsFromPoints(
            nose = nose,
            leftShoulder = lShoulder,
            rightShoulder = rShoulder,
            leftElbow = lElbow,
            rightElbow = rElbow,
            leftWrist = lWrist,
            rightWrist = rWrist,
            leftHip = lHip,
            rightHip = rHip,
            leftKnee = lKnee,
            rightKnee = rKnee,
            leftAnkle = lAnkle,
            rightAnkle = rAnkle
        )
    }
}
