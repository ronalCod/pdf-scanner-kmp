package com.pdfscanner.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import com.pdfscanner.app.ui.HomeScreen
import com.pdfscanner.app.ui.MergerScreen
import com.pdfscanner.app.ui.ScannerScreen

enum class Screen { HOME, SCANNER, MERGER }

@Composable
fun App() {
    MaterialTheme(colorScheme = lightColorScheme()) {
        var currentScreen by remember { mutableStateOf(Screen.HOME) }

        when (currentScreen) {
            Screen.HOME -> HomeScreen(
                onScannerClick = { currentScreen = Screen.SCANNER },
                onMergerClick = { currentScreen = Screen.MERGER }
            )
            Screen.SCANNER -> ScannerScreen(
                onBack = { currentScreen = Screen.HOME }
            )
            Screen.MERGER -> MergerScreen(
                onBack = { currentScreen = Screen.HOME }
            )
        }
    }
}
