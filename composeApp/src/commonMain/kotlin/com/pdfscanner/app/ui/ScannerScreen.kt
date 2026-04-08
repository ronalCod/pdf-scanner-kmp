package com.pdfscanner.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pdfscanner.app.model.FileItem
import com.pdfscanner.app.model.FileType
import com.pdfscanner.app.model.getFileType
import com.pdfscanner.app.pdf.ConversionResult
import com.pdfscanner.app.pdf.PdfProcessor
import io.github.vinceglb.filekit.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.core.PickerMode
import io.github.vinceglb.filekit.core.PickerType
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val pdfProcessor = remember { PdfProcessor() }

    var selectedFiles by remember { mutableStateOf(listOf<FileItem>()) }
    var isProcessing by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf(listOf<Pair<String, ConversionResult>>()) }

    val launcher = rememberFilePickerLauncher(
        type = PickerType.File(
            extensions = listOf(
                "jpg", "jpeg", "png", "gif", "bmp", "webp",
                "pdf", "txt", "csv", "json", "xml", "html", "htm",
                "md", "log", "kt", "java", "py", "js", "ts"
            )
        ),
        mode = PickerMode.Multiple()
    ) { files ->
        scope.launch {
            files?.forEach { platformFile ->
                val bytes = platformFile.readBytes()
                val item = FileItem(
                    name = platformFile.name,
                    bytes = bytes,
                    type = getFileType(platformFile.name)
                )
                selectedFiles = selectedFiles + item
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Convertir en PDF") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Button(
                onClick = { launcher.launch() },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isProcessing
            ) {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(8.dp))
                Text("Sélectionner des fichiers")
            }

            Spacer(Modifier.height(16.dp))

            if (selectedFiles.isNotEmpty()) {
                Text(
                    "Fichiers sélectionnés (${selectedFiles.size})",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(selectedFiles, key = { it.id }) { file ->
                        FileItemRow(
                            file = file,
                            onRemove = { selectedFiles = selectedFiles - file }
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = {
                        scope.launch {
                            isProcessing = true
                            results = emptyList()
                            val outputDir = pdfProcessor.getDefaultOutputDir()
                            results = selectedFiles.map { file ->
                                val result = if (file.type == FileType.UNKNOWN) {
                                    ConversionResult(
                                        success = false,
                                        errorMessage = "Type non supporté. Utilisez l'impression système."
                                    )
                                } else {
                                    pdfProcessor.convertFileToPdf(file, outputDir)
                                }
                                file.name to result
                            }
                            isProcessing = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isProcessing
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Conversion en cours...")
                    } else {
                        Icon(Icons.Default.PictureAsPdf, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Convertir en PDF")
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.FileOpen,
                            null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Aucun fichier sélectionné",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (results.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                Text("Résultats :", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Spacer(Modifier.height(8.dp))
                results.forEach { (name, result) ->
                    ConversionResultRow(
                        fileName = name,
                        result = result,
                        onShare = { pdfProcessor.shareFile(result.outputPath) }
                    )
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
fun FileItemRow(file: FileItem, onRemove: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = when (file.type) {
                    FileType.IMAGE -> Icons.Default.Image
                    FileType.TEXT -> Icons.Default.Article
                    FileType.PDF -> Icons.Default.PictureAsPdf
                    FileType.UNKNOWN -> Icons.Default.InsertDriveFile
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(file.name, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                Text(
                    file.type.label,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Default.Close, "Retirer")
            }
        }
    }
}

@Composable
fun ConversionResultRow(
    fileName: String,
    result: ConversionResult,
    onShare: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (result.success)
                MaterialTheme.colorScheme.secondaryContainer
            else
                MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (result.success) Icons.Default.CheckCircle else Icons.Default.Error,
                contentDescription = null,
                tint = if (result.success)
                    MaterialTheme.colorScheme.secondary
                else
                    MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(fileName, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(
                    if (result.success) "Converti avec succès" else result.errorMessage,
                    fontSize = 12.sp
                )
            }
            if (result.success) {
                IconButton(onClick = onShare) {
                    Icon(Icons.Default.Share, "Partager")
                }
            }
        }
    }
}
