
package com.example.videodownloader

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
internal fun VideoDownloaderRoot(
    engineReady: Boolean,
    context: Context
) {
    var splashFinished by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(2250.milliseconds)
        splashFinished = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (!splashFinished) {
            Box(modifier = Modifier.fillMaxSize()) {
                AuroraAnimatedBackground(
                    modifier = Modifier.fillMaxSize(),
                    isActive = true
                )

                AuroraSplashScreen()
            }
        } else {
            DownloaderScreen(
                engineReady = engineReady,
                context = context
            )
        }
    }
}

@Composable
private fun AuroraSplashScreen() {
    val contentAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        delay(760.milliseconds)

        contentAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(620)
        )
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(164.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.10f),
                            Color.White.copy(alpha = 0.025f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(
                    id = R.drawable.icon_transparent
                ),
                contentDescription = "شعار VideoDownloader",
                modifier = Modifier.size(132.dp),
                contentScale = ContentScale.Fit
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "VideoDownloader",
            color = Color.White,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.alpha(contentAlpha.value)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "حمّل فيديوهاتك بجودتك المفضلة، واحفظها على جهازك بسهولة.",
            color = Color(0xFFD0D0D0),
            fontSize = 14.sp,
            lineHeight = 23.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = 34.dp)
                .alpha(contentAlpha.value)
        )
    }
}
