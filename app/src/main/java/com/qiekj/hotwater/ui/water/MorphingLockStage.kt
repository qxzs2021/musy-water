package com.qiekj.hotwater.ui.water

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.qiekj.hotwater.ui.WaterPhase
import com.qiekj.hotwater.ui.theme.HotWaterColors
import kotlinx.coroutines.isActive

/** 接水状态主视觉：锁与状态环，不使用水滴、表情或水花图形。 */
@Composable
fun MorphingLockStage(
    phase: WaterPhase,
    modifier: Modifier = Modifier
) {
    val isLocked = phase == WaterPhase.LOCKED || phase == WaterPhase.ENDING
    val isWaking = phase == WaterPhase.WAKING
    val opened by animateFloatAsState(
        targetValue = if (isLocked || isWaking) 0f else 1f,
        animationSpec = tween(520, easing = EaseInOutSine),
        label = "lockOpen"
    )
    val transition = rememberInfiniteTransition(label = "statusRing")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(if (isWaking) 1600 else 9000)),
        label = "statusRingRotation"
    )
    val accent = if (isWaking || opened > 0.5f) HotWaterColors.Primary else HotWaterColors.LockIdle

    Box(modifier = modifier.size(260.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(260.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val ringRadius = 98.dp.toPx()
            drawCircle(
                color = HotWaterColors.Primary.copy(alpha = 0.055f),
                radius = 116.dp.toPx(),
                center = c
            )
            drawCircle(
                color = HotWaterColors.OutlineVar.copy(alpha = 0.72f),
                radius = ringRadius,
                center = c,
                style = Stroke(width = 1.5.dp.toPx())
            )
            val orbitAngle = Math.toRadians((rotation - 90f).toDouble())
            drawCircle(
                color = accent,
                radius = 5.dp.toPx(),
                center = Offset(
                    c.x + ringRadius * kotlin.math.cos(orbitAngle).toFloat(),
                    c.y + ringRadius * kotlin.math.sin(orbitAngle).toFloat()
                )
            )

            val bodyW = 76.dp.toPx()
            val bodyH = 62.dp.toPx()
            val bodyTop = c.y - 6.dp.toPx()
            val bodyLeft = c.x - bodyW / 2f
            val radius = 12.dp.toPx()

            // Shackle remains a recognizable lock in every phase; it swings open on unlock.
            val shackleWidth = 50.dp.toPx()
            val shackleHeight = 48.dp.toPx()
            val shackleTop = bodyTop - 39.dp.toPx() - opened * 15.dp.toPx()
            val shackleLeft = c.x - shackleWidth / 2f + opened * 22.dp.toPx()
            val shacklePath = androidx.compose.ui.graphics.Path().apply {
                moveTo(shackleLeft, bodyTop + 9.dp.toPx())
                lineTo(shackleLeft, shackleTop + shackleHeight * 0.52f)
                cubicTo(
                    shackleLeft, shackleTop - 4.dp.toPx(),
                    shackleLeft + shackleWidth, shackleTop - 4.dp.toPx(),
                    shackleLeft + shackleWidth, shackleTop + shackleHeight * 0.52f
                )
                lineTo(shackleLeft + shackleWidth, bodyTop + 9.dp.toPx())
            }
            drawPath(
                path = shacklePath,
                color = accent,
                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
            )
            drawRoundRect(
                color = accent,
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius)
            )

            // Keyhole: a simple white pin and short stem, with no face-like details.
            drawCircle(Color.White.copy(alpha = 0.96f), radius = 5.dp.toPx(), center = Offset(c.x, bodyTop + 24.dp.toPx()))
            drawLine(
                color = Color.White.copy(alpha = 0.96f),
                start = Offset(c.x, bodyTop + 28.dp.toPx()),
                end = Offset(c.x, bodyTop + 39.dp.toPx()),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}
