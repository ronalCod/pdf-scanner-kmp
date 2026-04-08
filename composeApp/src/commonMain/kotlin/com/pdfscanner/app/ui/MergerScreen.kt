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
import com.pdfscanner.app.model.PdfEntry
import com.pdfscanner.app.pdf.ConversionResult
import com.pdfscanner.app.pdf.PdfProcessor
import io.github.vinceglb.filekit.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.core.PickerMode
import io.github.vinceglb.filekit.core.PickerType
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MergerScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val pdfProcessor = remember { PdfProcessor() }

    var pdfEntries by remember { mutableStateOf(listOf<PdfEntry>()) }
    var isProcessing by remember { mutableStateOf(false) }
    var mergeResult by remember { mutableStateOf<ConversionResult?>(null) }

    val launcher = rememberFilePickerLauncher(
        type = PickerType.File(extensions = listOf("pdf")),
        mode = PickerMode.Multiple()
    ) { files ->
        scope.launch {
            files?.forEach { platformFile ->
                val bytes = platformFile.readBytes()
                pdfEntries = pdfEntries + PdfEntry(name = platformFile.name, bytes = bytes)
            }
            mergeResult = null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Fusionner des PDFs") },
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
                Text("Ajouter des PDFs")
            }

            Spacer(Modifier.height(16.dp))

            if (pdfEntries.isNotEmpty()) {
                Text(
                    "PDFs à fusionner (${pdfEntries.size}) — dans l'ordre de la liste",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(pdfEntries, key = { it.id }) { entry ->
                        PdfEntryRow(
                            entry = entry,
                            index = pdfEntries.indexOf(entry) + 1,
                            onRemove = {
                                pdfEntries = pdfEntries - entry
                                mergeResult = null
                            }
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = {
                        scope.launch {
                            isProcessing = true
                            mergeResult = null
                            val outputDir = pdfProcessor.getDefaultOutputDir()
                            val timestamp = getCurrentTimeMillis()
                            val outputPath = "$outputDir/fusion_$timestamp.pdf"
                            mergeResult = pdfProcessor.mergePdfs(pdfEntries, outputPath)
                            isProcessing = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isProcessing && pdfEntries.size >= 2
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Fusion en cours...")
                    } else {
                        Icon(Icons.Default.MergeType, null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (pdfEntries.size < 2) "Ajoutez au moins 2 PDFs"
                            else "Fusionner (${pdfEntries.size} PDFs)"
                        )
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
                            Icons.Default.MergeType,
                            null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Aucun PDF sélectionné",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Ajoutez au minimum 2 fichiers PDF",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            }

            mergeResult?.let { result ->
                Spacer(Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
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
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (result.success) Icons.Default.CheckCircle else Icons.Default.Error,
                            contentDescription = null,
                            tint = if (result.success) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (result.success) "Fusion réussie !" else "Échec de la fusion",
                                fontWeight = FontWeight.SemiBold
                            )
                            if (!result.success) {
                                Text(result.errorMessage, fontSize = 12.sp)
                            }
                        }
                        if (result.success) {
                            IconButton(onClick = { pdfProcessor.shareFile(result.outputPath) }) {
                                Icon(Icons.Default.Share, "Partager")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PdfEntryRow(entry: PdfEntry, index: Int, onRemove: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        "$index",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontSize = 14.sp
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Icon(
                Icons.Default.PictureAsPdf,
                null,
                tint = MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.width(8.dp))
            Text(
                entry.name,
                modifier = Modifier.weight(1f),
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp
            )
            IconButton(onClick = onRemove) {
                Icon(Icons.Default.Close, "Retirer")
            }
        }
    }
}

expect fun getCurrentTimeMillis(): Long
