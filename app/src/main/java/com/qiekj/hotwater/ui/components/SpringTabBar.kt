package com.qiekj.hotwater.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Devices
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
import com.qiekj.hotwater.ui.MainTab
import com.qiekj.hotwater.ui.theme.HotWaterColors

@Composable
fun SpringTabBar(
    selectedTab: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectionProgress by animateFloatAsState(
        targetValue = if (selectedTab == MainTab.DEVICES) 0f else 1f,
        animationSpec = tween(durationMillis = 180),
        label = "tabSelection"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(HotWaterColors.Bg)
            .navigationBarsPadding()
            .padding(horizontal = 18.dp)
            .height(44.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompactTabItem(MainTab.DEVICES, selectedTab, Icons.Rounded.Devices, "设备", onSelect, Modifier.weight(1f))
        CompactTabItem(MainTab.ORDERS, selectedTab, Icons.AutoMirrored.Rounded.ReceiptLong, "订单", onSelect, Modifier.weight(1f))
    }
}

@Composable
private fun CompactTabItem(
    tab: MainTab,
    selectedTab: MainTab,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val selected = selectedTab == tab
    val scale by animateFloatAsState(if (selected) 1.04f else 1f, tween(160), label = "${label}Scale")
    Column(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(tab) }
            .padding(vertical = 1.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 54.dp, height = 24.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(if (selected) HotWaterColors.PillTint else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) HotWaterColors.PrimaryDim else HotWaterColors.Muted,
                modifier = Modifier.size(19.dp).graphicsLayer { scaleX = scale; scaleY = scale }
            )
        }
        Text(
            text = label,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) HotWaterColors.PrimaryDim else HotWaterColors.Muted
        )
    }
}
