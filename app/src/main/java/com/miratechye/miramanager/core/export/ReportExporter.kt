package com.miratechye.miramanager.core.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object ReportExporter {

    private fun exportDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun safeFileName(base: String): String =
        base.replace(Regex("""[^\p{L}\p{N}_-]+"""), "_").take(40).ifBlank { "mira_report" }

    fun generatePdf(
        context: Context,
        title: String,
        period: String,
        kpis: List<Pair<String, String>>,
        sections: List<Pair<String, List<String>>>
    ): File {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = 48f

        val titlePaint = Paint().apply {
            color = Color.rgb(18, 24, 38)
            textSize = 18f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 11f
            isAntiAlias = true
        }
        val secPaint = Paint().apply {
            color = Color.rgb(180, 130, 20)
            textSize = 13f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 10.5f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.rgb(212, 175, 55)
            strokeWidth = 1.5f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 40f) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 44f
            }
        }

        canvas.drawText("MIRA ID MANAGER — $title", 32f, y, titlePaint)
        y += 18f
        canvas.drawText("الفترة: $period", 32f, y, subPaint)
        y += 12f
        canvas.drawLine(32f, y, (pageWidth - 32).toFloat(), y, linePaint)
        y += 20f

        if (kpis.isNotEmpty()) {
            canvas.drawText("المؤشرات الرئيسية (KPIs)", 32f, y, secPaint)
            y += 16f
            kpis.forEach { (k, v) ->
                ensureSpace(18f)
                canvas.drawText("• $k : $v", 40f, y, bodyPaint)
                y += 16f
            }
            y += 10f
        }

        sections.forEach { (secTitle, lines) ->
            ensureSpace(28f)
            canvas.drawText(secTitle, 32f, y, secPaint)
            y += 16f
            lines.forEach { ln ->
                ensureSpace(16f)
                canvas.drawText(ln.take(96), 36f, y, bodyPaint)
                y += 15f
            }
            y += 10f
        }

        doc.finishPage(page)
        val outFile = File(exportDir(context), "${safeFileName(title)}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    fun generateCsv(
        context: Context,
        title: String,
        period: String,
        kpis: List<Pair<String, String>>,
        sections: List<Pair<String, List<String>>>
    ): File {
        val sb = StringBuilder()
        // UTF-8 BOM so Microsoft Excel displays Arabic cleanly
        sb.append('\uFEFF')
        sb.appendLine("MIRA ID MANAGER,$title")
        sb.appendLine("الفترة,$period")
        sb.appendLine()
        if (kpis.isNotEmpty()) {
            sb.appendLine("المؤشر,القيمة")
            kpis.forEach { (k, v) ->
                sb.appendLine("\"${k.replace("\"", "\"\"")}\",\"${v.replace("\"", "\"\"")}\"")
            }
            sb.appendLine()
        }
        sections.forEach { (secTitle, lines) ->
            sb.appendLine(secTitle)
            lines.forEach { ln ->
                sb.appendLine("\"${ln.replace("\"", "\"\"")}\"")
            }
            sb.appendLine()
        }
        val outFile = File(exportDir(context), "${safeFileName(title)}.csv")
        outFile.writeText(sb.toString(), Charsets.UTF_8)
        return outFile
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun printPdf(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination?.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }
}
