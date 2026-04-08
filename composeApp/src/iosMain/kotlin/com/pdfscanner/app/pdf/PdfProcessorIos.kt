package com.pdfscanner.app.pdf

import com.pdfscanner.app.model.FileItem
import com.pdfscanner.app.model.FileType
import com.pdfscanner.app.model.PdfEntry
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.*
import platform.PDFKit.PDFDocument
import platform.PDFKit.PDFPage
import platform.UIKit.*

@OptIn(ExperimentalForeignApi::class)
actual class PdfProcessor actual constructor() {

    actual fun convertFileToPdf(item: FileItem, outputDir: String): ConversionResult {
        return when (item.type) {
            FileType.IMAGE -> convertImageToPdf(item.bytes, item.name, outputDir)
            FileType.TEXT -> convertTextToPdf(item.bytes, item.name, outputDir)
            FileType.PDF -> {
                val outputFile = "$outputDir/${item.name}"
                val data = item.bytes.toNSData()
                val url = NSURL.fileURLWithPath(outputFile)
                data.writeToURL(url, atomically = true)
                ConversionResult(success = true, outputPath = outputFile)
            }
            FileType.UNKNOWN -> ConversionResult(
                success = false,
                errorMessage = "Format non supporté pour la conversion directe"
            )
        }
    }

    private fun convertImageToPdf(bytes: ByteArray, fileName: String, outputDir: String): ConversionResult {
        return try {
            val nsData = bytes.toNSData()
            val image = UIImage(data = nsData)
                ?: return ConversionResult(success = false, errorMessage = "Impossible de décoder l'image")

            val pdfDocument = PDFDocument()
            val page = PDFPage(image = image)
            pdfDocument.insertPage(page, atIndex = 0)

            val outputPath = "$outputDir/${fileName.replaceExtension("pdf")}"
            val url = NSURL.fileURLWithPath(outputPath)
            pdfDocument.writeToURL(url)

            ConversionResult(success = true, outputPath = outputPath)
        } catch (e: Exception) {
            ConversionResult(success = false, errorMessage = e.message ?: "Erreur de conversion")
        }
    }

    private fun convertTextToPdf(bytes: ByteArray, fileName: String, outputDir: String): ConversionResult {
        return try {
            val text = bytes.toString(charset = Charsets.UTF_8)
            val pageWidth = 595.0
            val pageHeight = 842.0
            val margin = 40.0

            val format = UIGraphicsPDFRendererFormat()
            val renderer = UIGraphicsPDFRenderer(
                bounds = CGRectMake(0.0, 0.0, pageWidth, pageHeight),
                format = format
            )

            val pdfData = renderer.PDFDataWithActions { context ->
                context?.beginPage()
                val attributes = mapOf<Any?, Any>(
                    NSFontAttributeName to UIFont.systemFontOfSize(12.0),
                    NSForegroundColorAttributeName to UIColor.blackColor
                )
                val rect = CGRectMake(margin, margin, pageWidth - 2 * margin, pageHeight - 2 * margin)
                text.drawInRect(rect, withAttributes = attributes)
            }

            val outputPath = "$outputDir/${fileName.replaceExtension("pdf")}"
            val url = NSURL.fileURLWithPath(outputPath)
            pdfData.writeToURL(url, atomically = true)

            ConversionResult(success = true, outputPath = outputPath)
        } catch (e: Exception) {
            ConversionResult(success = false, errorMessage = e.message ?: "Erreur de conversion")
        }
    }

    actual fun mergePdfs(entries: List<PdfEntry>, outputPath: String): ConversionResult {
        return try {
            val mergedDocument = PDFDocument()
            var pageIndex = 0L

            entries.forEach { entry ->
                val nsData = entry.bytes.toNSData()
                val doc = PDFDocument(data = nsData)
                    ?: return@forEach

                for (i in 0 until doc.pageCount.toInt()) {
                    val page = doc.pageAtIndex(i.toLong()) ?: continue
                    mergedDocument.insertPage(page, atIndex = pageIndex++)
                }
            }

            val url = NSURL.fileURLWithPath(outputPath)
            mergedDocument.writeToURL(url)

            ConversionResult(success = true, outputPath = outputPath)
        } catch (e: Exception) {
            ConversionResult(success = false, errorMessage = e.message ?: "Erreur de fusion")
        }
    }

    actual fun getDefaultOutputDir(): String {
        val paths = NSSearchPathForDirectoriesInDomains(
            NSDocumentDirectory,
            NSUserDomainMask,
            true
        )
        return (paths.firstOrNull() as? String) ?: ""
    }

    actual fun shareFile(filePath: String) {
        val url = NSURL.fileURLWithPath(filePath)
        val activityController = UIActivityViewController(
            activityItems = listOf(url),
            applicationActivities = null
        )

        UIApplication.sharedApplication.keyWindow
            ?.rootViewController
            ?.presentViewController(activityController, animated = true, completion = null)
    }

    private fun String.replaceExtension(newExt: String): String {
        val baseName = substringBeforeLast('.')
        return "$baseName.$newExt"
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun ByteArray.toNSData(): NSData {
    return if (isEmpty()) {
        NSData()
    } else {
        usePinned { pinned ->
            NSData.create(bytes = pinned.addressOf(0), length = size.toULong())
        }
    }
}
