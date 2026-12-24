package com.example.smartattendance.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.smartattendance.ui.theme.Brand600
import com.example.smartattendance.ui.theme.Brand800
import com.example.smartattendance.ui.theme.Accent600
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onTimeout: () -> Unit) {
    val iconScale  = remember { Animatable(0.4f) }
    val iconAlpha  = remember { Animatable(0f) }
    val textAlpha  = remember { Animatable(0f) }
    val textSlide  = remember { Animatable(30f) }
    val subAlpha   = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            iconAlpha.animateTo(1f, tween(400))
        }
        launch {
            iconScale.animateTo(1f, tween(500, easing = EaseOutBack))
        }
        delay(300)
        launch {
            textAlpha.animateTo(1f, tween(400))
            textSlide.animateTo(0f, tween(400, easing = EaseOut))
        }
        delay(200)
        launch {
            subAlpha.animateTo(1f, tween(400))
        }
        delay(680)
        onTimeout()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Brand800,Brand800,Accent600)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Icon circle
            Surface(
                modifier  = Modifier
                    .size(100.dp)
                    .scale(iconScale.value)
                    .alpha(iconAlpha.value),
                shape     = androidx.compose.foundation.shape.RoundedCornerShape(32.dp),
                color     = Color(0xFF95E4D6),
                shadowElevation = 0.dp,
                tonalElevation = 0.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector        = Icons.Default.QrCodeScanner,
                        contentDescription = null,
                        tint               = Brand800,
                        modifier           = Modifier.size(52.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text     = "Smart Attendance",
                style    = MaterialTheme.typography.headlineMedium,
                color    = Color.White,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .alpha(textAlpha.value)
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text  = "Classes   /   Attendance   /   Insights",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.75f),
                modifier = Modifier.alpha(subAlpha.value)
            )
        }
    }
}
