package com.pdfscanner.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

object AndroidContext {
    lateinit var appContext: Context
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AndroidContext.appContext = applicationContext
        enableEdgeToEdge()
        setContent {
            App()
        }
    }
}
