package com.example.ui.studio

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.data.local.DesignEntity
import com.example.data.local.MeasurementEntity
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@JsonClass(generateAdapter = true)
data class DrawStroke(
    val colorHex: String,
    val width: Float,
    val points: List<StrokePoint>
)

@JsonClass(generateAdapter = true)
data class StrokePoint(val x: Float, val y: Float)

data class StudioLayerVisibility(
    val mannequin: Boolean = true,
    val garment: Boolean = true,
    val embroidery: Boolean = true,
    val freehand: Boolean = true
)

object GarmentRenderer {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val strokeListType = Types.newParameterizedType(List::class.java, DrawStroke::class.java)
    private val strokesAdapter = moshi.adapter<List<DrawStroke>>(strokeListType)

    fun encodeStrokes(strokes: List<DrawStroke>): String =
        runCatching { strokesAdapter.toJson(strokes) }.getOrDefault("[]")

    fun decodeStrokes(json: String): List<DrawStroke> =
        runCatching { strokesAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())

    fun parseColor(hex: String, fallback: Int = android.graphics.Color.parseColor("#1B2A41")): Int {
        return runCatching { android.graphics.Color.parseColor(hex) }.getOrDefault(fallback)
    }

    /**
     * Renders either the full studio card (with mannequin) or a transparent garment-only PNG
     * suitable for Virtual Try-On overlay!
     */
    fun renderDesignBitmap(
        design: DesignEntity,
        measurement: MeasurementEntity?,
        strokes: List<DrawStroke>,
        layers: StudioLayerVisibility,
        includeMannequin: Boolean,
        fabricTextureBitmap: Bitmap? = null,
        width: Int = 640,
        height: Int = 860
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawToAndroidCanvas(
            canvas = canvas,
            width = width.toFloat(),
            height = height.toFloat(),
            design = design,
            measurement = measurement,
            strokes = strokes,
            layers = layers,
            includeMannequin = includeMannequin,
            fabricTextureBitmap = fabricTextureBitmap
        )
        return bmp
    }

    fun drawToAndroidCanvas(
        canvas: Canvas,
        width: Float,
        height: Float,
        design: DesignEntity,
        measurement: MeasurementEntity?,
        strokes: List<DrawStroke>,
        layers: StudioLayerVisibility,
        includeMannequin: Boolean,
        fabricTextureBitmap: Bitmap? = null
    ) {
        val cx = width / 2f

        // Compute normalized body proportions from measurement or bodyType defaults
        val shoulderRatio = when {
            measurement != null && measurement.shoulder > 0 -> (measurement.shoulder / 44.0).toFloat().coerceIn(0.8f, 1.25f)
            design.bodyType == "FEMALE" -> 0.88f
            design.bodyType == "CHILD" -> 0.72f
            else -> 1.04f
        }
        val waistRatio = when {
            measurement != null && measurement.waist > 0 -> (measurement.waist / 84.0).toFloat().coerceIn(0.72f, 1.35f)
            design.bodyType == "FEMALE" -> 0.78f
            design.bodyType == "CHILD" -> 0.74f
            else -> 0.94f
        }
        val hipRatio = when {
            measurement != null && measurement.hip > 0 -> (measurement.hip / 98.0).toFloat().coerceIn(0.78f, 1.35f)
            design.bodyType == "FEMALE" -> 1.05f
            design.bodyType == "CHILD" -> 0.76f
            else -> 0.96f
        }

        val shoulderHalfW = width * 0.21f * shoulderRatio
        val waistHalfW = width * 0.145f * waistRatio
        val hipHalfW = width * 0.185f * hipRatio

        val neckY = height * 0.14f
        val shoulderY = height * 0.19f
        val chestY = height * 0.29f
        val waistY = height * 0.43f
        val hipY = height * 0.56f

        val hemY = when (design.lengthStyle) {
            "SHORT" -> height * 0.54f
            "KNEE" -> height * 0.72f
            "STANDARD" -> height * 0.63f
            else -> height * 0.88f // FLOOR
        }

        // 1. Mannequin Silhouette
        if (includeMannequin && layers.mannequin) {
            val mannequinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.parseColor("#E8DFCF")
                style = Paint.Style.FILL
            }
            val mannequinStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.parseColor("#B6A78E")
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }

            // Head & Neck
            canvas.drawCircle(cx, height * 0.08f, width * 0.055f, mannequinPaint)
            canvas.drawRect(cx - width * 0.032f, height * 0.115f, cx + width * 0.032f, shoulderY, mannequinPaint)

            // Torso + Stand
            val bodyPath = Path().apply {
                moveTo(cx - shoulderHalfW, shoulderY)
                lineTo(cx + shoulderHalfW, shoulderY)
                quadTo(cx + shoulderHalfW * 0.9f, chestY, cx + waistHalfW, waistY)
                quadTo(cx + hipHalfW * 1.05f, hipY, cx + hipHalfW * 0.9f, height * 0.65f)
                lineTo(cx - hipHalfW * 0.9f, height * 0.65f)
                quadTo(cx - hipHalfW * 1.05f, hipY, cx - waistHalfW, waistY)
                quadTo(cx - shoulderHalfW * 0.9f, chestY, cx - shoulderHalfW, shoulderY)
                close()
            }
            canvas.drawPath(bodyPath, mannequinPaint)
            canvas.drawPath(bodyPath, mannequinStroke)

            // Legs / Stand pole
            val polePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.parseColor("#B89852")
                strokeWidth = 6f
            }
            canvas.drawLine(cx, height * 0.65f, cx, height * 0.93f, polePaint)
            canvas.drawLine(cx - width * 0.12f, height * 0.93f, cx + width * 0.12f, height * 0.93f, polePaint)
        }

        // 2. Garment Base Layer
        if (layers.garment) {
            val baseColor = parseColor(design.fabricColorHex)
            val garmentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = baseColor
                style = Paint.Style.FILL
            }
            val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.parseColor("#C9A227")
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }

            val flareFactor = when (design.garmentCut) {
                "CAFTAN", "DRESS", "ABAYA" -> 1.32f
                "JELLABA" -> 1.18f
                else -> 1.0f
            }

            val garmentPath = Path().apply {
                moveTo(cx - width * 0.045f, neckY)
                lineTo(cx - shoulderHalfW * 1.03f, shoulderY)
                lineTo(cx - shoulderHalfW * 0.95f, chestY)
                lineTo(cx - waistHalfW * 1.04f, waistY)
                lineTo(cx - hipHalfW * flareFactor, hemY)
                lineTo(cx + hipHalfW * flareFactor, hemY)
                lineTo(cx + waistHalfW * 1.04f, waistY)
                lineTo(cx + shoulderHalfW * 0.95f, chestY)
                lineTo(cx + shoulderHalfW * 1.03f, shoulderY)
                lineTo(cx + width * 0.045f, neckY)
                close()
            }

            canvas.save()
            canvas.clipPath(garmentPath)
            canvas.drawRect(0f, 0f, width, height, garmentPaint)

            // Custom Fabric Photo Tile if selected
            if (design.fabricPattern == "CUSTOM" && fabricTextureBitmap != null) {
                val destRect = android.graphics.RectF(
                    cx - hipHalfW * flareFactor,
                    neckY,
                    cx + hipHalfW * flareFactor,
                    hemY
                )
                val alphaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = 215 }
                canvas.drawBitmap(fabricTextureBitmap, null, destRect, alphaPaint)
            } else {
                drawFabricPatternOverlay(canvas, design.fabricPattern, width, height)
            }
            canvas.restore()
            canvas.drawPath(garmentPath, outlinePaint)

            // Sleeves
            if (design.sleeveStyle != "SLEEVELESS") {
                val sleeveLen = when (design.sleeveStyle) {
                    "SHORT" -> height * 0.14f
                    "CUFFED" -> height * 0.29f
                    else -> height * 0.32f
                }
                val cuffExpand = if (design.sleeveStyle == "FLARED") 1.55f else 1.0f

                val leftSleeve = Path().apply {
                    moveTo(cx - shoulderHalfW * 1.02f, shoulderY)
                    lineTo(cx - shoulderHalfW * 1.38f, shoulderY + sleeveLen)
                    lineTo(cx - shoulderHalfW * (1.38f - 0.18f * cuffExpand), shoulderY + sleeveLen + 14f)
                    lineTo(cx - shoulderHalfW * 0.94f, chestY + 12f)
                    close()
                }
                val rightSleeve = Path().apply {
                    moveTo(cx + shoulderHalfW * 1.02f, shoulderY)
                    lineTo(cx + shoulderHalfW * 1.38f, shoulderY + sleeveLen)
                    lineTo(cx + shoulderHalfW * (1.38f - 0.18f * cuffExpand), shoulderY + sleeveLen + 14f)
                    lineTo(cx + shoulderHalfW * 0.94f, chestY + 12f)
                    close()
                }
                canvas.drawPath(leftSleeve, garmentPaint)
                canvas.drawPath(leftSleeve, outlinePaint)
                canvas.drawPath(rightSleeve, garmentPaint)
                canvas.drawPath(rightSleeve, outlinePaint)
            }

            // Collar
            val collarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.parseColor("#C9A227")
                style = Paint.Style.STROKE
                strokeWidth = 4f
            }
            when (design.collarStyle) {
                "V_NECK" -> {
                    canvas.drawLine(cx - width * 0.045f, neckY, cx, chestY * 0.92f, collarPaint)
                    canvas.drawLine(cx + width * 0.045f, neckY, cx, chestY * 0.92f, collarPaint)
                }
                "NOTCH_LAPEL", "SHAWL" -> {
                    val leftLapel = Path().apply {
                        moveTo(cx - width * 0.045f, neckY)
                        lineTo(cx - width * 0.095f, chestY * 0.84f)
                        lineTo(cx, chestY * 1.05f)
                    }
                    val rightLapel = Path().apply {
                        moveTo(cx + width * 0.045f, neckY)
                        lineTo(cx + width * 0.095f, chestY * 0.84f)
                        lineTo(cx, chestY * 1.05f)
                    }
                    canvas.drawPath(leftLapel, collarPaint)
                    canvas.drawPath(rightLapel, collarPaint)
                }
                else -> {
                    // MANDARIN / ROYAL
                    canvas.drawRect(cx - width * 0.048f, neckY - 10f, cx + width * 0.048f, neckY + 12f, collarPaint)
                }
            }

            // Buttons & Placket
            val buttonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.parseColor("#C9A227")
                style = Paint.Style.FILL
            }
            when (design.buttonStyle) {
                "GOLD_SFIFA" -> {
                    val sfifaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.parseColor("#C9A227")
                        strokeWidth = 6f
                        pathEffect = DashPathEffect(floatArrayOf(10f, 6f), 0f)
                    }
                    canvas.drawLine(cx, neckY + 14f, cx, hemY - 24f, sfifaPaint)
                    for (i in 0..7) {
                        canvas.drawCircle(cx, neckY + 26f + i * 26f, 4.5f, buttonPaint)
                    }
                }
                "DOUBLE_BREASTED" -> {
                    for (i in 0..3) {
                        val y = chestY * 0.92f + i * 32f
                        canvas.drawCircle(cx - width * 0.045f, y, 5.5f, buttonPaint)
                        canvas.drawCircle(cx + width * 0.045f, y, 5.5f, buttonPaint)
                    }
                }
                "SINGLE" -> {
                    for (i in 0..4) {
                        canvas.drawCircle(cx, chestY * 0.88f + i * 32f, 5f, buttonPaint)
                    }
                }
            }

            // Pockets
            val pocketPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.parseColor("#FAF6EE")
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
            when (design.pocketStyle) {
                "PATCH" -> {
                    canvas.drawRect(cx - hipHalfW * 0.72f, waistY + 24f, cx - hipHalfW * 0.32f, waistY + 70f, pocketPaint)
                    canvas.drawRect(cx + hipHalfW * 0.32f, waistY + 24f, cx + hipHalfW * 0.72f, waistY + 70f, pocketPaint)
                }
                "WELT", "FLAP" -> {
                    canvas.drawLine(cx - hipHalfW * 0.72f, waistY + 28f, cx - hipHalfW * 0.32f, waistY + 28f, pocketPaint)
                    canvas.drawLine(cx + hipHalfW * 0.32f, waistY + 28f, cx + hipHalfW * 0.72f, waistY + 28f, pocketPaint)
                }
            }
        }

        // 3. Embroidery Layer
        if (layers.embroidery && design.embroideryStyle != "NONE") {
            val embPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.parseColor("#E3C25B")
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
            when (design.embroideryStyle) {
                "ZOUAK_GOLD" -> {
                    for (i in 0..4) {
                        val r = 10f + i * 8f
                        canvas.drawCircle(cx - width * 0.06f, chestY - 12f, r * 0.5f, embPaint)
                        canvas.drawCircle(cx + width * 0.06f, chestY - 12f, r * 0.5f, embPaint)
                    }
                    canvas.drawLine(cx - hipHalfW * 0.9f, hemY - 18f, cx + hipHalfW * 0.9f, hemY - 18f, embPaint)
                }
                "CHEST_ORNAMENT" -> {
                    val diamond = Path().apply {
                        moveTo(cx, chestY - 35f)
                        lineTo(cx + 38f, chestY)
                        lineTo(cx, chestY + 35f)
                        lineTo(cx - 38f, chestY)
                        close()
                    }
                    canvas.drawPath(diamond, embPaint)
                }
                "HEM_BORDER" -> {
                    canvas.drawLine(cx - hipHalfW, hemY - 22f, cx + hipHalfW, hemY - 22f, embPaint)
                    canvas.drawLine(cx - hipHalfW, hemY - 12f, cx + hipHalfW, hemY - 12f, embPaint)
                }
            }
        }

        // 4. Freehand Drawing Strokes Layer
        if (layers.freehand) {
            strokes.forEach { stroke ->
                if (stroke.points.size >= 2) {
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = parseColor(stroke.colorHex, android.graphics.Color.parseColor("#C9A227"))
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
    }

    private fun drawFabricPatternOverlay(canvas: Canvas, pattern: String, width: Float, height: Float) {
        val patternPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(46, 255, 255, 255)
            strokeWidth = 2f
            style = Paint.Style.STROKE
        }
        when (pattern) {
            "PINSTRIPE" -> {
                var x = 0f
                while (x < width) {
                    canvas.drawLine(x, 0f, x, height, patternPaint)
                    x += 18f
                }
            }
            "HERRINGBONE" -> {
                var y = 0f
                while (y < height) {
                    var x = 0f
                    while (x < width) {
                        canvas.drawLine(x, y, x + 12f, y + 12f, patternPaint)
                        canvas.drawLine(x + 12f, y + 12f, x + 24f, y, patternPaint)
                        x += 24f
                    }
                    y += 18f
                }
            }
            "BROCADE", "FLORAL" -> {
                val goldAccent = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.argb(55, 201, 162, 39)
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                }
                var y = 24f
                while (y < height) {
                    var x = 24f
                    while (x < width) {
                        canvas.drawCircle(x, y, 10f, goldAccent)
                        if (pattern == "BROCADE") {
                            canvas.drawCircle(x, y, 4f, goldAccent)
                        }
                        x += 44f
                    }
                    y += 44f
                }
            }
        }
    }
}
