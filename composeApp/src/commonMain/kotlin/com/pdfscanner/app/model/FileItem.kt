package com.pdfscanner.app.model

import kotlin.random.Random

enum class FileType {
    IMAGE, TEXT, PDF, UNKNOWN;

    val label: String
        get() = when (this) {
            IMAGE -> "Image"
            TEXT -> "Texte"
            PDF -> "PDF"
            UNKNOWN -> "Autre"
        }
}

data class FileItem(
    val id: String = Random.nextLong().toString(),
    val name: String,
    val bytes: ByteArray,
    val type: FileType
) {
    override fun equals(other: Any?) = other is FileItem && id == other.id
    override fun hashCode() = id.hashCode()
}

data class PdfEntry(
    val id: String = Random.nextLong().toString(),
    val name: String,
    val bytes: ByteArray
) {
    override fun equals(other: Any?) = other is PdfEntry && id == other.id
    override fun hashCode() = id.hashCode()
}

fun getFileType(filename: String): FileType {
    val ext = filename.substringAfterLast('.', "").lowercase()
    return when (ext) {
        "jpg", "jpeg", "png", "gif", "bmp", "webp" -> FileType.IMAGE
        "txt", "csv", "json", "xml", "html", "htm",
        "md", "log", "kt", "java", "py", "js", "ts",
        "css", "sh", "yaml", "yml", "toml", "ini", "conf" -> FileType.TEXT
        "pdf" -> FileType.PDF
        else -> FileType.UNKNOWN
    }
}
