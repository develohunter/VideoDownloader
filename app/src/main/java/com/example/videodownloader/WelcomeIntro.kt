package com.example.videodownloader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource

@Composable
internal fun WelcomeIntroScreen(
    isLaunching: Boolean,
    onStart: () -> Unit
) {
    var showBrand by remember { mutableStateOf(false) }
    var showDescription by remember { mutableStateOf(false) }
    var showDedication by remember { mutableStateOf(false) }
    var showButton by remember { mutableStateOf(false) }

    val sweepProgress = remember { Animatable(-0.35f) }
    val startButtonPress = rememberPressFeedback()

    LaunchedEffect(Unit) {
        delay(120.milliseconds)
        showBrand = true
        delay(280.milliseconds)
        showDescription = true
        delay(330.milliseconds)
        showDedication = true
        delay(260.milliseconds)
        showButton = true
    }

    LaunchedEffect(Unit) {
        delay(260.milliseconds)
        sweepProgress.animateTo(
            targetValue = 1.2f,
            animationSpec = tween(
                durationMillis = 1250,
                easing = FastOutSlowInEasing
            )
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AuroraAnimatedBackground(
            modifier = Modifier.fillMaxSize(),
            isActive = true
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AnimatedVisibility(
                visible = showBrand,
                enter = fadeIn(tween(700))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(148.dp)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.12f),
                                        Color.White.copy(alpha = 0.035f),
                                        Color.Transparent
                                    )
                                ),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.icon_transparent),
                            contentDescription = "شعار VideoDownloader",
                            modifier = Modifier.size(124.dp),
                            contentScale = ContentScale.Fit
                        )
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    Text(
                        text = "VideoDownloader",
                        color = Color(0xFFF5F5F5),
                        fontSize = 29.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.2.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .width(176.dp)
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(Color(0x554F4F4F))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(0.28f)
                        .graphicsLayer {
                            translationX = 176.dp.toPx() * sweepProgress.value
                        }
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0xFFE8E8E8),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }

            Spacer(modifier = Modifier.height(30.dp))

            AnimatedVisibility(
                visible = showDescription,
                enter = fadeIn(tween(650)) +
                        slideInVertically(
                            initialOffsetY = { it / 5 },
                            animationSpec = tween(650, easing = FastOutSlowInEasing)
                        )
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "فيديوهاتك، بجودتك المفضلة.",
                        color = Color(0xFFF5F5F5),
                        fontSize = 21.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "نزّل من YouTube وFacebook وInstagram وTikTok، واختر الجودة المناسبة.",
                        color = Color(0xFFC6C6C6),
                        fontSize = 15.sp,
                        lineHeight = 25.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "تابع تقدّم التنزيل، واحفظ الفيديو مباشرةً على جهازك.",
                        color = Color(0xFFC6C6C6),
                        fontSize = 15.sp,
                        lineHeight = 25.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(34.dp))

            AnimatedVisibility(
                visible = showDedication,
                enter = fadeIn(tween(850)) +
                        slideInVertically(
                            initialOffsetY = { it / 6 },
                            animationSpec = tween(850, easing = FastOutSlowInEasing)
                        )
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(1.dp)
                            .background(Color(0x88999999))
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "إهداء إلى من أحب",
                        color = Color(0xFFE0E0E0),
                        fontFamily = FontFamily.Serif,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Normal,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(34.dp))

            AnimatedVisibility(
                visible = showButton,
                enter = fadeIn(tween(600)) +
                        slideInVertically(
                            initialOffsetY = { it / 4 },
                            animationSpec = tween(600, easing = FastOutSlowInEasing)
                        )
            ) {
                Button(
                    onClick = onStart,
                    enabled = !isLaunching,
                    interactionSource = startButtonPress.interactionSource,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .graphicsLayer {
                            scaleX = startButtonPress.scale
                            scaleY = startButtonPress.scale
                            translationY = startButtonPress.offsetY.toPx()
                        },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF4F4F4),
                        disabledContainerColor = Color(0xFF555555)
                    )
                ) {
                    if (isLaunching) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(19.dp),
                            color = Color(0xFF050505),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(11.dp))
                    }
                    Text(
                        text = if (isLaunching) "جارٍ تجهيز التطبيق..." else "بدء استخدام التطبيق",
                        color = Color(0xFF050505),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}