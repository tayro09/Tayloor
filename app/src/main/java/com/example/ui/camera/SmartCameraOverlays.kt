package com.example.ui.camera

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.BodyLandmarkIds
import com.example.domain.CalibrationMode
import com.example.domain.PoseFeedbackCode
import com.example.domain.PosePoint
import com.example.domain.PoseQualityAssessment
import com.example.i18n.AppStrings
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyDeep
import com.google.mlkit.vision.pose.Pose

fun extractRawPoseMaps(pose: Pose): Pair<Map<Int, PosePoint>, Map<Int, Float>> {
    val points = mutableMapOf<Int, PosePoint>()
    val likelihoods = mutableMapOf<Int, Float>()
    pose.allPoseLandmarks.forEach { lm ->
        points[lm.landmarkType] = PosePoint(lm.position.x, lm.position.y)
        likelihoods[lm.landmarkType] = lm.inFrameLikelihood
    }
    return points to likelihoods
}

fun feedbackMessageFor(code: PoseFeedbackCode, strings: AppStrings): String = when (code) {
    PoseFeedbackCode.SEARCHING -> strings.poseSearching
    PoseFeedbackCode.FULL_BODY_MISSING -> strings.poseFeedbackFullBody
    PoseFeedbackCode.TOO_CLOSE -> strings.poseFeedbackTooClose
    PoseFeedbackCode.TOO_FAR -> strings.poseFeedbackTooFar
    PoseFeedbackCode.NOT_CENTERED -> strings.poseFeedbackNotCentered
    PoseFeedbackCode.TILTED_POSTURE -> strings.poseFeedbackTilted
    PoseFeedbackCode.TURN_SIDEWAYS -> strings.poseFeedbackTurnSideways
    PoseFeedbackCode.FACE_FRONT -> strings.poseFeedbackFaceFront
    PoseFeedbackCode.HOLD_STILL -> strings.poseFeedbackHoldStill
    PoseFeedbackCode.READY -> strings.poseDetectedReady
}

@Composable
fun SmartBodyGuideOverlay(
    landmarks: Map<Int, PosePoint>,
    likelihoods: Map<Int, Float>,
    assessment: PoseQualityAssessment,
    expectSideView: Boolean,
    calibrationMode: CalibrationMode,
    referencePixelLength: Float,
    showSilhouetteGuide: Boolean = true,
    modifier: Modifier = Modifier
) {
    val frameColor by animateColorAsState(
        targetValue = when {
            assessment.isReadyToCapture -> Color(0xFF4ADE80)
            assessment.isFullBodyVisible -> Color(0xFFFBBF24)
            else -> GoldPrimary
        },
        animationSpec = tween(260),
        label = "frame_color"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w / 2f

        val dashed = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)

        // 1. Center vertical plumb line for posture alignment
        drawLine(
            color = frameColor.copy(alpha = 0.25f),
            start = Offset(cx, h * 0.06f),
            end = Offset(cx, h * 0.94f),
            strokeWidth = 2f,
            pathEffect = dashed
        )

        // 2. Head & feet target horizontal markers
        val topGuideY = h * 0.08f
        val botGuideY = h * 0.91f
        drawLine(
            color = frameColor.copy(alpha = 0.40f),
            start = Offset(w * 0.28f, topGuideY),
            end = Offset(w * 0.72f, topGuideY),
            strokeWidth = 2.5f,
            pathEffect = dashed
        )
        drawLine(
            color = frameColor.copy(alpha = 0.40f),
            start = Offset(w * 0.28f, botGuideY),
            end = Offset(w * 0.72f, botGuideY),
            strokeWidth = 2.5f,
            pathEffect = dashed
        )

        // 3. Corner framing brackets
        val pad = 22f
        val arm = 36f
        // Top-left
        drawLine(frameColor, Offset(pad, pad), Offset(pad + arm, pad), strokeWidth = 5f, cap = StrokeCap.Round)
        drawLine(frameColor, Offset(pad, pad), Offset(pad, pad + arm), strokeWidth = 5f, cap = StrokeCap.Round)
        // Top-right
        drawLine(frameColor, Offset(w - pad, pad), Offset(w - pad - arm, pad), strokeWidth = 5f, cap = StrokeCap.Round)
        drawLine(frameColor, Offset(w - pad, pad), Offset(w - pad, pad + arm), strokeWidth = 5f, cap = StrokeCap.Round)
        // Bottom-left
        drawLine(frameColor, Offset(pad, h - pad), Offset(pad + arm, h - pad), strokeWidth = 5f, cap = StrokeCap.Round)
        drawLine(frameColor, Offset(pad, h - pad), Offset(pad, h - pad - arm), strokeWidth = 5f, cap = StrokeCap.Round)
        // Bottom-right
        drawLine(frameColor, Offset(w - pad, h - pad), Offset(w - pad - arm, h - pad), strokeWidth = 5f, cap = StrokeCap.Round)
        drawLine(frameColor, Offset(w - pad, h - pad), Offset(w - pad, h - pad - arm), strokeWidth = 5f, cap = StrokeCap.Round)

        // 4. Subtle human silhouette target guide (front vs side)
        if (showSilhouetteGuide && !assessment.isFullBodyVisible) {
            val guideColor = Color.White.copy(alpha = 0.28f)
            val headR = h * 0.048f
            val headCy = h * 0.145f
            drawCircle(
                color = guideColor,
                radius = headR,
                center = Offset(cx, headCy),
                style = Stroke(width = 3f, cap = StrokeCap.Round, pathEffect = dashed)
            )
            val bodyW = if (expectSideView) w * 0.11f else w * 0.20f
            val shoulderY = h * 0.22f
            val waistY = h * 0.45f
            val hipY = h * 0.54f
            val silhouette = Path().apply {
                moveTo(cx - bodyW, shoulderY)
                lineTo(cx + bodyW, shoulderY)
                lineTo(cx + bodyW * 0.78f, waistY)
                lineTo(cx + bodyW * 0.92f, hipY)
                lineTo(cx + bodyW * 0.65f, h * 0.89f)
                lineTo(cx + bodyW * 0.12f, h * 0.89f)
                lineTo(cx, hipY + h * 0.04f)
                lineTo(cx - bodyW * 0.12f, h * 0.89f)
                lineTo(cx - bodyW * 0.65f, h * 0.89f)
                lineTo(cx - bodyW * 0.92f, hipY)
                lineTo(cx - bodyW * 0.78f, waistY)
                close()
            }
            drawPath(
                path = silhouette,
                color = guideColor,
                style = Stroke(width = 3f, pathEffect = dashed)
            )
        }

        // 5. Live smoothed pose skeleton with confidence-colored joints
        val boneColor = if (assessment.isReadyToCapture) Color(0xFF4ADE80) else GoldPrimary
        BodyLandmarkIds.SKELETON_EDGES.forEach { (startId, endId) ->
            val a = landmarks[startId] ?: return@forEach
            val b = landmarks[endId] ?: return@forEach
            val confA = likelihoods[startId] ?: 0f
            val confB = likelihoods[endId] ?: 0f
            if (confA >= 0.35f && confB >= 0.35f) {
                val alpha = ((confA + confB) / 2f).coerceIn(0.4f, 1f)
                drawLine(
                    color = boneColor.copy(alpha = alpha * 0.92f),
                    start = Offset(a.x, a.y),
                    end = Offset(b.x, b.y),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Shoulder & Hip level indicator lines
        val lShoulder = landmarks[BodyLandmarkIds.LEFT_SHOULDER]
        val rShoulder = landmarks[BodyLandmarkIds.RIGHT_SHOULDER]
        if (lShoulder != null && rShoulder != null && !expectSideView) {
            val midY = (lShoulder.y + rShoulder.y) / 2f
            drawLine(
                color = if (assessment.isPostureStraight) Color(0xFF4ADE80).copy(alpha = 0.65f) else Color(0xFFF97316).copy(alpha = 0.75f),
                start = Offset(minOf(lShoulder.x, rShoulder.x) - 24f, midY),
                end = Offset(maxOf(lShoulder.x, rShoulder.x) + 24f, midY),
                strokeWidth = 2.5f,
                pathEffect = dashed
            )
        }

        landmarks.forEach { (id, pt) ->
            if (id in setOf(
                    BodyLandmarkIds.NOSE,
                    BodyLandmarkIds.LEFT_SHOULDER, BodyLandmarkIds.RIGHT_SHOULDER,
                    BodyLandmarkIds.LEFT_ELBOW, BodyLandmarkIds.RIGHT_ELBOW,
                    BodyLandmarkIds.LEFT_WRIST, BodyLandmarkIds.RIGHT_WRIST,
                    BodyLandmarkIds.LEFT_HIP, BodyLandmarkIds.RIGHT_HIP,
                    BodyLandmarkIds.LEFT_KNEE, BodyLandmarkIds.RIGHT_KNEE,
                    BodyLandmarkIds.LEFT_ANKLE, BodyLandmarkIds.RIGHT_ANKLE
                )
            ) {
                val conf = likelihoods[id] ?: 0f
                if (conf >= 0.35f) {
                    val dotColor = when {
                        conf >= 0.75f -> Color(0xFF4ADE80)
                        conf >= 0.50f -> GoldPrimary
                        else -> Color(0xFFF97316)
                    }
                    drawCircle(
                        color = dotColor.copy(alpha = 0.32f),
                        radius = 13f,
                        center = Offset(pt.x, pt.y)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 6f,
                        center = Offset(pt.x, pt.y)
                    )
                }
            }
        }

        // 6. Real-proportion calibration overlay (Bank Card 8.56:5.40 or Fixed Tape 100cm)
        when (calibrationMode) {
            CalibrationMode.BANK_CARD -> {
                val cardW = referencePixelLength.coerceIn(60f, w * 0.85f)
                val cardH = cardW * (5.40f / 8.56f)
                val left = cx - cardW / 2f
                val top = h * 0.74f - cardH / 2f
                drawRoundRect(
                    color = Color(0xFF4ADE80).copy(alpha = 0.14f),
                    topLeft = Offset(left, top),
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                drawRoundRect(
                    color = Color(0xFF4ADE80),
                    topLeft = Offset(left, top),
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(14f, 14f),
                    style = Stroke(width = 4f, pathEffect = dashed)
                )
            }
            CalibrationMode.FIXED_TAPE -> {
                val tapeH = referencePixelLength.coerceIn(80f, h * 0.82f)
                val x = w * 0.14f
                val top = (h - tapeH) / 2f
                val bot = top + tapeH
                drawLine(Color(0xFF4ADE80), Offset(x, top), Offset(x, bot), strokeWidth = 5f)
                for (i in 0..10) {
                    val ty = top + (tapeH * i / 10f)
                    val tick = if (i % 5 == 0) 20f else 11f
                    drawLine(Color(0xFF4ADE80), Offset(x - tick / 2f, ty), Offset(x + tick / 2f, ty), strokeWidth = 3f)
                }
            }
            CalibrationMode.KNOWN_HEIGHT -> Unit
        }
    }
}

@Composable
fun CountdownShutterRing(
    progress: Float,
    secondsLeft: Int,
    modifier: Modifier = Modifier
) {
    val animProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 280f),
        label = "countdown_progress"
    )
    Box(
        modifier = modifier
            .size(96.dp)
            .clip(CircleShape)
            .background(NavyDeep.copy(alpha = 0.72f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            drawArc(
                color = Color.White.copy(alpha = 0.25f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = 8f, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color(0xFF4ADE80),
                startAngle = -90f,
                sweepAngle = 360f * animProgress,
                useCenter = false,
                style = Stroke(width = 8f, cap = StrokeCap.Round)
            )
        }
        Text(
            text = secondsLeft.coerceAtLeast(1).toString(),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

@Composable
fun CaptureChecklistBar(
    assessment: PoseQualityAssessment,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CheckPill(strings.checkFullBody, assessment.isFullBodyVisible)
        CheckPill(strings.checkDistance, assessment.isDistanceGood)
        CheckPill(strings.checkPosture, assessment.isPostureStraight)
        CheckPill(strings.checkAngle, assessment.isOrientationCorrect)
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = NavyDeep.copy(alpha = 0.85f)
        ) {
            Text(
                text = "${strings.qualityScoreLabel}: ${assessment.confidenceScore}%",
                style = MaterialTheme.typography.labelSmall,
                color = if (assessment.confidenceScore >= 75) Color(0xFF86EFAC) else GoldPrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun CheckPill(label: String, ok: Boolean) {
    val bg = if (ok) EmeraldSuccess.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    val fg = if (ok) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = if (ok) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
fun CapturedViewThumbnailCard(
    title: String,
    bitmap: Bitmap?,
    qualityScore: Int?,
    isCaptured: Boolean,
    retakeLabel: String,
    onRetake: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = if (isCaptured) 1.5.dp else 1.dp,
                color = if (isCaptured) EmeraldSuccess else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(14.dp)
            ),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = if (isCaptured) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (isCaptured) EmeraldSuccess else GoldPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                if (isCaptured && qualityScore != null) {
                    Text(
                        text = "$qualityScore%",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldSuccess,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (isCaptured) {
                IconButton(onClick = onRetake) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = retakeLabel,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
