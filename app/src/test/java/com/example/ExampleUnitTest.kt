package com.example

import com.example.data.local.CatalogModelEntity
import com.example.data.local.ClientEntity
import com.example.data.local.OrderEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.MeasurementEntity
import com.example.domain.BodyLandmarkIds
import com.example.domain.CalibrationMode
import com.example.domain.PoseFeedbackCode
import com.example.domain.PoseFrameMetrics
import com.example.domain.PoseLandmarkSmoother
import com.example.domain.PoseMetricsAccumulator
import com.example.domain.PosePoint
import com.example.domain.PoseQualityEngine
import com.example.domain.TailorCalculations
import com.example.domain.TransformSmoother
import com.example.ui.studio.PatternDraftingEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun `cm to inch conversion round trips accurately`() {
        val inches = TailorCalculations.cmToInch(100.0)
        assertEquals(39.4, inches, 0.1)
        val cm = TailorCalculations.inchToCm(39.4)
        assertEquals(100.1, cm, 0.2)
    }

    @Test
    fun `client balance and order profit compute accurately`() {
        val client = ClientEntity(id = 1L, name = "Test", phone = "+213555000111")
        val order = OrderEntity(
            id = 10L,
            clientId = 1L,
            garmentType = "Suit",
            deliveryDate = System.currentTimeMillis() + 86_400_000L,
            fabricCost = 5000.0,
            laborCost = 3000.0,
            sellingPrice = 15000.0
        )
        val payment = PaymentEntity(id = 20L, clientId = 1L, orderId = 10L, amount = 6000.0)
        assertEquals(8000.0, order.totalCost, 0.01)
        assertEquals(7000.0, order.profit, 0.01)

        val balances = TailorCalculations.computeClientBalances(listOf(client), listOf(order), listOf(payment))
        assertEquals(9000.0, balances.first().remainingDebt, 0.01)
    }

    @Test
    fun `catalog model preserves dress showcase metadata`() {
        val model = CatalogModelEntity(
            title = "فستان سهرة كحلي",
            category = "DRESS",
            featuredOnHome = true
        )
        assertEquals("DRESS", model.category)
        assertTrue(model.featuredOnHome)
    }

    @Test
    fun `camera pose measurement estimates circumferences`() {
        val front = PoseFrameMetrics(860f, 220f, 305f, 490f, 165f, 140f, 175f)
        val side = PoseFrameMetrics(860f, 100f, 290f, 485f, 135f, 115f, 145f)
        val est = TailorCalculations.estimateBodyMeasurements(
            frontFrame = front,
            sideFrame = side,
            calibrationMode = CalibrationMode.KNOWN_HEIGHT,
            realHeightCm = 172.0,
            referencePixelLength = 0f
        )
        assertTrue(est.shoulderCm in 40.0..55.0)
        assertTrue(est.chestCm in 80.0..120.0)
    }

    @Test
    fun `pattern drafting engine computes dress cutting specs from client measurement`() {
        val m = MeasurementEntity(
            clientId = 1L,
            category = "WOMEN",
            garmentTemplate = "DRESS",
            totalLength = 148.0,
            shoulder = 40.0,
            chest = 96.0,
            waist = 76.0,
            hip = 104.0,
            sleeveLength = 60.0,
            armCircumference = 30.0,
            wrist = 16.0,
            neck = 36.0,
            backLength = 41.0
        )
        val spec = PatternDraftingEngine.computePatternSpec(
            garmentCut = "DRESS",
            measurement = m,
            bodyType = "FEMALE",
            lengthStyle = "FLOOR"
        )
        assertFalse(spec.usingStandardFallback)
        assertFalse(spec.includeTrouserBlock)
        assertEquals(25.5, spec.quarterChestCm, 0.1) // 96/4 + 1.5
        assertEquals(22.5, spec.quarterWaistCm, 0.1) // 76/4 + 1.0 + 2.5 dart
        assertTrue(spec.hemHalfWidthCm > spec.quarterHipCm) // flared dress hem
        assertTrue(spec.estimatedFabricMeters >= 3.0)
    }

    @Test
    fun `pattern drafting engine computes suit with trouser block and fallback`() {
        val spec = PatternDraftingEngine.computePatternSpec(
            garmentCut = "SUIT",
            measurement = null,
            bodyType = "MALE"
        )
        assertTrue(spec.usingStandardFallback)
        assertTrue(spec.includeTrouserBlock)
        assertTrue(spec.trouserLengthCm >= 100.0)
        assertTrue(spec.sleeveCapHeightCm > 10.0)
        assertTrue(spec.estimatedFabricMeters >= 2.5)
    }

    private fun sampleStandingPose(
        shoulderSpread: Float = 150f,
        ankleY: Float = 860f,
        tiltY: Float = 0f,
        shiftX: Float = 0f
    ): Pair<Map<Int, PosePoint>, Map<Int, Float>> {
        val cx = 270f + shiftX
        val pts = mapOf(
            BodyLandmarkIds.NOSE to PosePoint(cx, 180f),
            BodyLandmarkIds.LEFT_SHOULDER to PosePoint(cx - shoulderSpread / 2f, 260f),
            BodyLandmarkIds.RIGHT_SHOULDER to PosePoint(cx + shoulderSpread / 2f, 260f + tiltY),
            BodyLandmarkIds.LEFT_HIP to PosePoint(cx - 55f, 490f),
            BodyLandmarkIds.RIGHT_HIP to PosePoint(cx + 55f, 490f),
            BodyLandmarkIds.LEFT_KNEE to PosePoint(cx - 50f, 680f),
            BodyLandmarkIds.RIGHT_KNEE to PosePoint(cx + 50f, 680f),
            BodyLandmarkIds.LEFT_ANKLE to PosePoint(cx - 48f, ankleY),
            BodyLandmarkIds.RIGHT_ANKLE to PosePoint(cx + 48f, ankleY)
        )
        val liks = pts.keys.associateWith { 0.92f }
        return pts to liks
    }

    @Test
    fun `pose quality engine detects ready front pose and rejects tilted or missing ankles`() {
        val (goodPts, goodLiks) = sampleStandingPose()
        val ready = PoseQualityEngine.assessPoseQuality(goodPts, goodLiks, 540f, 1000f, expectSideView = false, isStable = true)
        assertTrue(ready.isReadyToCapture)
        assertEquals(PoseFeedbackCode.READY, ready.feedbackCode)
        assertTrue(ready.confidenceScore >= 80)

        // Missing ankles
        val noAnklesPts = goodPts - BodyLandmarkIds.LEFT_ANKLE - BodyLandmarkIds.RIGHT_ANKLE
        val noAnklesLiks = goodLiks - BodyLandmarkIds.LEFT_ANKLE - BodyLandmarkIds.RIGHT_ANKLE
        val missingRes = PoseQualityEngine.assessPoseQuality(noAnklesPts, noAnklesLiks, 540f, 1000f, expectSideView = false)
        assertFalse(missingRes.isFullBodyVisible)
        assertEquals(PoseFeedbackCode.FULL_BODY_MISSING, missingRes.feedbackCode)

        // Tilted shoulders
        val (tiltedPts, tiltedLiks) = sampleStandingPose(tiltY = 48f)
        val tiltedRes = PoseQualityEngine.assessPoseQuality(tiltedPts, tiltedLiks, 540f, 1000f, expectSideView = false)
        assertFalse(tiltedRes.isPostureStraight)
        assertEquals(PoseFeedbackCode.TILTED_POSTURE, tiltedRes.feedbackCode)

        // Wrong orientation for side view
        val sideFail = PoseQualityEngine.assessPoseQuality(goodPts, goodLiks, 540f, 1000f, expectSideView = true)
        assertFalse(sideFail.isOrientationCorrect)
        assertEquals(PoseFeedbackCode.TURN_SIDEWAYS, sideFail.feedbackCode)

        // Narrow shoulders for valid side view
        val (sidePts, sideLiks) = sampleStandingPose(shoulderSpread = 45f)
        val sideOk = PoseQualityEngine.assessPoseQuality(sidePts, sideLiks, 540f, 1000f, expectSideView = true, isStable = true)
        assertTrue(sideOk.isReadyToCapture)
    }

    @Test
    fun `pose smoother stabilizes jitter and accumulator trims outliers`() {
        val smoother = PoseLandmarkSmoother(alpha = 0.35f, maxJitterFraction = 0.02f)
        val (pts, _) = sampleStandingPose()
        smoother.update(pts, 1000f)
        assertFalse(smoother.isStable())
        repeat(8) { smoother.update(pts, 1000f) }
        assertTrue(smoother.isStable())

        val transform = TransformSmoother(alpha = 0.5f)
        transform.update(0f, 0f, 1f, 179f)
        transform.update(0f, 0f, 1f, -179f)
        assertTrue(kotlin.math.abs(transform.rotationDeg) > 170f)

        val acc = PoseMetricsAccumulator(maxSamples = 6)
        repeat(4) { acc.add(PoseFrameMetrics(800f, 200f, 300f, 450f, 150f, 130f, 160f)) }
        acc.add(PoseFrameMetrics(1200f, 500f, 300f, 450f, 150f, 130f, 160f)) // outlier high
        acc.add(PoseFrameMetrics(400f, 80f, 300f, 450f, 150f, 130f, 160f))   // outlier low
        val avg = acc.averageOrNull()!!
        assertEquals(800f, avg.bodyPixelHeight, 0.5f)
        assertEquals(200f, avg.shoulderPixelWidth, 0.5f)
    }
}
