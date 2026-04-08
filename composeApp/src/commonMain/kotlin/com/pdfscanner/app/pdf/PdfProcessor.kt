package com.pdfscanner.app.pdf

import com.pdfscanner.app.model.FileItem
import com.pdfscanner.app.model.PdfEntry

data class ConversionResult(
    val success: Boolean,
    val outputPath: String = "",
    val errorMessage: String = ""
)

expect class PdfProcessor() {
    /** Convertit un fichier (image ou texte) en PDF et retourne le chemin du fichier créé */
    fun convertFileToPdf(item: FileItem, outputDir: String): ConversionResult

    /** Fusionne plusieurs PDFs (fournis en bytes) en un seul fichier */
    fun mergePdfs(entries: List<PdfEntry>, outputPath: String): ConversionResult

    /** Retourne le dossier de sortie par défaut sur la plateforme */
    fun getDefaultOutputDir(): String

    /** Lance le partage natif du fichier */
    fun shareFile(filePath: String)
}
