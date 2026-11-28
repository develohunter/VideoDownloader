package com.example.videodownloader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.videodownloader.ui.theme.VideoDownloaderTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        DownloadStorageMaintenance.runOnce(applicationContext)
        DownloadEngineState.initialize(applicationContext)

        setContent {
            VideoDownloaderTheme {
                VideoDownloaderRoot(
                    engineReady = DownloadEngineState.engineReady,
                    context = this@MainActivity
                )
            }
        }
    }
}