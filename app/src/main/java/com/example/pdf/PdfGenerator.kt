package com.example.pdf

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.CustomerEntity
import com.example.data.model.CustomerPaymentRecord
import com.example.data.model.ExpenseRecord
import com.example.data.model.InvoiceRecord
import com.example.data.model.SaleItemRecord
import com.example.data.model.SaleRecord
import com.example.data.model.ShopSettings
import com.example.data.repository.MediaStorageHelper
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfGenerator {
    private const val PAGE_WIDTH = 595 // A4 width in points
    private const val PAGE_HEIGHT = 842 // A4 height in points

    private fun formatCurrency(amount: Double): String {
        val nf = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 2
        }
        return "BDT ${nf.format(amount)}"
    }

    private fun formatDateTime(ms: Long): String {
        return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date(ms))
    }

    private fun loadShopLogo(context: Context, settings: ShopSettings?): Bitmap? {
        val custom = MediaStorageHelper.decodeBitmapFromPath(settings?.logoLocalPath, 160)
        if (custom != null) return custom
        return try {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_default_shop_logo_1796906739744)
        } catch (_: Exception) {
            null
        }
    }

    fun generateInvoicePdf(
        context: Context,
        invoice: InvoiceRecord,
        items: List<SaleItemRecord>,
        settings: ShopSettings?
    ): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val headerBgPaint = Paint().apply { color = Color.rgb(247, 198, 0) }
        val darkPaint = Paint().apply { color = Color.rgb(26, 22, 6); isAntiAlias = true }
        val mutedPaint = Paint().apply { color = Color.rgb(107, 99, 78); isAntiAlias = true; textSize = 10f }
        val linePaint = Paint().apply { color = Color.rgb(225, 218, 196); strokeWidth = 1f }
        val boldPaint = Paint().apply {
            color = Color.rgb(26, 22, 6)
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 11f
        }
        val regularPaint = Paint().apply {
            color = Color.rgb(26, 22, 6)
            isAntiAlias = true
            textSize = 10.5f
        }

        // Top yellow ledger band
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 110f, headerBgPaint)

        // Shop Logo
        val logo = loadShopLogo(context, settings)
        if (logo != null) {
            val scaled = Bitmap.createScaledBitmap(logo, 64, 64, true)
            canvas.drawBitmap(scaled, 36f, 23f, null)
        }

        // Shop Name & Contact
        val titlePaint = Paint(boldPaint).apply { textSize = 20f }
        canvas.drawText(invoice.shopName, 114f, 48f, titlePaint)
        canvas.drawText("Phone: ${invoice.shopPhone}", 114f, 68f, regularPaint)
        if (!invoice.shopAddress.isNullOrBlank()) {
            canvas.drawText(invoice.shopAddress, 114f, 84f, regularPaint)
        }

        // Invoice Badge Right
        val invTitlePaint = Paint(boldPaint).apply {
            textSize = 16f
            textAlign = Paint.Align.RIGHT
        }
        val rightPaint = Paint(regularPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("INVOICE", PAGE_WIDTH - 36f, 46f, invTitlePaint)
        canvas.drawText("#${invoice.invoiceNumber}", PAGE_WIDTH - 36f, 65f, rightPaint)
        canvas.drawText(formatDateTime(invoice.issuedAtMs), PAGE_WIDTH - 36f, 82f, rightPaint)

        // Customer Section
        var y = 138f
        canvas.drawText("BILL TO:", 36f, y, boldPaint)
        y += 16f
        val custName = invoice.customerName?.takeIf { it.isNotBlank() } ?: "Walk-in Customer"
        canvas.drawText("Customer: $custName", 36f, y, regularPaint)
        if (!invoice.customerPhone.isNullOrBlank()) {
            canvas.drawText("Phone: ${invoice.customerPhone}", 320f, y, regularPaint)
        }

        y += 18f
        canvas.drawLine(36f, y, PAGE_WIDTH - 36f, y, linePaint)

        // Table Header
        y += 22f
        val tableHeaderBg = Paint().apply { color = Color.rgb(255, 245, 204) }
        canvas.drawRect(36f, y - 14f, PAGE_WIDTH - 36f, y + 8f, tableHeaderBg)
        canvas.drawText("#", 44f, y, boldPaint)
        canvas.drawText("Fruit Item", 68f, y, boldPaint)
        canvas.drawText("Qty (KG)", 315f, y, Paint(boldPaint).apply { textAlign = Paint.Align.RIGHT })
        canvas.drawText("Rate/KG", 425f, y, Paint(boldPaint).apply { textAlign = Paint.Align.RIGHT })
        canvas.drawText("Total", PAGE_WIDTH - 44f, y, Paint(boldPaint).apply { textAlign = Paint.Align.RIGHT })

        y += 20f
        items.forEachIndexed { idx, item ->
            if (y > PAGE_HEIGHT - 160) return@forEachIndexed
            canvas.drawText("${idx + 1}", 44f, y, regularPaint)
            canvas.drawText("${item.fruitNameEn} (${item.fruitNameBn})", 68f, y, regularPaint)
            canvas.drawText(
                String.format(Locale.US, "%.2f", item.quantityKg),
                315f,
                y,
                Paint(regularPaint).apply { textAlign = Paint.Align.RIGHT }
            )
            canvas.drawText(
                formatCurrency(item.unitPricePerKg),
                425f,
                y,
                Paint(regularPaint).apply { textAlign = Paint.Align.RIGHT }
            )
            canvas.drawText(
                formatCurrency(item.lineTotal),
                PAGE_WIDTH - 44f,
                y,
                Paint(regularPaint).apply { textAlign = Paint.Align.RIGHT }
            )
            y += 10f
            canvas.drawLine(36f, y, PAGE_WIDTH - 36f, y, linePaint)
            y += 16f
        }

        // Totals Box
        y += 14f
        val labelX = 360f
        val valueX = PAGE_WIDTH - 44f
        val valueRightPaint = Paint(regularPaint).apply { textAlign = Paint.Align.RIGHT }
        val valueBoldRightPaint = Paint(boldPaint).apply { textAlign = Paint.Align.RIGHT; textSize = 13f }

        canvas.drawText("Subtotal:", labelX, y, regularPaint)
        canvas.drawText(formatCurrency(invoice.subtotal), valueX, y, valueRightPaint)
        y += 18f

        canvas.drawText("Discount:", labelX, y, regularPaint)
        canvas.drawText(formatCurrency(invoice.discount), valueX, y, valueRightPaint)
        y += 12f
        canvas.drawLine(labelX, y, PAGE_WIDTH - 36f, y, darkPaint)
        y += 18f

        canvas.drawText("Grand Total:", labelX, y, Paint(boldPaint).apply { textSize = 13f })
        canvas.drawText(formatCurrency(invoice.grandTotal), valueX, y, valueBoldRightPaint)
        y += 20f

        canvas.drawText("Paid Amount:", labelX, y, regularPaint)
        canvas.drawText(formatCurrency(invoice.paidAmount), valueX, y, valueRightPaint)
        y += 18f

        val duePaint = Paint(boldPaint).apply {
            color = if (invoice.dueAmount > 0.0) Color.rgb(185, 28, 28) else Color.rgb(21, 128, 61)
        }
        canvas.drawText("Remaining Due:", labelX, y, duePaint)
        canvas.drawText(
            formatCurrency(invoice.dueAmount),
            valueX,
            y,
            Paint(duePaint).apply { textAlign = Paint.Align.RIGHT }
        )

        // Footer
        val footerY = PAGE_HEIGHT - 54f
        canvas.drawLine(36f, footerY - 16f, PAGE_WIDTH - 36f, footerY - 16f, linePaint)
        canvas.drawText("Thank you for shopping at ${invoice.shopName}!", 36f, footerY, boldPaint)
        if (!settings?.businessInfo.isNullOrBlank()) {
            canvas.drawText(settings!!.businessInfo!!, 36f, footerY + 14f, mutedPaint)
        }

        doc.finishPage(page)

        val dir = File(context.filesDir, "invoices").apply { if (!exists()) mkdirs() }
        val file = File(dir, "Invoice_${invoice.invoiceNumber.replace("/", "_")}.pdf")
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        return file
    }

    fun generateCustomerStatementPdf(
        context: Context,
        customer: CustomerEntity,
        sales: List<SaleRecord>,
        payments: List<CustomerPaymentRecord>,
        settings: ShopSettings?
    ): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val headerBg = Paint().apply { color = Color.rgb(247, 198, 0) }
        val boldPaint = Paint().apply {
            color = Color.rgb(26, 22, 6)
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 12f
        }
        val regularPaint = Paint().apply { color = Color.rgb(26, 22, 6); isAntiAlias = true; textSize = 10.5f }
        val linePaint = Paint().apply { color = Color.rgb(225, 218, 196); strokeWidth = 1f }

        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 96f, headerBg)
        val logo = loadShopLogo(context, settings)
        if (logo != null) {
            canvas.drawBitmap(Bitmap.createScaledBitmap(logo, 56, 56, true), 36f, 20f, null)
        }
        canvas.drawText(settings?.shopName ?: "Smart Fruit Shop", 104f, 44f, Paint(boldPaint).apply { textSize = 18f })
        canvas.drawText("CUSTOMER STATEMENT", 104f, 66f, regularPaint)

        var y = 126f
        canvas.drawText("Customer: ${customer.name} (${customer.phone})", 36f, y, boldPaint)
        y += 18f
        canvas.drawText(
            "Total Purchases: ${formatCurrency(customer.totalPurchases)}  |  Paid: ${formatCurrency(customer.totalPaid)}  |  Due: ${formatCurrency(customer.remainingDue)}",
            36f,
            y,
            regularPaint
        )
        y += 18f
        canvas.drawLine(36f, y, PAGE_WIDTH - 36f, y, linePaint)

        y += 22f
        canvas.drawText("PURCHASE HISTORY", 36f, y, boldPaint)
        y += 18f
        sales.take(15).forEach { sale ->
            canvas.drawText(
                "${formatDateTime(sale.saleDateMs)} - Inv #${sale.invoiceNumber} - Total: ${formatCurrency(sale.grandTotal)}, Paid: ${formatCurrency(sale.paidAmount)}, Due: ${formatCurrency(sale.dueAmount)}",
                36f,
                y,
                regularPaint
            )
            y += 16f
        }

        y += 16f
        canvas.drawText("PAYMENT RECEIPTS", 36f, y, boldPaint)
        y += 18f
        payments.take(15).forEach { pay ->
            canvas.drawText(
                "${formatDateTime(pay.paymentDateMs)} - Received: ${formatCurrency(pay.amount)} ${pay.note?.let { "($it)" } ?: ""}",
                36f,
                y,
                regularPaint
            )
            y += 16f
        }

        doc.finishPage(page)
        val dir = File(context.filesDir, "reports").apply { if (!exists()) mkdirs() }
        val file = File(dir, "Customer_Statement_${customer.name.replace(" ", "_")}.pdf")
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        return file
    }

    fun generateBusinessReportPdf(
        context: Context,
        title: String,
        periodLabel: String,
        settings: ShopSettings?,
        summaryLines: List<Pair<String, String>>,
        detailLines: List<String>
    ): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val headerBg = Paint().apply { color = Color.rgb(247, 198, 0) }
        val boldPaint = Paint().apply {
            color = Color.rgb(26, 22, 6)
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 12f
        }
        val regularPaint = Paint().apply { color = Color.rgb(26, 22, 6); isAntiAlias = true; textSize = 10.5f }
        val linePaint = Paint().apply { color = Color.rgb(225, 218, 196); strokeWidth = 1f }

        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 96f, headerBg)
        val logo = loadShopLogo(context, settings)
        if (logo != null) {
            canvas.drawBitmap(Bitmap.createScaledBitmap(logo, 56, 56, true), 36f, 20f, null)
        }
        canvas.drawText(settings?.shopName ?: "Smart Fruit Shop", 104f, 44f, Paint(boldPaint).apply { textSize = 18f })
        canvas.drawText("$title ($periodLabel)", 104f, 66f, regularPaint)

        var y = 126f
        canvas.drawText("Generated: ${formatDateTime(System.currentTimeMillis())}", 36f, y, regularPaint)
        y += 20f
        canvas.drawLine(36f, y, PAGE_WIDTH - 36f, y, linePaint)
        y += 22f

        summaryLines.forEach { (k, v) ->
            canvas.drawText(k, 36f, y, boldPaint)
            canvas.drawText(v, PAGE_WIDTH - 36f, y, Paint(boldPaint).apply { textAlign = Paint.Align.RIGHT })
            y += 18f
        }

        y += 12f
        canvas.drawLine(36f, y, PAGE_WIDTH - 36f, y, linePaint)
        y += 22f

        detailLines.take(28).forEach { line ->
            if (y < PAGE_HEIGHT - 48) {
                canvas.drawText(line, 36f, y, regularPaint)
                y += 15f
            }
        }

        doc.finishPage(page)
        val dir = File(context.filesDir, "reports").apply { if (!exists()) mkdirs() }
        val file = File(dir, "${title.replace(" ", "_")}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        return file
    }

    fun getUriForFile(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun viewPdf(context: Context, file: File) {
        val uri = getUriForFile(context, file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Open PDF"))
    }

    fun sharePdf(context: Context, file: File, subject: String) {
        val uri = getUriForFile(context, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share PDF"))
    }

    fun printPdf(context: Context, file: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(file.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileInputStream(file).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }

    fun saveToDownloads(context: Context, file: File): Result<String> {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, file.name)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/SmartFruitShop")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return Result.failure(IllegalStateException("Could not create download entry"))
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(file).use { input -> input.copyTo(out) }
                }
                Result.success("Saved to Downloads/SmartFruitShop/${file.name}")
            } else {
                Result.success("Saved locally: ${file.absolutePath}")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
