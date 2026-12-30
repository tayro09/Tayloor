package com.example.ui.studio

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import com.example.data.local.MeasurementEntity
import com.example.domain.TailorCalculations
import com.example.i18n.AppStrings
import kotlin.math.roundToInt

data class PatternSpec(
    val garmentCut: String,
    val bodyType: String,
    val usingStandardFallback: Boolean,
    val resolvedMeasurement: MeasurementEntity,
    val seamAllowanceCm: Double,
    val quarterChestCm: Double,
    val quarterWaistCm: Double,
    val quarterHipCm: Double,
    val halfShoulderCm: Double,
    val armholeDepthCm: Double,
    val neckWidthCm: Double,
    val neckFrontDropCm: Double,
    val neckBackDropCm: Double,
    val backLengthCm: Double,
    val totalLengthCm: Double,
    val hemHalfWidthCm: Double,
    val sleeveLengthCm: Double,
    val sleeveCapHeightCm: Double,
    val bicepHalfCm: Double,
    val wristHalfCm: Double,
    val includeTrouserBlock: Boolean,
    val trouserLengthCm: Double,
    val crotchRiseCm: Double,
    val thighHalfCm: Double,
    val kneeHalfCm: Double,
    val ankleHalfCm: Double,
    val estimatedFabricMeters: Double
)

object PatternDraftingEngine {

    private fun round1(v: Double): Double = (v * 10.0).roundToInt() / 10.0

    fun formatDim(cm: Double, useInches: Boolean, unitLabel: String): String {
        val value = if (useInches) TailorCalculations.cmToInch(cm) else round1(cm)
        val numStr = if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
        return "$numStr $unitLabel"
    }

    fun computePatternSpec(
        garmentCut: String,
        measurement: MeasurementEntity?,
        bodyType: String,
        lengthStyle: String = "STANDARD",
        sleeveStyle: String = "LONG",
        collarStyle: String = "ROYAL"
    ): PatternSpec {
        val normalizedCategory = when {
            bodyType == "CHILD" -> "KIDS"
            garmentCut in listOf("DRESS", "CAFTAN", "ABAYA", "SKIRT") || bodyType == "FEMALE" -> "WOMEN"
            else -> "MEN"
        }
        val fallbackTemplate = TailorCalculations.defaultTemplateFor(
            category = normalizedCategory,
            template = garmentCut,
            clientId = measurement?.clientId ?: 0L
        )

        val raw = measurement ?: fallbackTemplate
        fun pick(actual: Double, fallback: Double): Double = if (actual > 0.0) actual else fallback

        val baseTotalLen = when (garmentCut) {
            "DRESS", "CAFTAN", "ABAYA", "JELLABA" -> {
                val base = pick(raw.totalLength, if (normalizedCategory == "KIDS") 95.0 else 144.0)
                when (lengthStyle) {
                    "SHORT" -> (base * 0.62).coerceAtLeast(60.0)
                    "KNEE" -> (base * 0.74).coerceAtLeast(85.0)
                    "FLOOR" -> base.coerceAtLeast(138.0)
                    else -> base
                }
            }
            "SUIT" -> pick(raw.totalLength, if (normalizedCategory == "KIDS") 55.0 else 75.0).coerceAtMost(88.0)
            "SHIRT" -> pick(raw.totalLength, if (normalizedCategory == "KIDS") 52.0 else 74.0).coerceAtMost(85.0)
            else -> pick(raw.totalLength, fallbackTemplate.totalLength)
        }

        val chest = pick(raw.chest, fallbackTemplate.chest)
        val waist = pick(raw.waist, fallbackTemplate.waist)
        val hip = pick(raw.hip, fallbackTemplate.hip)
        val shoulder = pick(raw.shoulder, fallbackTemplate.shoulder)
        val neck = pick(raw.neck, fallbackTemplate.neck)
        val backLen = pick(raw.backLength, fallbackTemplate.backLength)
        val armCirc = pick(raw.armCircumference, fallbackTemplate.armCircumference)
        val wrist = pick(raw.wrist, fallbackTemplate.wrist)
        val rawSleeve = pick(raw.sleeveLength, fallbackTemplate.sleeveLength)
        val sleeveLen = when (sleeveStyle) {
            "SLEEVELESS" -> 0.0
            "SHORT" -> (rawSleeve * 0.42).coerceAtLeast(18.0)
            else -> rawSleeve
        }

        val trouserLen = pick(raw.trouserLength, if (normalizedCategory == "KIDS") 68.0 else 104.0)
        val crotchRise = pick(raw.crotchRise, if (normalizedCategory == "KIDS") 21.0 else 27.0)
        val thigh = pick(raw.thigh, chest * 0.56)
        val knee = pick(raw.knee, chest * 0.41)
        val ankleHem = pick(raw.ankleHem, chest * 0.35)

        val resolved = MeasurementEntity(
            id = raw.id,
            clientId = raw.clientId,
            category = raw.category,
            garmentTemplate = garmentCut,
            recordedAt = raw.recordedAt,
            source = raw.source,
            totalLength = round1(baseTotalLen),
            shoulder = round1(shoulder),
            chest = round1(chest),
            waist = round1(waist),
            hip = round1(hip),
            sleeveLength = round1(sleeveLen),
            armCircumference = round1(armCirc),
            wrist = round1(wrist),
            neck = round1(neck),
            backLength = round1(backLen),
            trouserLength = round1(trouserLen),
            thigh = round1(thigh),
            knee = round1(knee),
            ankleHem = round1(ankleHem),
            crotchRise = round1(crotchRise),
            notes = raw.notes
        )

        val isLooseGarment = garmentCut in setOf("CAFTAN", "ABAYA", "JELLABA")
        val isDress = garmentCut == "DRESS"
        val isSuit = garmentCut == "SUIT"

        val chestEase = when {
            isLooseGarment -> 3.0
            isSuit -> 2.5
            isDress -> 1.5
            else -> 2.0
        }
        val waistEase = when {
            isLooseGarment -> 3.0
            isSuit -> 1.5
            else -> 1.0
        }
        val dartAllowance = if (isDress || isSuit) 2.5 else if (isLooseGarment) 0.0 else 1.5
        val hipEase = if (isLooseGarment) 3.5 else 2.0

        val quarterChest = round1(chest / 4.0 + chestEase)
        val quarterWaist = round1(waist / 4.0 + waistEase + dartAllowance)
        val quarterHip = round1(hip / 4.0 + hipEase)
        val halfShoulder = round1(shoulder / 2.0)

        val armholeDepth = round1((chest / 8.0 + if (normalizedCategory == "KIDS") 7.5 else 10.5).coerceIn(14.0, 29.0))
        val neckWidth = round1((neck / 6.0 + 0.6).coerceIn(4.8, 9.0))
        val neckFrontDrop = round1(
            when (collarStyle) {
                "V_NECK", "NOTCH_LAPEL", "SHAWL" -> neckWidth + 5.5
                else -> neckWidth + 1.5
            }
        )
        val neckBackDrop = round1((neckWidth * 0.34).coerceIn(1.8, 3.0))

        val hemHalfWidth = round1(
            when {
                isDress -> quarterHip * 1.45
                garmentCut in setOf("CAFTAN", "ABAYA") -> quarterHip * 1.38
                garmentCut == "JELLABA" -> quarterHip * 1.24
                else -> quarterHip * 1.02
            }
        )

        val sleeveCap = round1((armCirc / 3.0 + 2.2).coerceIn(8.5, 17.5))
        val bicepHalf = round1(armCirc / 2.0 + 2.2)
        val wristHalf = round1(
            if (sleeveStyle == "FLARED") (wrist / 2.0 + 6.5) else (wrist / 2.0 + 1.8)
        )

        val includeTrouser = isSuit || garmentCut == "TROUSERS"

        val baseFabricCm = when {
            isSuit -> baseTotalLen * 1.35 + trouserLen + sleeveLen * 0.6 + 35.0
            isDress || isLooseGarment -> baseTotalLen * 2.0 + sleeveLen + 25.0
            else -> baseTotalLen * 1.35 + sleeveLen + 20.0
        }
        val estimatedMeters = ((baseFabricCm / 100.0) * 10.0).roundToInt() / 10.0

        return PatternSpec(
            garmentCut = garmentCut,
            bodyType = bodyType,
            usingStandardFallback = measurement == null,
            resolvedMeasurement = resolved,
            seamAllowanceCm = 1.5,
            quarterChestCm = quarterChest,
            quarterWaistCm = quarterWaist,
            quarterHipCm = quarterHip,
            halfShoulderCm = halfShoulder,
            armholeDepthCm = armholeDepth,
            neckWidthCm = neckWidth,
            neckFrontDropCm = neckFrontDrop,
            neckBackDropCm = neckBackDrop,
            backLengthCm = round1(backLen),
            totalLengthCm = round1(baseTotalLen),
            hemHalfWidthCm = hemHalfWidth,
            sleeveLengthCm = round1(sleeveLen),
            sleeveCapHeightCm = sleeveCap,
            bicepHalfCm = bicepHalf,
            wristHalfCm = wristHalf,
            includeTrouserBlock = includeTrouser,
            trouserLengthCm = round1(trouserLen),
            crotchRiseCm = round1(crotchRise),
            thighHalfCm = round1(thigh / 2.0 + 2.0),
            kneeHalfCm = round1(knee / 2.0 + 1.5),
            ankleHalfCm = round1(ankleHem / 2.0 + 1.0),
            estimatedFabricMeters = estimatedMeters.coerceAtLeast(1.2)
        )
    }

    fun renderPatternBitmap(
        spec: PatternSpec,
        strings: AppStrings,
        useInches: Boolean,
        strokes: List<DrawStroke> = emptyList(),
        width: Int = 1080,
        height: Int = 1320
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawPatternToCanvas(
            canvas = canvas,
            width = width.toFloat(),
            height = height.toFloat(),
            spec = spec,
            strings = strings,
            useInches = useInches,
            strokes = strokes
        )
        return bmp
    }

    fun drawPatternToCanvas(
        canvas: Canvas,
        width: Float,
        height: Float,
        spec: PatternSpec,
        strings: AppStrings,
        useInches: Boolean,
        strokes: List<DrawStroke> = emptyList()
    ) {
        val unitLabel = if (useInches) strings.unitInch else strings.unitCm

        // 1. Blueprint Background & Grid
        val bgPaint = Paint().apply {
            color = android.graphics.Color.parseColor("#102036")
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, width, height, bgPaint)

        val minorGridPaint = Paint().apply {
            color = android.graphics.Color.argb(38, 160, 196, 238)
            strokeWidth = 1f
        }
        val majorGridPaint = Paint().apply {
            color = android.graphics.Color.argb(72, 201, 162, 39)
            strokeWidth = 1.4f
        }
        val step = (width / 18f).coerceAtLeast(18f)
        var gx = 0f
        var col = 0
        while (gx <= width) {
            canvas.drawLine(gx, 0f, gx, height, if (col % 3 == 0) majorGridPaint else minorGridPaint)
            gx += step
            col++
        }
        var gy = 0f
        var row = 0
        while (gy <= height) {
            canvas.drawLine(0f, gy, width, gy, if (row % 3 == 0) majorGridPaint else minorGridPaint)
            gy += step
            row++
        }

        val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#FAF6EE")
            style = Paint.Style.STROKE
            strokeWidth = (width * 0.0042f).coerceIn(2.2f, 4.5f)
            strokeJoin = Paint.Join.ROUND
        }
        val fillTintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(36, 250, 246, 238)
            style = Paint.Style.FILL
        }
        val seamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#E3C25B")
            style = Paint.Style.STROKE
            strokeWidth = (width * 0.0026f).coerceIn(1.4f, 2.8f)
            pathEffect = DashPathEffect(floatArrayOf(10f, 7f), 0f)
        }
        val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#7CC4FA")
            style = Paint.Style.STROKE
            strokeWidth = (width * 0.0022f).coerceIn(1.2f, 2.4f)
            pathEffect = DashPathEffect(floatArrayOf(5f, 5f), 0f)
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#E3C25B")
            textSize = (width * 0.026f).coerceIn(13f, 28f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#BDE0FE")
            textSize = (width * 0.021f).coerceIn(10.5f, 22f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        // Top Quadrants: Front Block (left) and Back Block (right)
        val padX = width * 0.06f
        val topY = height * 0.07f
        val topAreaH = height * 0.45f
        val halfW = (width - padX * 3f) / 2f

        val frontLeft = padX
        val backLeft = padX * 2f + halfW

        drawBodiceBlock(
            canvas = canvas,
            originX = frontLeft,
            originY = topY,
            boxW = halfW,
            boxH = topAreaH,
            spec = spec,
            isFront = true,
            title = strings.patternFrontBlock,
            unitLabel = unitLabel,
            useInches = useInches,
            cutPaint = cutPaint,
            fillTintPaint = fillTintPaint,
            seamPaint = seamPaint,
            guidePaint = guidePaint,
            titlePaint = titlePaint,
            dimPaint = dimPaint
        )

        drawBodiceBlock(
            canvas = canvas,
            originX = backLeft,
            originY = topY,
            boxW = halfW,
            boxH = topAreaH,
            spec = spec,
            isFront = false,
            title = strings.patternBackBlock,
            unitLabel = unitLabel,
            useInches = useInches,
            cutPaint = cutPaint,
            fillTintPaint = fillTintPaint,
            seamPaint = seamPaint,
            guidePaint = guidePaint,
            titlePaint = titlePaint,
            dimPaint = dimPaint
        )

        // Bottom Quadrants: Sleeve Block (left) and Trousers OR Skirt Flare Block (right)
        val botY = height * 0.56f
        val botAreaH = height * 0.38f

        drawSleeveBlock(
            canvas = canvas,
            originX = frontLeft,
            originY = botY,
            boxW = halfW,
            boxH = botAreaH,
            spec = spec,
            title = strings.patternSleeveBlock,
            unitLabel = unitLabel,
            useInches = useInches,
            cutPaint = cutPaint,
            fillTintPaint = fillTintPaint,
            seamPaint = seamPaint,
            guidePaint = guidePaint,
            titlePaint = titlePaint,
            dimPaint = dimPaint
        )

        if (spec.includeTrouserBlock) {
            drawTrouserBlock(
                canvas = canvas,
                originX = backLeft,
                originY = botY,
                boxW = halfW,
                boxH = botAreaH,
                spec = spec,
                title = strings.patternLowerBlock,
                unitLabel = unitLabel,
                useInches = useInches,
                cutPaint = cutPaint,
                fillTintPaint = fillTintPaint,
                seamPaint = seamPaint,
                guidePaint = guidePaint,
                titlePaint = titlePaint,
                dimPaint = dimPaint
            )
        } else {
            drawFlareSkirtBlock(
                canvas = canvas,
                originX = backLeft,
                originY = botY,
                boxW = halfW,
                boxH = botAreaH,
                spec = spec,
                title = strings.patternLowerBlock,
                unitLabel = unitLabel,
                useInches = useInches,
                cutPaint = cutPaint,
                fillTintPaint = fillTintPaint,
                seamPaint = seamPaint,
                guidePaint = guidePaint,
                titlePaint = titlePaint,
                dimPaint = dimPaint
            )
        }

        // Bottom Legend Strip
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#E3C25B")
            textSize = (width * 0.021f).coerceIn(10.5f, 22f)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "${spec.garmentCut} • ${strings.seamAllowanceNote}",
            width / 2f,
            height * 0.975f,
            footerPaint
        )

        // Optional tailor chalk strokes
        strokes.forEach { stroke ->
            if (stroke.points.size >= 2) {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = GarmentRenderer.parseColor(stroke.colorHex, android.graphics.Color.parseColor("#E3C25B"))
                    style = Paint.Style.STROKE
                    strokeWidth = stroke.width
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
                val path = Path()
                path.moveTo(stroke.points.first().x * width, stroke.points.first().y * height)
                stroke.points.drop(1).forEach { pt ->
                    path.lineTo(pt.x * width, pt.y * height)
                }
                canvas.drawPath(path, p)
            }
        }
    }

    private fun drawBodiceBlock(
        canvas: Canvas,
        originX: Float,
        originY: Float,
        boxW: Float,
        boxH: Float,
        spec: PatternSpec,
        isFront: Boolean,
        title: String,
        unitLabel: String,
        useInches: Boolean,
        cutPaint: Paint,
        fillTintPaint: Paint,
        seamPaint: Paint,
        guidePaint: Paint,
        titlePaint: Paint,
        dimPaint: Paint
    ) {
        val headerH = boxH * 0.10f
        val drawTop = originY + headerH
        val drawH = boxH - headerH * 1.4f
        val maxBodyWidthCm = maxOf(spec.hemHalfWidthCm, spec.quarterHipCm, spec.quarterChestCm, 26.0)
        val pxPerCmX = (boxW * 0.80f) / maxBodyWidthCm.toFloat()
        val pxPerCmY = (drawH * 0.90f) / spec.totalLengthCm.toFloat().coerceAtLeast(45f)

        val centerLineX = originX + boxW * 0.14f
        val neckW = spec.neckWidthCm.toFloat() * pxPerCmX
        val neckDrop = (if (isFront) spec.neckFrontDropCm else spec.neckBackDropCm).toFloat() * pxPerCmY
        val shoulderX = centerLineX + spec.halfShoulderCm.toFloat() * pxPerCmX
        val shoulderDropY = drawTop + (2.5f * pxPerCmY).coerceAtLeast(6f)
        val chestY = drawTop + spec.armholeDepthCm.toFloat() * pxPerCmY
        val chestX = centerLineX + spec.quarterChestCm.toFloat() * pxPerCmX
        val waistY = drawTop + spec.backLengthCm.toFloat() * pxPerCmY
        val waistX = centerLineX + spec.quarterWaistCm.toFloat() * pxPerCmX
        val hipY = (waistY + (19f * pxPerCmY)).coerceAtMost(drawTop + drawH * 0.78f)
        val hipX = centerLineX + spec.quarterHipCm.toFloat() * pxPerCmX
        val hemY = drawTop + drawH * 0.90f
        val hemX = centerLineX + spec.hemHalfWidthCm.toFloat() * pxPerCmX

        // Title
        canvas.drawText(title, originX + boxW * 0.5f, originY + headerH * 0.55f, titlePaint)

        // Main Block Path
        val path = Path().apply {
            moveTo(centerLineX, drawTop + neckDrop)
            quadTo(centerLineX + neckW * 0.78f, drawTop + neckDrop * 0.85f, centerLineX + neckW, drawTop)
            lineTo(shoulderX, shoulderDropY)
            quadTo(
                (shoulderX + chestX) * 0.45f,
                (shoulderDropY + chestY) * 0.65f,
                chestX,
                chestY
            )
            lineTo(waistX, waistY)
            quadTo(hipX * 0.99f, (waistY + hipY) * 0.5f, hipX, hipY)
            lineTo(hemX, hemY)
            lineTo(centerLineX, hemY)
            close()
        }
        canvas.drawPath(path, fillTintPaint)
        canvas.drawPath(path, cutPaint)

        // Seam Allowance (+1.5cm)
        val seamPad = (1.5f * pxPerCmX).coerceIn(5f, 12f)
        val seamPath = Path().apply {
            moveTo(centerLineX, drawTop + neckDrop - seamPad * 0.4f)
            quadTo(centerLineX + neckW * 0.78f, drawTop + neckDrop * 0.8f - seamPad * 0.4f, centerLineX + neckW, drawTop - seamPad * 0.5f)
            lineTo(shoulderX + seamPad, shoulderDropY - seamPad * 0.4f)
            quadTo((shoulderX + chestX) * 0.45f + seamPad * 0.4f, (shoulderDropY + chestY) * 0.65f, chestX + seamPad, chestY)
            lineTo(waistX + seamPad, waistY)
            lineTo(hipX + seamPad, hipY)
            lineTo(hemX + seamPad, hemY + seamPad)
            lineTo(centerLineX, hemY + seamPad)
        }
        canvas.drawPath(seamPath, seamPaint)

        // Waist Dart
        if (spec.garmentCut in setOf("DRESS", "SUIT", "CAFTAN")) {
            val dartCx = centerLineX + (waistX - centerLineX) * 0.46f
            val dartHalf = (seamPad * 0.75f).coerceIn(4f, 10f)
            val dartTopY = chestY + (waistY - chestY) * 0.25f
            val dartBotY = hipY - (hipY - waistY) * 0.2f
            val dartPath = Path().apply {
                moveTo(dartCx, dartTopY)
                lineTo(dartCx + dartHalf, waistY)
                lineTo(dartCx, dartBotY)
                lineTo(dartCx - dartHalf, waistY)
                close()
            }
            canvas.drawPath(dartPath, guidePaint)
        }

        // Grainline & Chest/Waist Guidelines
        canvas.drawLine(centerLineX, chestY, chestX, chestY, guidePaint)
        canvas.drawLine(centerLineX, waistY, waistX, waistY, guidePaint)

        // Dimension Labels
        canvas.drawText(
            formatDim(spec.quarterChestCm, useInches, unitLabel),
            (centerLineX + chestX) / 2f,
            chestY - 6f,
            dimPaint
        )
        canvas.drawText(
            formatDim(spec.quarterWaistCm, useInches, unitLabel),
            (centerLineX + waistX) / 2f,
            waistY - 6f,
            dimPaint
        )
        canvas.drawText(
            formatDim(spec.halfShoulderCm, useInches, unitLabel),
            (centerLineX + neckW + shoulderX) / 2f,
            drawTop - 6f,
            dimPaint
        )
        canvas.drawText(
            formatDim(spec.totalLengthCm, useInches, unitLabel),
            centerLineX + (hemX - centerLineX) * 0.5f,
            hemY + seamPad + dimPaint.textSize + 4f,
            dimPaint
        )
    }

    private fun drawSleeveBlock(
        canvas: Canvas,
        originX: Float,
        originY: Float,
        boxW: Float,
        boxH: Float,
        spec: PatternSpec,
        title: String,
        unitLabel: String,
        useInches: Boolean,
        cutPaint: Paint,
        fillTintPaint: Paint,
        seamPaint: Paint,
        guidePaint: Paint,
        titlePaint: Paint,
        dimPaint: Paint
    ) {
        val headerH = boxH * 0.13f
        canvas.drawText(title, originX + boxW * 0.5f, originY + headerH * 0.55f, titlePaint)

        val drawTop = originY + headerH
        val drawH = boxH - headerH * 1.6f
        val cx = originX + boxW * 0.5f

        if (spec.sleeveLengthCm <= 0.0) {
            // Sleeveless armhole binding guide
            canvas.drawText(
                "${spec.armholeDepthCm} $unitLabel",
                cx,
                drawTop + drawH * 0.5f,
                dimPaint
            )
            return
        }

        val bicepFull = (spec.bicepHalfCm * 2.0).coerceAtLeast(24.0)
        val pxPerCmX = (boxW * 0.72f) / bicepFull.toFloat()
        val pxPerCmY = (drawH * 0.85f) / spec.sleeveLengthCm.toFloat().coerceAtLeast(18f)

        val capH = (spec.sleeveCapHeightCm.toFloat() * pxPerCmY).coerceIn(drawH * 0.18f, drawH * 0.36f)
        val bicepHalfPx = spec.bicepHalfCm.toFloat() * pxPerCmX
        val wristHalfPx = (spec.wristHalfCm.toFloat() * pxPerCmX).coerceAtMost(bicepHalfPx * 1.15f)
        val sleeveBotY = drawTop + drawH * 0.85f
        val capLineY = drawTop + capH

        val sleevePath = Path().apply {
            moveTo(cx - bicepHalfPx, capLineY)
            cubicTo(
                cx - bicepHalfPx * 0.65f, drawTop,
                cx - bicepHalfPx * 0.30f, drawTop,
                cx, drawTop
            )
            cubicTo(
                cx + bicepHalfPx * 0.30f, drawTop,
                cx + bicepHalfPx * 0.65f, drawTop,
                cx + bicepHalfPx, capLineY
            )
            lineTo(cx + wristHalfPx, sleeveBotY)
            lineTo(cx - wristHalfPx, sleeveBotY)
            close()
        }
        canvas.drawPath(sleevePath, fillTintPaint)
        canvas.drawPath(sleevePath, cutPaint)

        val seamPad = 7f
        val seamPath = Path().apply {
            moveTo(cx - bicepHalfPx - seamPad, capLineY)
            quadTo(cx, drawTop - seamPad * 1.6f, cx + bicepHalfPx + seamPad, capLineY)
            lineTo(cx + wristHalfPx + seamPad, sleeveBotY + seamPad)
            lineTo(cx - wristHalfPx - seamPad, sleeveBotY + seamPad)
            close()
        }
        canvas.drawPath(seamPath, seamPaint)

        // Cap & Grain lines
        canvas.drawLine(cx, drawTop, cx, sleeveBotY, guidePaint)
        canvas.drawLine(cx - bicepHalfPx, capLineY, cx + bicepHalfPx, capLineY, guidePaint)

        canvas.drawText(
            formatDim(spec.bicepHalfCm * 2.0, useInches, unitLabel),
            cx,
            capLineY - 6f,
            dimPaint
        )
        canvas.drawText(
            "${formatDim(spec.sleeveLengthCm, useInches, unitLabel)} | ${formatDim(spec.wristHalfCm * 2.0, useInches, unitLabel)}",
            cx,
            sleeveBotY + seamPad + dimPaint.textSize + 4f,
            dimPaint
        )
    }

    private fun drawTrouserBlock(
        canvas: Canvas,
        originX: Float,
        originY: Float,
        boxW: Float,
        boxH: Float,
        spec: PatternSpec,
        title: String,
        unitLabel: String,
        useInches: Boolean,
        cutPaint: Paint,
        fillTintPaint: Paint,
        seamPaint: Paint,
        guidePaint: Paint,
        titlePaint: Paint,
        dimPaint: Paint
    ) {
        val headerH = boxH * 0.13f
        canvas.drawText(title, originX + boxW * 0.5f, originY + headerH * 0.55f, titlePaint)

        val drawTop = originY + headerH
        val drawH = boxH - headerH * 1.6f
        val cx = originX + boxW * 0.52f

        val pxPerCmX = (boxW * 0.72f) / (spec.thighHalfCm.toFloat().coerceAtLeast(24f) * 1.35f)
        val pxPerCmY = (drawH * 0.86f) / spec.trouserLengthCm.toFloat().coerceAtLeast(60f)

        val waistHalfPx = (spec.quarterWaistCm * 1.05).toFloat() * pxPerCmX
        val thighHalfPx = spec.thighHalfCm.toFloat() * pxPerCmX * 0.68f
        val kneeHalfPx = spec.kneeHalfCm.toFloat() * pxPerCmX * 0.65f
        val ankleHalfPx = spec.ankleHalfCm.toFloat() * pxPerCmX * 0.65f

        val riseY = drawTop + (spec.crotchRiseCm.toFloat() * pxPerCmY).coerceIn(drawH * 0.20f, drawH * 0.34f)
        val kneeY = drawTop + drawH * 0.54f
        val ankleY = drawTop + drawH * 0.85f

        val path = Path().apply {
            moveTo(cx - waistHalfPx * 0.85f, drawTop)
            lineTo(cx + waistHalfPx * 0.95f, drawTop)
            lineTo(cx + thighHalfPx, riseY)
            lineTo(cx + kneeHalfPx, kneeY)
            lineTo(cx + ankleHalfPx, ankleY)
            lineTo(cx - ankleHalfPx, ankleY)
            lineTo(cx - kneeHalfPx, kneeY)
            lineTo(cx - thighHalfPx * 1.22f, riseY) // crotch extension
            quadTo(cx - waistHalfPx * 0.95f, (drawTop + riseY) * 0.55f, cx - waistHalfPx * 0.85f, drawTop)
            close()
        }
        canvas.drawPath(path, fillTintPaint)
        canvas.drawPath(path, cutPaint)

        val seamPad = 6f
        val seamPath = Path().apply {
            moveTo(cx - waistHalfPx * 0.85f - seamPad, drawTop - seamPad)
            lineTo(cx + waistHalfPx * 0.95f + seamPad, drawTop - seamPad)
            lineTo(cx + thighHalfPx + seamPad, riseY)
            lineTo(cx + ankleHalfPx + seamPad, ankleY + seamPad)
            lineTo(cx - ankleHalfPx - seamPad, ankleY + seamPad)
            lineTo(cx - thighHalfPx * 1.22f - seamPad, riseY)
            close()
        }
        canvas.drawPath(seamPath, seamPaint)

        canvas.drawLine(cx, drawTop, cx, ankleY, guidePaint)
        canvas.drawLine(cx - thighHalfPx * 1.2f, riseY, cx + thighHalfPx, riseY, guidePaint)

        canvas.drawText(
            formatDim(spec.thighHalfCm, useInches, unitLabel),
            cx,
            riseY - 6f,
            dimPaint
        )
        canvas.drawText(
            "${formatDim(spec.trouserLengthCm, useInches, unitLabel)} | ${formatDim(spec.ankleHalfCm, useInches, unitLabel)}",
            cx,
            ankleY + seamPad + dimPaint.textSize + 4f,
            dimPaint
        )
    }

    private fun drawFlareSkirtBlock(
        canvas: Canvas,
        originX: Float,
        originY: Float,
        boxW: Float,
        boxH: Float,
        spec: PatternSpec,
        title: String,
        unitLabel: String,
        useInches: Boolean,
        cutPaint: Paint,
        fillTintPaint: Paint,
        seamPaint: Paint,
        guidePaint: Paint,
        titlePaint: Paint,
        dimPaint: Paint
    ) {
        val headerH = boxH * 0.13f
        canvas.drawText(title, originX + boxW * 0.5f, originY + headerH * 0.55f, titlePaint)

        val drawTop = originY + headerH
        val drawH = boxH - headerH * 1.6f
        val cx = originX + boxW * 0.5f

        val pxPerCmX = (boxW * 0.78f) / (spec.hemHalfWidthCm.toFloat().coerceAtLeast(28f) * 2.0f)
        val waistHalf = spec.quarterWaistCm.toFloat() * pxPerCmX
        val hipHalf = spec.quarterHipCm.toFloat() * pxPerCmX
        val hemHalf = spec.hemHalfWidthCm.toFloat() * pxPerCmX

        val hipY = drawTop + drawH * 0.25f
        val hemY = drawTop + drawH * 0.85f

        val path = Path().apply {
            moveTo(cx - waistHalf, drawTop)
            quadTo(cx, drawTop + 8f, cx + waistHalf, drawTop)
            lineTo(cx + hipHalf, hipY)
            lineTo(cx + hemHalf, hemY)
            quadTo(cx, hemY + 12f, cx - hemHalf, hemY)
            lineTo(cx - hipHalf, hipY)
            close()
        }
        canvas.drawPath(path, fillTintPaint)
        canvas.drawPath(path, cutPaint)

        val seamPad = 6f
        val seamPath = Path().apply {
            moveTo(cx - waistHalf - seamPad, drawTop - seamPad)
            lineTo(cx + waistHalf + seamPad, drawTop - seamPad)
            lineTo(cx + hemHalf + seamPad, hemY + seamPad)
            lineTo(cx - hemHalf - seamPad, hemY + seamPad)
            close()
        }
        canvas.drawPath(seamPath, seamPaint)

        canvas.drawLine(cx, drawTop, cx, hemY, guidePaint)
        canvas.drawLine(cx - hipHalf, hipY, cx + hipHalf, hipY, guidePaint)

        canvas.drawText(
            formatDim(spec.quarterHipCm * 2.0, useInches, unitLabel),
            cx,
            hipY - 6f,
            dimPaint
        )
        canvas.drawText(
            formatDim(spec.hemHalfWidthCm * 2.0, useInches, unitLabel),
            cx,
            hemY + seamPad + dimPaint.textSize + 4f,
            dimPaint
        )
    }
}
