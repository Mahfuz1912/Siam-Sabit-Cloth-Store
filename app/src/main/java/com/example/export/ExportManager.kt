package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.*
import com.example.util.BengaliFormat
import java.io.File
import java.io.FileOutputStream

/**
 * Generates crisp Bengali PDF receipts/reports using Android PdfDocument + bundled Hind Siliguri font,
 * Excel-compatible UTF-8 BOM CSV spreadsheets, and handles Android Share & Print intents securely via FileProvider.
 */
class ExportManager(private val context: Context) {

    private val bengaliTypeface: Typeface by lazy {
        ResourcesCompat.getFont(context, R.font.hind_siliguri) ?: Typeface.SANS_SERIF
    }

    private fun exportsDir(): File = File(context.cacheDir, "exports").apply { mkdirs() }

    private fun toContentUri(file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun shareFile(file: File, mimeType: String, chooserTitle: String) {
        val uri = toContentUri(file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(
            Intent.createChooser(intent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun generateSaleReceiptPdf(
        shop: ShopProfileEntity?,
        sale: SaleEntity,
        items: List<SaleItemEntity>
    ): File {
        val doc = PdfDocument()
        val pageWidth = 420
        val pageHeight = 620 + (items.size * 28)
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val c: Canvas = page.canvas

        val teal = 0xFF0F4C5C.toInt()
        val gold = 0xFFC48F2D.toInt()
        val dark = 0xFF1A2528.toInt()
        val muted = 0xFF536368.toInt()
        val lineCol = 0xFFD8CEBF.toInt()

        val headerBg = Paint().apply { color = teal }
        c.drawRect(0f, 0f, pageWidth.toFloat(), 96f, headerBg)

        val accentBar = Paint().apply { color = gold }
        c.drawRect(0f, 96f, pageWidth.toFloat(), 100f, accentBar)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 20f
            typeface = Typeface.create(bengaliTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE6F2F4.toInt()
            textSize = 11f
            typeface = bengaliTypeface
            textAlign = Paint.Align.CENTER
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = dark
            textSize = 12f
            typeface = bengaliTypeface
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = dark
            textSize = 12.5f
            typeface = Typeface.create(bengaliTypeface, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 11f
            typeface = bengaliTypeface
        }
        val rulePaint = Paint().apply { color = lineCol; strokeWidth = 1f }

        val cx = pageWidth / 2f
        c.drawText(shop?.shopName ?: "Smart Dokan", cx, 38f, titlePaint)
        if (!shop?.address.isNullOrBlank()) c.drawText(shop!!.address, cx, 58f, subPaint)
        if (!shop?.phone.isNullOrBlank()) c.drawText("মোবাইল: ${BengaliFormat.displayPhone(shop!!.phone)}", cx, 76f, subPaint)

        var y = 126f
        boldPaint.textAlign = Paint.Align.CENTER
        c.drawText("বিক্রির রশিদ (${sale.invoiceNumber})", cx, y, boldPaint)
        boldPaint.textAlign = Paint.Align.LEFT
        y += 22f

        c.drawText("তারিখ: ${BengaliFormat.formatDateTime(sale.saleDate)}", 24f, y, mutedPaint)
        y += 18f
        c.drawText("কাস্টমার: ${sale.customerName}", 24f, y, bodyPaint)
        y += 16f
        c.drawLine(24f, y, pageWidth - 24f, y, rulePaint)
        y += 20f

        c.drawText("পণ্য", 24f, y, boldPaint)
        boldPaint.textAlign = Paint.Align.CENTER
        c.drawText("পরিমাণ", 230f, y, boldPaint)
        boldPaint.textAlign = Paint.Align.RIGHT
        c.drawText("দর", 310f, y, boldPaint)
        c.drawText("মোট", pageWidth - 24f, y, boldPaint)
        boldPaint.textAlign = Paint.Align.LEFT
        y += 8f
        c.drawLine(24f, y, pageWidth - 24f, y, rulePaint)
        y += 20f

        for (item in items) {
            val label = if (item.variantLabel.isNotBlank()) "${item.productName} (${item.variantLabel})" else item.productName
            c.drawText(label.take(28), 24f, y, bodyPaint)
            bodyPaint.textAlign = Paint.Align.CENTER
            c.drawText(BengaliFormat.formatQuantity(item.quantity), 230f, y, bodyPaint)
            bodyPaint.textAlign = Paint.Align.RIGHT
            c.drawText(BengaliFormat.formatTaka(item.unitPricePoisha), 310f, y, bodyPaint)
            c.drawText(BengaliFormat.formatTaka(item.lineTotalPoisha), pageWidth - 24f, y, bodyPaint)
            bodyPaint.textAlign = Paint.Align.LEFT
            y += 24f
        }

        c.drawLine(24f, y, pageWidth - 24f, y, rulePaint)
        y += 22f

        fun drawSummaryRow(label: String, value: String, bold: Boolean = false, color: Int = dark) {
            val p = if (bold) boldPaint else bodyPaint
            val prev = p.color
            p.color = color
            c.drawText(label, 200f, y, p)
            p.textAlign = Paint.Align.RIGHT
            c.drawText(value, pageWidth - 24f, y, p)
            p.textAlign = Paint.Align.LEFT
            p.color = prev
            y += 22f
        }

        drawSummaryRow("উপ-মোট", BengaliFormat.formatTaka(sale.subtotalPoisha))
        if (sale.discountPoisha > 0L) {
            drawSummaryRow("ছাড়", "-${BengaliFormat.formatTaka(sale.discountPoisha)}")
        }
        drawSummaryRow("সর্বমোট বিল", BengaliFormat.formatTaka(sale.totalPoisha), bold = true, color = teal)
        drawSummaryRow("জমা (পরিশোধিত)", BengaliFormat.formatTaka(sale.paidPoisha), color = 0xFF2E6F52.toInt())
        if (sale.duePoisha > 0L) {
            drawSummaryRow("বাকি পরিমাণ", BengaliFormat.formatTaka(sale.duePoisha), bold = true, color = 0xFFB84A39.toInt())
        }
        if (sale.status == TxStatus.RETURNED) {
            drawSummaryRow("অবস্থা", "ফেরতকৃত (Returned)", bold = true, color = 0xFFB84A39.toInt())
        }

        y += 18f
        c.drawLine(24f, y, pageWidth - 24f, y, rulePaint)
        y += 24f
        mutedPaint.textAlign = Paint.Align.CENTER
        c.drawText(shop?.receiptFooter ?: "আমাদের দোকান থেকে কেনাকাটার জন্য ধন্যবাদ।", cx, y, mutedPaint)

        doc.finishPage(page)
        val outFile = File(exportsDir(), "receipt_${sale.id.take(8)}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    fun generatePurchaseInvoicePdf(
        shop: ShopProfileEntity?,
        purchase: PurchaseEntity,
        items: List<PurchaseItemEntity>
    ): File {
        val doc = PdfDocument()
        val pageWidth = 420
        val pageHeight = 560 + (items.size * 28)
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val c = page.canvas

        val teal = 0xFF0F4C5C.toInt()
        val headerBg = Paint().apply { color = teal }
        c.drawRect(0f, 0f, pageWidth.toFloat(), 84f, headerBg)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 18f
            typeface = Typeface.create(bengaliTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1A2528.toInt()
            textSize = 12f
            typeface = bengaliTypeface
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1A2528.toInt()
            textSize = 12.5f
            typeface = Typeface.create(bengaliTypeface, Typeface.BOLD)
        }
        val rulePaint = Paint().apply { color = 0xFFD8CEBF.toInt(); strokeWidth = 1f }

        c.drawText("${shop?.shopName ?: "Smart Dokan"} — ক্রয় চালান", pageWidth / 2f, 48f, titlePaint)
        var y = 116f
        c.drawText("চালান নং: ${purchase.invoiceNumber}", 24f, y, boldPaint)
        y += 18f
        c.drawText("সরবরাহকারী: ${purchase.supplierName}", 24f, y, bodyPaint)
        y += 18f
        c.drawText("তারিখ: ${BengaliFormat.formatDateTime(purchase.purchaseDate)}", 24f, y, bodyPaint)
        y += 14f
        c.drawLine(24f, y, pageWidth - 24f, y, rulePaint)
        y += 20f

        for (item in items) {
            c.drawText("${item.productName} × ${BengaliFormat.formatQuantity(item.quantity)}", 24f, y, bodyPaint)
            bodyPaint.textAlign = Paint.Align.RIGHT
            c.drawText(BengaliFormat.formatTaka(item.lineTotalPoisha), pageWidth - 24f, y, bodyPaint)
            bodyPaint.textAlign = Paint.Align.LEFT
            y += 22f
        }
        c.drawLine(24f, y, pageWidth - 24f, y, rulePaint)
        y += 24f
        c.drawText("সর্বমোট ক্রয়: ${BengaliFormat.formatTaka(purchase.totalPoisha)}", 24f, y, boldPaint); y += 20f
        c.drawText("পরিশোধিত: ${BengaliFormat.formatTaka(purchase.paidPoisha)}", 24f, y, bodyPaint); y += 20f
        c.drawText("বাকি দেনা: ${BengaliFormat.formatTaka(purchase.payablePoisha)}", 24f, y, boldPaint)

        doc.finishPage(page)
        val outFile = File(exportsDir(), "purchase_${purchase.id.take(8)}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    fun generateReportPdf(
        shopName: String,
        reportTitle: String,
        periodLabel: String,
        rows: List<Pair<String, String>>
    ): File {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNo = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNo).create())
        var c = page.canvas

        val teal = 0xFF0F4C5C.toInt()
        val gold = 0xFFC48F2D.toInt()

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 20f
            typeface = Typeface.create(bengaliTypeface, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE6F2F4.toInt()
            textSize = 12f
            typeface = bengaliTypeface
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1A2528.toInt()
            textSize = 12.5f
            typeface = bengaliTypeface
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = teal
            textSize = 12.5f
            typeface = Typeface.create(bengaliTypeface, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val linePaint = Paint().apply { color = 0xFFE7DFD2.toInt(); strokeWidth = 1f }

        c.drawRect(0f, 0f, pageWidth.toFloat(), 92f, Paint().apply { color = teal })
        c.drawRect(0f, 92f, pageWidth.toFloat(), 96f, Paint().apply { color = gold })
        c.drawText("$shopName — $reportTitle", 32f, 40f, titlePaint)
        c.drawText("সময়কাল: $periodLabel   •   তৈরির তারিখ: ${BengaliFormat.formatDate(System.currentTimeMillis())}", 32f, 68f, subPaint)

        var y = 132f
        for ((label, value) in rows) {
            if (y > pageHeight - 60f) {
                doc.finishPage(page)
                pageNo++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNo).create())
                c = page.canvas
                y = 60f
            }
            c.drawText(label.take(46), 32f, y, bodyPaint)
            c.drawText(value, pageWidth - 32f, y, valuePaint)
            y += 10f
            c.drawLine(32f, y, pageWidth - 32f, y, linePaint)
            y += 22f
        }

        doc.finishPage(page)
        val outFile = File(exportsDir(), "smart_dokan_report_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    /**
     * Generates a UTF-8 BOM CSV file that opens Bengali characters cleanly in Microsoft Excel and Google Sheets.
     */
    fun generateCsvReport(fileName: String, headers: List<String>, rows: List<List<String>>): File {
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val outFile = File(exportsDir(), "$safeName.csv")
        outFile.outputStream().use { fos ->
            // UTF-8 BOM for proper Bengali rendering in Excel
            fos.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            val writer = fos.bufferedWriter(Charsets.UTF_8)
            writer.write(headers.joinToString(",") { escapeCsv(it) })
            writer.newLine()
            for (row in rows) {
                writer.write(row.joinToString(",") { escapeCsv(it) })
                writer.newLine()
            }
            writer.flush()
        }
        return outFile
    }

    fun saveJsonBackupFile(json: String): File {
        val outFile = File(exportsDir(), "smart_dokan_backup_${BengaliFormat.formatDayKey(System.currentTimeMillis())}.json")
        outFile.writeText(json, Charsets.UTF_8)
        return outFile
    }

    private fun escapeCsv(raw: String): String {
        val escaped = raw.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    fun printPdfFile(activityContext: Context, pdfFile: File, jobName: String) {
        val printManager = activityContext.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : android.print.PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: android.os.CancellationSignal?,
                callback: LayoutResultCallback,
                extras: android.os.Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = android.print.PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(android.print.PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out android.print.PageRange>,
                destination: android.os.ParcelFileDescriptor,
                cancellationSignal: android.os.CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    pdfFile.inputStream().use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(android.print.PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }
}
