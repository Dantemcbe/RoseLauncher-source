package com.dantekt.roselauncher.router.splash

import android.graphics.BitmapFactory
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dantekt.roselauncher.R
import com.dantekt.roselauncher.game.AccountManager
import kotlinx.coroutines.launch

private const val SPLASH_DURATION_MS = 2400





@Composable
fun SplashScreen(onFinished: () -> Unit) {
    var progress by remember { mutableFloatStateOf(0f) }
    val context = LocalContext.current
    val letterR: ImageBitmap = remember {
        BitmapFactory.decodeResource(context.resources, R.drawable.splash_r).asImageBitmap()
    }
    val letterL: ImageBitmap = remember {
        BitmapFactory.decodeResource(context.resources, R.drawable.splash_l).asImageBitmap()
    }
    val box = remember { SplashLayout.box() }

    LaunchedEffect(Unit) {

        runCatching { AccountManager.isLoading }
        launch {
            animate(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = tween(SPLASH_DURATION_MS, easing = LinearEasing)
            ) { value, _ -> progress = value }
        }
    }

    LaunchedEffect(progress) {
        if (progress >= 1f) onFinished()
    }


    val slidePhase = FastOutSlowInEasing.transform(segment(progress, 0f, 0.45f))
    val exitAlpha = 1f - segment(progress, 0.92f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .alpha(exitAlpha),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .width(250.dp)
                    .aspectRatio(box.w / box.h)
            ) {
                drawJoinedMonogram(
                    letterR = letterR,
                    letterL = letterL,
                    box = box,
                    slideFraction = 1f - slidePhase,
                    alpha = (slidePhase * 1.5f).coerceIn(0f, 1f)
                )
            }

            Text(
                text = "ROSE LAUNCHER",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 6.sp
            )
        }
    }
}

private fun segment(progress: Float, from: Float, to: Float): Float =
    ((progress - from) / (to - from)).coerceIn(0f, 1f)
