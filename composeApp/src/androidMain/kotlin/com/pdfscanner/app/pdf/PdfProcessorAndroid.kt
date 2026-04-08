package com.pdfscanner.app.pdf

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.core.content.FileProvider
import com.pdfscanner.app.AndroidContext
import com.pdfscanner.app.model.FileItem
import com.pdfscanner.app.model.FileType
import com.pdfscanner.app.model.PdfEntry
import java.io.File
import java.io.FileOutputStream

actual class PdfProcessor actual constructor() {

    private val context get() = AndroidContext.appContext

    actual fun convertFileToPdf(item: FileItem, outputDir: String): ConversionResult {
        return when (item.type) {
            FileType.IMAGE -> convertImageToPdf(item.bytes, item.name, outputDir)
            FileType.TEXT -> convertTextToPdf(item.bytes, item.name, outputDir)
            FileType.PDF -> {
                // Déjà un PDF : on le copie simplement
                val outputFile = File(outputDir, item.name)
                outputFile.writeBytes(item.bytes)
                ConversionResult(success = true, outputPath = outputFile.absolutePath)
            }
            FileType.UNKNOWN -> ConversionResult(
                success = false,
                errorMessage = "Format non supporté pour la conversion directe"
            )
        }
    }

    private fun convertImageToPdf(bytes: ByteArray, fileName: String, outputDir: String): ConversionResult {
        return try {
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: return ConversionResult(success = false, errorMessage = "Impossible de décoder l'image")

            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(bitmap.width, bitmap.height, 1).create()
            val page = document.startPage(pageInfo)
            page.canvas.drawBitmap(bitmap, 0f, 0f, null)
            document.finishPage(page)
            bitmap.recycle()

            val outputFile = File(outputDir, fileName.replaceExtension("pdf"))
            FileOutputStream(outputFile).use { document.writeTo(it) }
            document.close()

            ConversionResult(success = true, outputPath = outputFile.absolutePath)
        } catch (e: Exception) {
            ConversionResult(success = false, errorMessage = e.message ?: "Erreur de conversion")
        }
    }

    private fun convertTextToPdf(bytes: ByteArray, fileName: String, outputDir: String): ConversionResult {
        return try {
            val text = bytes.toString(Charsets.UTF_8)
            val document = PdfDocument()
            val paint = Paint().apply {
                textSize = 14f
                color = Color.BLACK
                isAntiAlias = true
            }

            val pageWidth = 595  // A4 en points
            val pageHeight = 842
            val margin = 40f
            val lineHeight = 22f
            val maxWidth = pageWidth - 2 * margin

            val lines = text.split("\n").flatMap { line ->
                wrapText(line, paint, maxWidth)
            }

            var pageNumber = 1
            var lineIndex = 0

            while (lineIndex < lines.size) {
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber++).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas
                var y = margin + lineHeight

                while (lineIndex < lines.size && y < pageHeight - margin) {
                    canvas.drawText(lines[lineIndex], margin, y, paint)
                    y += lineHeight
                    lineIndex++
                }

                document.finishPage(page)
            }

            val outputFile = File(outputDir, fileName.replaceExtension("pdf"))
            FileOutputStream(outputFile).use { document.writeTo(it) }
            document.close()

            ConversionResult(success = true, outputPath = outputFile.absolutePath)
        } catch (e: Exception) {
            ConversionResult(success = false, errorMessage = e.message ?: "Erreur de conversion")
        }
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isEmpty()) return listOf("")
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var currentLine = StringBuilder()

        for (word in words) {
            val test = if (currentLine.isEmpty()) word else "$currentLine $word"
            if (paint.measureText(test) <= maxWidth) {
                currentLine = StringBuilder(test)
            } else {
                if (currentLine.isNotEmpty()) lines.add(currentLine.toString())
                currentLine = StringBuilder(word)
            }
        }
        if (currentLine.isNotEmpty()) lines.add(currentLine.toString())
        return lines
    }

    actual fun mergePdfs(entries: List<PdfEntry>, outputPath: String): ConversionResult {
        return try {
            val document = PdfDocument()
            var pageNumber = 1

            entries.forEach { entry ->
                val tempFile = File.createTempFile("merge_", ".pdf", context.cacheDir)
                tempFile.writeBytes(entry.bytes)

                val pfd = ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY)
                val renderer = PdfRenderer(pfd)

                for (i in 0 until renderer.pageCount) {
                    val srcPage = renderer.openPage(i)
                    val width = srcPage.width
                    val height = srcPage.height

                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(Color.WHITE)
                    srcPage.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                    srcPage.close()

                    val pageInfo = PdfDocument.PageInfo.Builder(width, height, pageNumber++).create()
                    val page = document.startPage(pageInfo)
                    page.canvas.drawBitmap(bitmap, 0f, 0f, null)
                    document.finishPage(page)
                    bitmap.recycle()
                }

                renderer.close()
                pfd.close()
                tempFile.delete()
            }

            val outputFile = File(outputPath)
            FileOutputStream(outputFile).use { document.writeTo(it) }
            document.close()

            ConversionResult(success = true, outputPath = outputFile.absolutePath)
        } catch (e: Exception) {
            ConversionResult(success = false, errorMessage = e.message ?: "Erreur de fusion")
        }
    }

    actual fun getDefaultOutputDir(): String {
        val dir = context.getExternalFilesDir(null) ?: context.filesDir
        return dir.absolutePath
    }

    actual fun shareFile(filePath: String) {
        val file = File(filePath)
        if (!file.exists()) return

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        context.startActivity(
            Intent.createChooser(intent, "Partager le PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    private fun String.replaceExtension(newExt: String): String {
        val baseName = substringBeforeLast('.')
        return "$baseName.$newExt"
    }
}
