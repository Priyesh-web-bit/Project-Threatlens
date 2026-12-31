package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.SurfaceElevated

/**
 * GPU-friendly iOS-inspired liquid glass specular rim brush.
 * Uses crisp directional highlights without costly per-frame blur allocations so UI stays silky smooth.
 */
fun liquidGlassBorderBrush(
    accent: Color = Color.White,
    topAlpha: Float = 0.28f,
    midAlpha: Float = 0.08f,
    bottomAlpha: Float = 0.16f
): Brush = Brush.linearGradient(
    colors = listOf(
        accent.copy(alpha = topAlpha),
        accent.copy(alpha = midAlpha),
        ElectricBlue.copy(alpha = bottomAlpha)
    )
)

fun liquidGlassSurfaceBrush(
    tint: Color = SurfaceElevated,
    topAlpha: Float = 0.78f,
    bottomAlpha: Float = 0.56f
): Brush = Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.08f),
        tint.copy(alpha = topAlpha),
        tint.copy(alpha = bottomAlpha)
    )
)

/**
 * Tactile spring-scale modifier giving iOS-style bouncy liquid press response.
 */
@Composable
fun Modifier.liquidPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "liquidPressScale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    tint: Color = SurfaceElevated,
    borderAccent: Color = Color.White,
    borderAlphaTop: Float = 0.26f,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val baseModifier = if (onClick != null) {
        modifier
            .liquidPressScale(interactionSource, pressedScale = 0.985f)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = ElectricBlue.copy(alpha = 0.3f)),
                onClick = onClick
            )
    } else {
        modifier
    }

    Surface(
        modifier = baseModifier,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = liquidGlassBorderBrush(accent = borderAccent, topAlpha = borderAlphaTop)
        )
    ) {
        Box(
            modifier = Modifier
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.085f),
                            tint.copy(alpha = 0.72f),
                            tint.copy(alpha = 0.58f)
                        )
                    )
                ),
            content = content
        )
    }
}

@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: Color = CobaltPrimary,
    glowAccent: Color = ElectricBlue,
    shape: Shape = RoundedCornerShape(999.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val alpha = if (enabled) 1f else 0.45f

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .liquidPressScale(interactionSource, pressedScale = 0.95f)
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = Color.White.copy(alpha = 0.3f)),
                onClick = onClick
            ),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.5f * alpha),
                    glowAccent.copy(alpha = 0.55f * alpha),
                    Color.White.copy(alpha = 0.16f * alpha)
                )
            )
        )
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            glowAccent.copy(alpha = 0.42f * alpha),
                            accent.copy(alpha = 0.72f * alpha),
                            accent.copy(alpha = 0.88f * alpha)
                        )
                    )
                )
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
fun LiquidGlassSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: Color = ElectricBlue,
    shape: Shape = RoundedCornerShape(999.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val alpha = if (enabled) 1f else 0.45f

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .liquidPressScale(interactionSource, pressedScale = 0.95f)
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = accent.copy(alpha = 0.25f)),
                onClick = onClick
            ),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.34f * alpha),
                    accent.copy(alpha = 0.48f * alpha),
                    Color.White.copy(alpha = 0.12f * alpha)
                )
            )
        )
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.14f * alpha),
                            accent.copy(alpha = 0.14f * alpha),
                            SurfaceElevated.copy(alpha = 0.52f * alpha)
                        )
                    )
                )
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
fun LiquidGlassCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerTint: Color = ElectricBlue,
    size: Dp = 48.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val alpha = if (enabled) 1f else 0.45f

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .liquidPressScale(interactionSource, pressedScale = 0.91f)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = Color.White.copy(alpha = 0.3f)),
                onClick = onClick
            ),
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.45f * alpha),
                    containerTint.copy(alpha = 0.4f * alpha)
                )
            )
        )
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = size)
                .padding(0.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.16f * alpha),
                            containerTint.copy(alpha = 0.24f * alpha),
                            containerTint.copy(alpha = 0.36f * alpha)
                        )
                    )
                ),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

@Composable
fun PriyeshWatermark(
    modifier: Modifier = Modifier
) {
    Text(
        text = "Developed by Priyesh",
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 9.5.sp,
            letterSpacing = 0.5.sp,
            fontWeight = FontWeight.Medium
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.46f),
        modifier = modifier
    )
}
