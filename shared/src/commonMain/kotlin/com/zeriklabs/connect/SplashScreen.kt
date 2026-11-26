package com.zeriklabs.connect

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onSplashFinished: () -> Unit
) {
    val scale = remember { Animatable(0.85f) }
    val alpha = remember { Animatable(0.2f) }

    LaunchedEffect(Unit) {
        scale.animateTo(
            targetValue = 1.0f,
            animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing)
        )
        alpha.animateTo(
            targetValue = 1.0f,
            animationSpec = tween(durationMillis = 500)
        )
        delay(700)
        onSplashFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF8B3CFF),
                        Color(0xFF4C1CD6),
                        Color(0xFF13092C),
                        Color(0xFF090A0F)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(1200f, 1200f)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .scale(scale.value)
                .graphicsLayer { this.alpha = alpha.value },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0x33FFFFFF), Color(0x00FFFFFF))
                        )
                    )
                    .border(1.dp, Color(0x40FFFFFF), RoundedCornerShape(30.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(76.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val cDiameter = size.width * 0.7f
                    val strokeW = size.width * 0.12f
                    val topLeft = Offset(cx - cDiameter / 2f, cy - cDiameter / 2f)
                    val arcSize = Size(cDiameter, cDiameter)

                    // Shadow
                    drawArc(
                        color = Color.Black.copy(alpha = 0.5f),
                        startAngle = 45f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = topLeft + Offset(0f, strokeW * 0.2f),
                        size = arcSize,
                        style = Stroke(width = strokeW + 2.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Main White C
                    drawArc(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.White, Color(0xFFE5D5FF)),
                            start = Offset(topLeft.x, topLeft.y),
                            end = Offset(topLeft.x + cDiameter, topLeft.y + cDiameter)
                        ),
                        startAngle = 45f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "CONNECT",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "CAR CONTROLLER",
                color = Color(0xFFD3C2FF),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.sp
            )
        }
    }
}
