package com.qiekj.hotwater.ui.orders

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qiekj.hotwater.data.model.OrderItem
import com.qiekj.hotwater.domain.DayOrderGroup
import com.qiekj.hotwater.domain.MonthOrderGroup
import com.qiekj.hotwater.ui.theme.HotWaterColors
import androidx.compose.ui.platform.LocalDensity

/** 列表项随整体可见状态一起滑入（从上到下的入场节奏）。 */
@Composable
internal fun ListEntryFade(
    visible: Boolean,
    index: Int,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(240, easing = FastOutSlowInEasing),
        label = "listEntryAlpha_$index"
    )
    val offsetY by animateFloatAsState(
        targetValue = if (visible) 0f else with(density) { 20.dp.toPx() },
        animationSpec = tween(240, easing = FastOutSlowInEasing),
        label = "listEntryOffset_$index"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                this.alpha = alpha
                translationY = offsetY
            }
    ) {
        content()
    }
}

/** 当天日期标题与订单直接完整展示，不再逐订单展开。 */
@Composable
internal fun DayGroupSection(
    key: String,
    day: DayOrderGroup,
    year: Int
) {
    Column {
        OrderDayHeading(day)
        day.items.forEachIndexed { i, order ->
            OrderCard(
                item = order,
                isFirst = i == 0,
                isLast = i == day.items.lastIndex
            )
        }
    }
}

/** 月份标题直接静态显示，展开/折叠交互保留，不加入场动画。 */
@Composable
internal fun MonthGroupSection(
    key: String,
    month: MonthOrderGroup,
    expanded: Boolean,
    index: Int,
    onToggle: () -> Unit
) {
    MonthAccordionHeader(
        group = month,
        expanded = expanded,
        onToggle = onToggle
    )
}

@Composable
internal fun MonthAccordionHeader(
    group: MonthOrderGroup,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val arrowRot by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "monthArrow_${group.year}_${group.month}"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (expanded) HotWaterColors.MoreChipBg else Color.Transparent)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onToggle
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${group.month} 月", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = HotWaterColors.OnSurface)
                Text("${group.days.size} 天 · ${group.totalCount} 单", fontSize = 10.5.sp, color = HotWaterColors.Muted)
            }
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "¥${"%.2f".format(group.totalAmount)}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = HotWaterColors.PrimaryDim,
                    maxLines = 1,
                    softWrap = false
                )
                Text("月支出", fontSize = 9.5.sp, color = HotWaterColors.Muted)
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = HotWaterColors.Muted,
                modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = arrowRot }
            )
        }
    }
}

@Composable
internal fun OrderMonthDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(HotWaterColors.OutlineVar.copy(alpha = 0.72f)))
}

@Composable
internal fun OrderDayHeading(day: DayOrderGroup) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(HotWaterColors.Primary))
        Spacer(Modifier.width(8.dp))
        Text(day.dateLabel, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = HotWaterColors.OnSurfaceVar)
        Spacer(Modifier.weight(1f))
        Text("当日 ¥${"%.2f".format(day.totalAmount)}", fontSize = 10.5.sp, fontWeight = FontWeight.Medium, color = HotWaterColors.Muted)
    }
}

@Composable
internal fun OrderCard(item: OrderItem, isFirst: Boolean, isLast: Boolean) {
    val cardShape = RoundedCornerShape(
        topStart = if (isFirst) 8.dp else 0.dp,
        topEnd = if (isFirst) 8.dp else 0.dp,
        bottomStart = if (isLast) 8.dp else 0.dp,
        bottomEnd = if (isLast) 8.dp else 0.dp
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 34.dp)
            .clip(cardShape)
            .background(HotWaterColors.Surface)
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.machineName, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = HotWaterColors.OnSurface)
                Text(item.timeLabel, fontSize = 10.sp, color = HotWaterColors.Muted)
            }
            Text("¥${"%.2f".format(item.payPrice)}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = HotWaterColors.OnSurface)
        }
        if (!isLast) {
            Box(Modifier.fillMaxWidth().height(1.dp).padding(horizontal = 12.dp).background(HotWaterColors.DividerSoft))
        }
    }
}
