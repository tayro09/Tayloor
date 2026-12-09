package com.example.domain

import com.example.data.local.ClientEntity
import com.example.data.local.MeasurementEntity
import com.example.data.local.OrderEntity
import com.example.data.local.PaymentEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class ClientBalanceSummary(
    val client: ClientEntity,
    val totalBilled: Double,
    val totalPaid: Double,
    val remainingDebt: Double,
    val orderCount: Int
)

data class MonthlyRevenuePoint(
    val label: String,
    val amount: Double
)

data class DashboardMetrics(
    val totalMarketDebt: Double,
    val todayIncome: Double,
    val monthIncome: Double,
    val overdueOrders: List<OrderEntity>,
    val upcomingOrders: List<OrderEntity>,
    val topClients: List<ClientBalanceSummary>,
    val monthlyRevenue: List<MonthlyRevenuePoint>
)

enum class CalibrationMode {
    BANK_CARD, // 8.56 cm x 5.40 cm
    KNOWN_HEIGHT,
    FIXED_TAPE // 100 cm vertical marker
}

data class PosePoint(val x: Float, val y: Float)

data class PoseFrameMetrics(
    val bodyPixelHeight: Float,
    val shoulderPixelWidth: Float,
    val sleevePixelLength: Float,
    val legPixelLength: Float,
    val chestPixelSpan: Float,
    val waistPixelSpan: Float,
    val hipPixelSpan: Float
)

data class EstimatedBodyMeasurements(
    val totalLengthCm: Double,
    val shoulderCm: Double,
    val chestCm: Double,
    val waistCm: Double,
    val hipCm: Double,
    val sleeveLengthCm: Double,
    val trouserLengthCm: Double,
    val cmPerPixel: Double
)

object TailorCalculations {

    fun cmToInch(cm: Double): Double = (cm / 2.54 * 10.0).roundToInt() / 10.0

    fun inchToCm(inch: Double): Double = (inch * 2.54 * 10.0).roundToInt() / 10.0

    fun formatMeasurement(cm: Double, useInches: Boolean): String {
        val value = if (useInches) cmToInch(cm) else (cm * 10.0).roundToInt() / 10.0
        return if (value == 0.0) "" else if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
    }

    fun formatCurrency(amount: Double, currency: String): String {
        val rounded = amount.roundToInt()
        val formatted = String.format(Locale.US, "%,d", rounded)
        return "$formatted $currency"
    }

    fun formatDate(millis: Long): String {
        return SimpleDateFormat("yyyy/MM/dd", Locale.getDefault()).format(Date(millis))
    }

    fun computeClientBalances(
        clients: List<ClientEntity>,
        orders: List<OrderEntity>,
        payments: List<PaymentEntity>
    ): List<ClientBalanceSummary> {
        val ordersByClient = orders.groupBy { it.clientId }
        val paymentsByClient = payments.groupBy { it.clientId }
        return clients.map { client ->
            val clientOrders = ordersByClient[client.id].orEmpty()
            val clientPayments = paymentsByClient[client.id].orEmpty()
            val billed = clientOrders.sumOf { it.sellingPrice }
            val paid = clientPayments.sumOf { it.amount }
            val debt = (billed - paid).coerceAtLeast(0.0)
            ClientBalanceSummary(
                client = client,
                totalBilled = billed,
                totalPaid = paid,
                remainingDebt = debt,
                orderCount = clientOrders.size
            )
        }
    }

    fun computeDashboardMetrics(
        clients: List<ClientEntity>,
        orders: List<OrderEntity>,
        payments: List<PaymentEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): DashboardMetrics {
        val balances = computeClientBalances(clients, orders, payments)
        val totalDebt = balances.sumOf { it.remainingDebt }

        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val todayYear = cal.get(Calendar.YEAR)
        val todayDay = cal.get(Calendar.DAY_OF_YEAR)
        val currentMonth = cal.get(Calendar.MONTH)

        var todayIncome = 0.0
        var monthIncome = 0.0
        val paymentCal = Calendar.getInstance()
        payments.forEach { payment ->
            paymentCal.timeInMillis = payment.paidAt
            val py = paymentCal.get(Calendar.YEAR)
            val pm = paymentCal.get(Calendar.MONTH)
            val pd = paymentCal.get(Calendar.DAY_OF_YEAR)
            if (py == todayYear && pd == todayDay) {
                todayIncome += payment.amount
            }
            if (py == todayYear && pm == currentMonth) {
                monthIncome += payment.amount
            }
        }

        val threeDaysLater = nowMillis + 3 * 86_400_000L
        val activeOrders = orders.filter { it.status != "DELIVERED" }
        val overdue = activeOrders.filter { it.deliveryDate < nowMillis }
        val upcoming = activeOrders.filter {
            val deliveryNear = it.deliveryDate in nowMillis..threeDaysLater
            val fittingNear = it.fittingDate != null && it.fittingDate in nowMillis..threeDaysLater
            deliveryNear || fittingNear
        }

        val topClients = balances.sortedByDescending { it.totalBilled }.take(4)

        val monthFormatter = SimpleDateFormat("MM/yy", Locale.US)
        val monthlyPoints = (5 downTo 0).map { offset ->
            val targetCal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.MONTH, -offset)
            }
            val tYear = targetCal.get(Calendar.YEAR)
            val tMonth = targetCal.get(Calendar.MONTH)
            val sum = payments.filter { p ->
                paymentCal.timeInMillis = p.paidAt
                paymentCal.get(Calendar.YEAR) == tYear && paymentCal.get(Calendar.MONTH) == tMonth
            }.sumOf { it.amount }
            MonthlyRevenuePoint(
                label = monthFormatter.format(targetCal.time),
                amount = sum
            )
        }

        return DashboardMetrics(
            totalMarketDebt = totalDebt,
            todayIncome = todayIncome,
            monthIncome = monthIncome,
            overdueOrders = overdue,
            upcomingOrders = upcoming,
            topClients = topClients,
            monthlyRevenue = monthlyPoints
        )
    }

    /**
     * Ramanujan approximation for ellipse perimeter given width (front) and depth (side) in cm.
     */
    fun estimateCircumference(frontWidthCm: Double, sideDepthCm: Double): Double {
        val a = (frontWidthCm / 2.0).coerceAtLeast(1.0)
        val b = (sideDepthCm / 2.0).coerceAtLeast(1.0)
        val h = ((a - b) * (a - b)) / ((a + b) * (a + b))
        val perimeter = PI * (a + b) * (1.0 + (3.0 * h) / (10.0 + sqrt(4.0 - 3.0 * h)))
        return (perimeter * 10.0).roundToInt() / 10.0
    }

    fun estimateBodyMeasurements(
        frontFrame: PoseFrameMetrics,
        sideFrame: PoseFrameMetrics?,
        calibrationMode: CalibrationMode,
        realHeightCm: Double,
        referencePixelLength: Float
    ): EstimatedBodyMeasurements {
        val safeFrontHeight = frontFrame.bodyPixelHeight.coerceAtLeast(100f)
        val cmPerPixel = when (calibrationMode) {
            CalibrationMode.KNOWN_HEIGHT -> realHeightCm / safeFrontHeight.toDouble()
            CalibrationMode.BANK_CARD -> 8.56 / referencePixelLength.coerceAtLeast(20f).toDouble()
            CalibrationMode.FIXED_TAPE -> 100.0 / referencePixelLength.coerceAtLeast(40f).toDouble()
        }

        val heightCm = (safeFrontHeight * cmPerPixel * 10.0).roundToInt() / 10.0
        val shoulderCm = (frontFrame.shoulderPixelWidth * cmPerPixel * 1.06 * 10.0).roundToInt() / 10.0
        val sleeveCm = (frontFrame.sleevePixelLength * cmPerPixel * 1.03 * 10.0).roundToInt() / 10.0
        val trouserCm = (frontFrame.legPixelLength * cmPerPixel * 1.04 * 10.0).roundToInt() / 10.0

        val chestFrontCm = frontFrame.chestPixelSpan * cmPerPixel
        val waistFrontCm = frontFrame.waistPixelSpan * cmPerPixel
        val hipFrontCm = frontFrame.hipPixelSpan * cmPerPixel

        val sideScale = if (sideFrame != null && sideFrame.bodyPixelHeight > 80f) {
            (heightCm / sideFrame.bodyPixelHeight)
        } else {
            cmPerPixel
        }

        // If side frame was captured, use true side depth; otherwise use ergonomic depth ratio (0.68..0.74)
        val chestDepthCm = if (sideFrame != null) (sideFrame.chestPixelSpan * sideScale * 0.85).coerceIn(16.0, 38.0) else chestFrontCm * 0.72
        val waistDepthCm = if (sideFrame != null) (sideFrame.waistPixelSpan * sideScale * 0.82).coerceIn(14.0, 36.0) else waistFrontCm * 0.70
        val hipDepthCm = if (sideFrame != null) (sideFrame.hipPixelSpan * sideScale * 0.85).coerceIn(16.0, 40.0) else hipFrontCm * 0.75

        val chestCm = estimateCircumference(chestFrontCm, chestDepthCm)
        val waistCm = estimateCircumference(waistFrontCm, waistDepthCm)
        val hipCm = estimateCircumference(hipFrontCm, hipDepthCm)

        return EstimatedBodyMeasurements(
            totalLengthCm = (heightCm * 0.82 * 10.0).roundToInt() / 10.0,
            shoulderCm = shoulderCm,
            chestCm = chestCm,
            waistCm = waistCm,
            hipCm = hipCm,
            sleeveLengthCm = sleeveCm,
            trouserLengthCm = trouserCm,
            cmPerPixel = cmPerPixel
        )
    }

    fun buildPoseMetricsFromPoints(
        nose: PosePoint,
        leftShoulder: PosePoint,
        rightShoulder: PosePoint,
        leftElbow: PosePoint,
        rightElbow: PosePoint,
        leftWrist: PosePoint,
        rightWrist: PosePoint,
        leftHip: PosePoint,
        rightHip: PosePoint,
        leftKnee: PosePoint,
        rightKnee: PosePoint,
        leftAnkle: PosePoint,
        rightAnkle: PosePoint
    ): PoseFrameMetrics {
        val shoulderWidth = hypot(
            (leftShoulder.x - rightShoulder.x).toDouble(),
            (leftShoulder.y - rightShoulder.y).toDouble()
        ).toFloat()

        val hipWidth = hypot(
            (leftHip.x - rightHip.x).toDouble(),
            (leftHip.y - rightHip.y).toDouble()
        ).toFloat()

        val avgAnkleY = (leftAnkle.y + rightAnkle.y) / 2f
        val estimatedTopHeadY = nose.y - shoulderWidth * 0.35f
        val bodyHeight = abs(avgAnkleY - estimatedTopHeadY).coerceAtLeast(120f)

        val leftArm = hypot(
            (leftShoulder.x - leftElbow.x).toDouble(),
            (leftShoulder.y - leftElbow.y).toDouble()
        ) + hypot(
            (leftElbow.x - leftWrist.x).toDouble(),
            (leftElbow.y - leftWrist.y).toDouble()
        )
        val rightArm = hypot(
            (rightShoulder.x - rightElbow.x).toDouble(),
            (rightShoulder.y - rightElbow.y).toDouble()
        ) + hypot(
            (rightElbow.x - rightWrist.x).toDouble(),
            (rightElbow.y - rightWrist.y).toDouble()
        )
        val sleeveLen = ((leftArm + rightArm) / 2.0).toFloat()

        val leftLeg = hypot(
            (leftHip.x - leftKnee.x).toDouble(),
            (leftHip.y - leftKnee.y).toDouble()
        ) + hypot(
            (leftKnee.x - leftAnkle.x).toDouble(),
            (leftKnee.y - leftAnkle.y).toDouble()
        )
        val rightLeg = hypot(
            (rightHip.x - rightKnee.x).toDouble(),
            (rightHip.y - rightKnee.y).toDouble()
        ) + hypot(
            (rightKnee.x - rightAnkle.x).toDouble(),
            (rightKnee.y - rightAnkle.y).toDouble()
        )
        val legLen = ((leftLeg + rightLeg) / 2.0).toFloat()

        return PoseFrameMetrics(
            bodyPixelHeight = bodyHeight,
            shoulderPixelWidth = shoulderWidth,
            sleevePixelLength = sleeveLen,
            legPixelLength = legLen,
            chestPixelSpan = shoulderWidth * 0.92f,
            waistPixelSpan = (shoulderWidth * 0.45f + hipWidth * 0.55f),
            hipPixelSpan = hipWidth * 1.18f
        )
    }

    fun defaultTemplateFor(category: String, template: String, clientId: Long): MeasurementEntity {
        return when (category) {
            "WOMEN" -> MeasurementEntity(
                clientId = clientId,
                category = category,
                garmentTemplate = template,
                totalLength = 148.0,
                shoulder = 39.0,
                chest = 94.0,
                waist = 76.0,
                hip = 102.0,
                sleeveLength = 60.0,
                armCircumference = 30.0,
                wrist = 16.0,
                neck = 35.0,
                backLength = 40.0
            )
            "KIDS" -> MeasurementEntity(
                clientId = clientId,
                category = category,
                garmentTemplate = template,
                totalLength = 95.0,
                shoulder = 31.0,
                chest = 68.0,
                waist = 60.0,
                hip = 72.0,
                sleeveLength = 42.0,
                armCircumference = 22.0,
                wrist = 14.0,
                neck = 29.0,
                backLength = 30.0,
                trouserLength = 68.0
            )
            else -> MeasurementEntity(
                clientId = clientId,
                category = category,
                garmentTemplate = template,
                totalLength = 76.0,
                shoulder = 46.0,
                chest = 102.0,
                waist = 88.0,
                hip = 100.0,
                sleeveLength = 63.0,
                armCircumference = 34.0,
                wrist = 17.5,
                neck = 40.0,
                backLength = 44.0,
                trouserLength = 104.0,
                thigh = 58.0,
                knee = 42.0,
                ankleHem = 36.0,
                crotchRise = 27.0
            )
        }
    }
}
