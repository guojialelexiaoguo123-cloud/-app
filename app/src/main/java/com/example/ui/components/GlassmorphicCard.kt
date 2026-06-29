package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun GlassmorphicCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    isDark: Boolean = true,
    borderWidth: Dp = 1.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    
    // Glassmorphic translucent gradients
    val glassBg = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0x221E1E24), // Frosted dark grey
                Color(0x110F0F12)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0x66FFFFFF), // Frosted glossy white
                Color(0x33F5F5F7)
            )
        )
    }

    val glassBorder = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0x33FFFFFF), // Highlight reflection on top border
                Color(0x08FFFFFF),
                Color(0x03FFFFFF)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0x80FFFFFF),
                Color(0x1A000000),
                Color(0x33FFFFFF)
            )
        )
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                // Apply a subtle blur on Android 12+ (SDK 31+)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val blurAmount = 24f
                    renderEffect = android.graphics.RenderEffect.createBlurEffect(
                        blurAmount,
                        blurAmount,
                        android.graphics.Shader.TileMode.CLAMP
                    ).asComposeRenderEffect()
                }
            }
            .clip(shape)
            .background(glassBg)
            .border(BorderStroke(borderWidth, glassBorder), shape)
    ) {
        // Overlay a very subtle specular highlights overlay to make it look "liquid glass"
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    // Top highlight specular line
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                if (isDark) Color(0x11FFFFFF) else Color(0x22FFFFFF),
                                Color.Transparent
                            )
                        ),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius.toPx())
                    )
                }
        ) {
            content()
        }
    }
}
