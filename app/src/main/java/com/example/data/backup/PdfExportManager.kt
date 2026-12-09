package com.example.data.backup

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.ClientEntity
import com.example.data.local.DesignEntity
import com.example.data.local.OrderEntity
import com.example.data.local.PaymentEntity
import com.example.domain.TailorCalculations
import java.io.File
import java.io.FileOutputStream

object PdfExportManager {

    private fun exportsDir(context: Context): File =
        File(context.cacheDir, "exports").apply { mkdirs() }

    fun mediaDir(context: Context): File =
        File(context.filesDir, "atelier_media").apply { mkdirs() }

    fun saveBitmapToInternalMedia(context: Context, bitmap: Bitmap, prefix: String): String {
        val file = File(mediaDir(context), "${prefix}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        return file.absolutePath
    }

    fun exportClientStatementPdf(
        context: Context,
        shopName: String,
        currency: String,
        client: ClientEntity,
        orders: List<OrderEntity>,
        payments: List<PaymentEntity>
    ): Uri {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val headerPaint = Paint().apply {
            color = Color.parseColor("#1B2A41")
            style = Paint.Style.FILL
        }
        val goldPaint = Paint().apply {
            color = Color.parseColor("#C9A227")
            strokeWidth = 3f
        }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val textPaint = Paint().apply {
            color = Color.parseColor("#1B2A41")
            textSize = 13f
            isAntiAlias = true
        }
        val boldPaint = Paint().apply {
            color = Color.parseColor("#1B2A41")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        canvas.drawRect(0f, 0f, 595f, 90f, headerPaint)
        canvas.drawText(shopName, 40f, 45f, titlePaint)
        canvas.drawText("TailorPro - Statement / كشف حساب", 40f, 70f, titlePaint.apply { textSize = 13f })
        canvas.drawLine(0f, 92f, 595f, 92f, goldPaint)

        var y = 130f
        canvas.drawText("Client / الزبون: ${client.name}", 40f, y, boldPaint)
        y += 22f
        canvas.drawText("Phone / الهاتف: ${client.phone}", 40f, y, textPaint)
        y += 22f
        canvas.drawText("Date / التاريخ: ${TailorCalculations.formatDate(System.currentTimeMillis())}", 40f, y, textPaint)
        y += 28f

        val totalBilled = orders.sumOf { it.sellingPrice }
        val totalPaid = payments.sumOf { it.amount }
        val debt = (totalBilled - totalPaid).coerceAtLeast(0.0)

        canvas.drawText(
            "Total: ${TailorCalculations.formatCurrency(totalBilled, currency)}   |   Paid: ${TailorCalculations.formatCurrency(totalPaid, currency)}   |   Remaining: ${TailorCalculations.formatCurrency(debt, currency)}",
            40f,
            y,
            boldPaint
        )
        y += 20f
        canvas.drawLine(40f, y, 555f, y, goldPaint)
        y += 25f

        canvas.drawText("Orders / الطلبات:", 40f, y, boldPaint)
        y += 20f
        orders.take(12).forEach { order ->
            canvas.drawText(
                "- ${order.garmentType} (${order.status}) : ${TailorCalculations.formatCurrency(order.sellingPrice, currency)}",
                50f,
                y,
                textPaint
            )
            y += 18f
        }

        y += 18f
        canvas.drawText("Payments / الدفعات:", 40f, y, boldPaint)
        y += 20f
        payments.take(12).forEach { payment ->
            canvas.drawText(
                "- ${TailorCalculations.formatDate(payment.paidAt)} | ${payment.method} : ${TailorCalculations.formatCurrency(payment.amount, currency)} ${if (payment.note.isNotBlank()) "(${payment.note})" else ""}",
                50f,
                y,
                textPaint
            )
            y += 18f
        }

        doc.finishPage(page)
        val outFile = File(exportsDir(context), "statement_${client.id}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()

        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    }

    fun exportDesignPdf(
        context: Context,
        shopName: String,
        design: DesignEntity,
        bitmap: Bitmap
    ): Uri {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val headerPaint = Paint().apply { color = Color.parseColor("#1B2A41") }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val textPaint = Paint().apply {
            color = Color.parseColor("#1B2A41")
            textSize = 14f
            isAntiAlias = true
        }

        canvas.drawRect(0f, 0f, 595f, 80f, headerPaint)
        canvas.drawText("$shopName — ${design.title}", 36f, 48f, titlePaint)

        val scaled = Bitmap.createScaledBitmap(bitmap, 440, 560, true)
        canvas.drawBitmap(scaled, 77f, 110f, null)

        val infoY = 700f
        canvas.drawText(
            "Cut: ${design.garmentCut} | Collar: ${design.collarStyle} | Sleeves: ${design.sleeveStyle}",
            40f,
            infoY,
            textPaint
        )
        canvas.drawText(
            "Buttons: ${design.buttonStyle} | Embroidery: ${design.embroideryStyle} | Pattern: ${design.fabricPattern}",
            40f,
            infoY + 24f,
            textPaint
        )

        doc.finishPage(page)
        val outFile = File(exportsDir(context), "design_${design.id}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    }

    fun exportBitmapForShare(context: Context, bitmap: Bitmap, name: String): Uri {
        val outFile = File(exportsDir(context), "${name}_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, it)
        }
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    }

    fun shareFile(context: Context, uri: Uri, mimeType: String, chooserTitle: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun openWhatsAppMessage(context: Context, phone: String, message: String) {
        val cleaned = phone.replace(Regex("[^0-9+]"), "").removePrefix("+")
        val url = "https://wa.me/$cleaned?text=${Uri.encode(message)}"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        runCatching { context.startActivity(intent) }.onFailure {
            val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phone")).apply {
                putExtra("sms_body", message)
            }
            context.startActivity(smsIntent)
        }
    }

    fun dialPhone(context: Context, phone: String) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
        context.startActivity(intent)
    }
}
