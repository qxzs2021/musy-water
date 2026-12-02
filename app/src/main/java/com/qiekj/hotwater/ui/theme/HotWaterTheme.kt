package com.qiekj.hotwater.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

object HotWaterColors {
    // 官方 Claude/Anthropic 品牌 token（ashwingopalsamy/claude-code-theme 的 brand-tokens.md）。
    // 主色珊瑚橙/赤陶，深色为接近纯黑的暖黑 #141413，层次清晰。
    // Palette mode is Compose state so every screen and the bottom bar recompose when the user switches themes.
    private var dark by mutableStateOf(false)
    fun setDarkMode(value: Boolean) { dark = value }
    val Primary get() = if (dark) Color(0xFFD4967E) else Color(0xFFCC785C)
    val PrimaryDim get() = if (dark) Color(0xFFE0AB96) else Color(0xFFB85F3D)
    val PrimaryLite get() = Color(0xFFEBDBBC)
    val Bg get() = if (dark) Color(0xFF141413) else Color(0xFFFAF9F5)
    val Surface get() = if (dark) Color(0xFF1A1917) else Color(0xFFF0EEE6)
    val OnSurface get() = if (dark) Color(0xFFEAE7DF) else Color(0xFF1A1917)
    val OnSurfaceVar get() = if (dark) Color(0xFFA9A39A) else Color(0xFF6B665F)
    val Muted get() = if (dark) Color(0xFFA9A39A) else Color(0xFF6B665F)
    val Hint get() = if (dark) Color(0xFF6B665F) else Color(0xFF8D877D)
    val OutlineVar get() = if (dark) Color(0xFF2B2A27) else Color(0xFFD9D5CC)
    val DividerSoft get() = if (dark) Color(0xFF2B2A27) else Color(0xFFEAE7DF)
    val WaterBlue get() = if (dark) Color(0xFF61AAF2) else Color(0xFF207FDE)
    val Dark get() = if (dark) Color(0xFF000000) else Color(0xFF2B2A27)
    val DisabledBg get() = if (dark) Color(0xFF2B2A27) else Color(0xFFD9D5CC)
    val DisabledFg get() = if (dark) Color(0xFF6B665F) else Color(0xFF8D877D)
    val OnlineGreen get() = if (dark) Color(0xFF9ACA86) else Color(0xFF2E7C4C)
    val OfflineGray get() = if (dark) Color(0xFFA9A39A) else Color(0xFF8D877D)
    val Danger get() = if (dark) Color(0xFFD47563) else Color(0xFFA84B3A)
    val EggRed get() = if (dark) Color(0xFFD47563) else Color(0xFFA84B3A)
    val PillTint get() = if (dark) Color(0x33D4967E) else Color(0x1FCC785C)
    val MoreChipBg get() = if (dark) Color(0xFF2B2A27) else Color(0xFFEAE7DF)
    val LockIdle get() = if (dark) Color(0xFFA9A39A) else Color(0xFF8D877D)
    val DotsIdle get() = if (dark) Color(0xFF2B2A27) else Color(0xFFD9D5CC)
}

object HotWaterMotion {
    val SpringEasing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1.0f)
    val SwipeEasing = CubicBezierEasing(0.87f, 0.05f, 0.02f, 0.97f)
    val MorphEasing = CubicBezierEasing(0.45f, 0f, 0.25f, 1.15f)
    val OutFastEasing = CubicBezierEasing(0.16f, 0.7f, 0.3f, 1f)

    fun <T> bouncySpring() = spring<T>(
        dampingRatio = 0.66f,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> crispSpring() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessMedium
    )
}

@Composable
fun HotWaterTheme(mode: String = "system", content: @Composable () -> Unit) {
    val dark = when (mode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    HotWaterColors.setDarkMode(dark)
    val scheme = if (dark) darkColorScheme(
        primary = HotWaterColors.Primary,
        onPrimary = Color(0xFF1A1917),
        background = HotWaterColors.Bg,
        onBackground = HotWaterColors.OnSurface,
        surface = HotWaterColors.Surface,
        onSurface = HotWaterColors.OnSurface,
        surfaceVariant = HotWaterColors.MoreChipBg,
        onSurfaceVariant = HotWaterColors.OnSurfaceVar,
        outlineVariant = HotWaterColors.OutlineVar,
        surfaceTint = HotWaterColors.Surface,
        error = HotWaterColors.Danger
    ) else lightColorScheme(
        primary = HotWaterColors.Primary,
        onPrimary = Color.White,
        background = HotWaterColors.Bg,
        onBackground = HotWaterColors.OnSurface,
        surface = HotWaterColors.Surface,
        onSurface = HotWaterColors.OnSurface,
        surfaceVariant = HotWaterColors.MoreChipBg,
        onSurfaceVariant = HotWaterColors.OnSurfaceVar,
        outlineVariant = HotWaterColors.OutlineVar,
        error = HotWaterColors.Danger
    )
    MaterialTheme(colorScheme = scheme, content = content)
}

@Composable
fun HotWaterToastOverlay(
    message: String?,
    toastId: Long?,
    onDismiss: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(toastId) {
        if (toastId != null) {
            delay(2300)
            onDismiss(toastId)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = 148.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = message != null,
            enter = fadeIn() + scaleIn(initialScale = 0.75f, animationSpec = HotWaterMotion.bouncySpring()) +
                slideInVertically { 24 },
            exit = fadeOut() + scaleOut(targetScale = 0.92f) + slideOutVertically { 12 }
        ) {
            Box(
                modifier = Modifier
                    .shadow(8.dp, RoundedCornerShape(12.dp), ambientColor = HotWaterColors.Dark)
                    .clip(RoundedCornerShape(12.dp))
                    .background(HotWaterColors.Dark)
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    text = message.orEmpty(),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun HotWaterModalOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x6B1A110F))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 26.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(12.dp, RoundedCornerShape(12.dp), ambientColor = HotWaterColors.Dark.copy(alpha = 0.12f))
                    .clip(RoundedCornerShape(12.dp))
                    .background(HotWaterColors.Bg)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content
            )
        }
    }
}
