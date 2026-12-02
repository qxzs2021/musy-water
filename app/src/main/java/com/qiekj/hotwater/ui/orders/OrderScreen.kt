package com.qiekj.hotwater.ui.orders

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qiekj.hotwater.ui.OrdersUiState
import com.qiekj.hotwater.ui.components.OrderSkeletonTimeline
import com.qiekj.hotwater.ui.components.PageHeader
import com.qiekj.hotwater.ui.components.RollingMoneyText
import com.qiekj.hotwater.ui.theme.HotWaterColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderScreen(
    ordersState: OrdersUiState,
    onRefreshOrders: () -> Unit,
    onSelectYear: (Int) -> Unit,
    onToggleMonth: (Int) -> Unit,
    onOpenSummary: (Rect?) -> Unit,
    modifier: Modifier = Modifier
) {
    val stats = ordersState.orderStats
    val activeYear = stats.years.firstOrNull { it.year == ordersState.selectedYear } ?: stats.years.firstOrNull()
    var summaryBounds by remember { mutableStateOf<Rect?>(null) }
    val pullToRefreshState = rememberPullToRefreshState()
    val listState = rememberLazyListState()
    var summaryVisible by remember { mutableStateOf(false) }
    var yearStatsVisible by remember { mutableStateOf(false) }
    var listVisible by remember { mutableStateOf(false) }
    var hasShownAnnualStats by remember { mutableStateOf(false) }
    LaunchedEffect(stats.totalCount) {
        if (stats.totalCount > 0 && !hasShownAnnualStats) {
            kotlinx.coroutines.delay(120)
            summaryVisible = true
            kotlinx.coroutines.delay(120)
            yearStatsVisible = true
            kotlinx.coroutines.delay(120)
            listVisible = true
            hasShownAnnualStats = true
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HotWaterColors.Bg)
            .statusBarsPadding()
    ) {
        Box(Modifier.fillMaxWidth().height(48.dp)) {
            PageHeader(title = "订单")
        }

        PullToRefreshBox(
            state = pullToRefreshState,
            isRefreshing = ordersState.ordersRefreshing,
            onRefresh = onRefreshOrders,
            modifier = Modifier.weight(1f),
            indicator = {
                androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator(
                    state = pullToRefreshState,
                    isRefreshing = ordersState.ordersRefreshing,
                    modifier = Modifier.align(Alignment.TopCenter),
                    containerColor = HotWaterColors.Surface,
                    color = HotWaterColors.PrimaryDim
                )
            }
        ) {
            when {
                ordersState.ordersLoading && stats.totalCount == 0 -> {
                    OrderSkeletonTimeline(modifier = Modifier.fillMaxSize())
                }
                stats.totalCount == 0 -> {
                    SleepingDropEmptyState(modifier = Modifier.fillMaxSize())
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 24.dp)
                    ) {
                        item(key = "order_header") {
                            val headerAlpha by androidx.compose.animation.core.animateFloatAsState(
                                targetValue = if (summaryVisible) 1f else 0f,
                                animationSpec = tween(240, easing = FastOutSlowInEasing),
                                label = "ordersSummaryAlpha"
                            )
                            val headerOffset by androidx.compose.animation.core.animateFloatAsState(
                                targetValue = if (summaryVisible) 0f else with(androidx.compose.ui.platform.LocalDensity.current) { 20.dp.toPx() },
                                animationSpec = tween(240, easing = FastOutSlowInEasing),
                                label = "ordersSummaryOffset"
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().graphicsLayer {
                                    alpha = headerAlpha
                                    translationY = headerOffset
                                },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .onGloballyPositioned { coords ->
                                            summaryBounds = coords.boundsInRoot()
                                        }
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = { onOpenSummary(summaryBounds) }
                                        )
                                ) {
                                    RollingMoneyText(
                                        formatted = "%.2f".format(stats.totalAmount),
                                        fontSize = 34.sp,
                                        color = HotWaterColors.OnSurface,
                                        fontWeight = FontWeight.Normal,
                                        fontFamily = FontFamily.Serif,
                                        prefix = "¥",
                                        prefixFontSize = 20.sp,
                                        prefixColor = HotWaterColors.Muted,
                                        playKey = 1
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "全部 · ${stats.totalDays} 天 · ${stats.totalCount} 单",
                                            fontSize = 11.5.sp,
                                            color = HotWaterColors.Muted
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(HotWaterColors.MoreChipBg)
                                                .padding(horizontal = 6.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = "看汇总 ›",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = HotWaterColors.PrimaryDim
                                            )
                                        }
                                    }
                                }

                                YearSnapWheel(
                                    years = stats.years,
                                    selectedYear = activeYear?.year,
                                    onSelectYear = onSelectYear
                                )
                            }
                        }

                        if (activeYear != null) {
                            item(key = "year_subtotal") {
                                val yearAlpha by androidx.compose.animation.core.animateFloatAsState(
                                    targetValue = if (yearStatsVisible) 1f else 0f,
                                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                                    label = "ordersYearAlpha"
                                )
                                val yearOffset by androidx.compose.animation.core.animateFloatAsState(
                                    targetValue = if (yearStatsVisible) 0f else with(androidx.compose.ui.platform.LocalDensity.current) { 20.dp.toPx() },
                                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                                    label = "ordersYearOffset"
                                )
                                Column(modifier = Modifier.graphicsLayer {
                                    alpha = yearAlpha
                                    translationY = yearOffset
                                }) {
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(46.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${activeYear.year} 年",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = HotWaterColors.Primary
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "${activeYear.dayCount} 天 · ${activeYear.totalCount} 单",
                                            fontSize = 11.sp,
                                            color = HotWaterColors.Muted
                                        )
                                        Spacer(Modifier.weight(1f))
                                        Row(
                                            modifier = Modifier.width(104.dp),
                                            horizontalArrangement = Arrangement.End,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "¥${"%.2f".format(activeYear.totalAmount)}",
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = HotWaterColors.Primary,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(HotWaterColors.OutlineVar)
                                    )
                                }
                            }

                            activeYear.months.forEachIndexed { monthIndex, monthGroup ->
                                val monthKey = "month:${monthGroup.year}:${monthGroup.month}"
                                val monthExpanded = monthGroup.month in ordersState.expandedMonths
                                item(key = monthKey, contentType = "month") {
                                    ListEntryFade(visible = listVisible, index = monthIndex) {
                                        MonthGroupSection(
                                            key = monthKey,
                                            month = monthGroup,
                                            expanded = monthExpanded,
                                            index = monthIndex,
                                            onToggle = { onToggleMonth(monthGroup.month) }
                                        )
                                    }
                                }
                                if (monthExpanded) {
                                    monthGroup.days.forEachIndexed { dayIndex, day ->
                                        item(key = "day:${day.dateKey}", contentType = "day") {
                                            ListEntryFade(visible = listVisible, index = monthIndex + dayIndex + 1) {
                                                DayGroupSection(
                                                    key = "day:${day.dateKey}",
                                                    day = day,
                                                    year = monthGroup.year
                                                )
                                            }
                                        }
                                    }
                                }
                                item(key = "month_divider:${monthGroup.year}:${monthGroup.month}", contentType = "divider") {
                                    ListEntryFade(visible = listVisible, index = monthIndex + 1) {
                                        OrderMonthDivider()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
