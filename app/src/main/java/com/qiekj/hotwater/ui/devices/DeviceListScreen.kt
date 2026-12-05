package com.qiekj.hotwater.ui.devices

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.ModeNight
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qiekj.hotwater.data.model.Device
import com.qiekj.hotwater.ui.DevicesUiState
import com.qiekj.hotwater.ui.components.MorphButtonState
import com.qiekj.hotwater.ui.components.MorphingActionButton
import com.qiekj.hotwater.ui.components.PageHeader
import com.qiekj.hotwater.ui.theme.HotWaterColors
import com.qiekj.hotwater.ui.theme.HotWaterModalOverlay
import com.qiekj.hotwater.ui.theme.HotWaterMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import android.net.Uri
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceListScreen(
    devicesState: DevicesUiState,
    isVisible: Boolean,
    loggedInPhone: String,
    themeMode: String,
    onThemeModeSelected: (String) -> Unit,
    onLogout: () -> Unit,
    onRefreshDevices: (silent: Boolean) -> Unit,
    onImportDevices: (List<Device>) -> Unit,
    onManualAdd: (String) -> Unit,
    onOpenScan: (Rect?) -> Unit,
    /** 一键扫码开水：固定卡片入口，扫码查到即自动添加并进入接水页。 */
    onQuickScanWater: (Rect?) -> Unit,
    onOpenWater: (Device, Rect?) -> Unit,
    onReorder: (Int, Int) -> Unit,
    onPersistRemoveDevice: (String) -> Unit,
    onFinalizeRemoveDevice: (String) -> Unit,
    onBuzz: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    var showAddMenu by remember { mutableStateOf(false) }
    var showAccountMenu by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }
    var manualDeviceCode by remember { mutableStateOf("") }
    var swipedGoodsId by remember { mutableStateOf<String?>(null) }
    var pendingDeleteDevice by remember { mutableStateOf<Device?>(null) }
    var crushingGoodsIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var collapsedGoodsIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val pullToRefreshState = rememberPullToRefreshState()
    var draggingIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var scanBtnBounds by remember { mutableStateOf<Rect?>(null) }
    val latestDeviceCount by rememberUpdatedState(devicesState.devices.size)
    val deviceJson = remember { Json { ignoreUnknownKeys = true; encodeDefaults = true } }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("文件无法读取")
            }.onSuccess { raw ->
                runCatching { deviceJson.decodeFromString<List<Device>>(raw) }
                    .onSuccess { list ->
                        val valid = list.filter { it.goodsId.isNotBlank() }.distinctBy { it.goodsId }.take(500)
                        if (valid.isEmpty()) Toast.makeText(context, "文件里没有有效设备", Toast.LENGTH_SHORT).show()
                        else onImportDevices(valid)
                    }
                    .onFailure { Toast.makeText(context, "设备文件格式不正确", Toast.LENGTH_SHORT).show() }
            }.onFailure { Toast.makeText(context, "文件读取失败", Toast.LENGTH_SHORT).show() }
        }
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                it.write(deviceJson.encodeToString(devicesState.devices))
            } ?: error("文件无法写入")
        }.onSuccess {
            Toast.makeText(context, "已导出 ${devicesState.devices.size} 台设备", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "导出失败", Toast.LENGTH_SHORT).show()
        }
    }

    val refreshDevices by rememberUpdatedState(onRefreshDevices)
    LaunchedEffect(isVisible) {
        while (true) {
            delay(10_000L)
            if (isVisible && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                refreshDevices(true)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(HotWaterColors.Bg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = swipedGoodsId != null
            ) {
                swipedGoodsId = null
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            PageHeader(title = "设备") {
                Box {
                    HeaderIconButton(
                        icon = when (themeMode) {
                            "light" -> Icons.Rounded.LightMode
                            "dark" -> Icons.Rounded.ModeNight
                            else -> Icons.Rounded.Brightness6
                        },
                        description = "主题模式：${themeModeLabel(themeMode)}，点击切换",
                        tint = HotWaterColors.Primary,
                        onClick = {
                            val nextMode = when (themeMode) {
                                "system" -> "light"
                                "light" -> "dark"
                                else -> "system"
                            }
                            onThemeModeSelected(nextMode)
                        }
                    )
                }
                Box {
                    HeaderIconButton(
                        icon = Icons.Rounded.Person,
                        description = "账号",
                        tint = HotWaterColors.Primary,
                        iconSize = 26.dp,
                        onClick = { showAccountMenu = true }
                    )
                    DropdownMenu(
                        expanded = showAccountMenu,
                        onDismissRequest = { showAccountMenu = false },
                        containerColor = HotWaterColors.Surface,
                        tonalElevation = 0.dp,
                        shadowElevation = 8.dp
                    ) {
                        DropdownMenuItem(
                            text = { Text(loggedInPhone.ifBlank { "未登录" }, color = HotWaterColors.Muted) },
                            onClick = {},
                            enabled = false
                        )
                        DropdownMenuItem(
                            text = { Text("退出登录", color = HotWaterColors.OnSurface) },
                            onClick = { showAccountMenu = false; onLogout() }
                        )
                    }
                }
                Box(
                    modifier = Modifier.size(36.dp).onGloballyPositioned { scanBtnBounds = it.boundsInRoot() }
                ) {
                    HeaderIconButton(
                        icon = Icons.Rounded.Add,
                        description = "添加设备",
                        tint = HotWaterColors.Primary,
                        iconSize = 26.dp,
                        onClick = { swipedGoodsId = null; showAddMenu = true }
                    )
                    DropdownMenu(
                        expanded = showAddMenu,
                        onDismissRequest = { showAddMenu = false },
                        containerColor = HotWaterColors.Surface,
                        tonalElevation = 0.dp,
                        shadowElevation = 8.dp
                    ) {
                        DropdownMenuItem(text = { Text("扫码添加设备", color = HotWaterColors.OnSurface) }, onClick = { showAddMenu = false; onOpenScan(scanBtnBounds) })
                        DropdownMenuItem(text = { Text("输入设备码添加设备", color = HotWaterColors.OnSurface) }, onClick = { showAddMenu = false; showManualDialog = true })
                        DropdownMenuItem(text = { Text("文件导入添加设备", color = HotWaterColors.OnSurface) }, onClick = { showAddMenu = false; importLauncher.launch(arrayOf("application/json", "text/*")) })
                        DropdownMenuItem(
                            text = { Text("导出已添加设备", color = if (devicesState.devices.isNotEmpty()) HotWaterColors.OnSurface else HotWaterColors.Muted) },
                            enabled = devicesState.devices.isNotEmpty(),
                            onClick = { showAddMenu = false; exportLauncher.launch("接水设备列表.json") }
                        )
                    }
                }
            }

            PullToRefreshBox(
                state = pullToRefreshState,
                isRefreshing = devicesState.devicesRefreshing,
                onRefresh = { onRefreshDevices(false) },
                modifier = Modifier.weight(1f),
                indicator = {
                    androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator(
                        state = pullToRefreshState,
                        isRefreshing = devicesState.devicesRefreshing,
                        modifier = Modifier.align(Alignment.TopCenter),
                        containerColor = HotWaterColors.Surface,
                        color = HotWaterColors.PrimaryDim
                    )
                }
            ) {
                val density = LocalDensity.current
                val itemHeightPx = with(density) { 80.dp.toPx() }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 固定置顶：一键扫码开水，扫码查到即自动添加并进入接水页。
                    item(key = "quick_scan_water") {
                        QuickScanWaterCard(
                            onClick = { bounds -> onQuickScanWater(bounds) }
                        )
                    }

                    if (devicesState.devices.isEmpty()) {
                        item(key = "empty_devices") { EmptyDevicesCard(onScan = { onOpenScan(null) }) }
                    } else {
                        itemsIndexed(
                            items = devicesState.devices,
                            key = { _, d -> d.goodsId }
                        ) { index, device ->
                            val isDragging = draggingIndex == index
                            val isCrushing = device.goodsId in crushingGoodsIds
                            val isCollapsed = device.goodsId in collapsedGoodsIds

                            val shiftTarget = if (draggingIndex >= 0 && !isDragging) {
                                val shiftCount = (dragOffsetY / itemHeightPx).roundToInt()
                                    .coerceIn(-draggingIndex, devicesState.devices.lastIndex - draggingIndex)
                                when {
                                    shiftCount > 0 && index in (draggingIndex + 1)..(draggingIndex + shiftCount) -> -itemHeightPx
                                    shiftCount < 0 && index in (draggingIndex + shiftCount)..<draggingIndex -> itemHeightPx
                                    else -> 0f
                                }
                            } else 0f
                            val animatedShift by animateFloatAsState(
                                targetValue = shiftTarget,
                                animationSpec = HotWaterMotion.crispSpring(),
                                label = "dragShift_${device.goodsId}"
                            )

                            val rowHeight by animateDpAsState(
                                targetValue = if (isCollapsed) 0.dp else 70.dp,
                                animationSpec = tween(260, easing = HotWaterMotion.SwipeEasing),
                                label = "rowCollapse_${device.goodsId}"
                            )

                            DeviceCardItem(
                                device = device,
                                index = index,
                                rowHeight = rowHeight,
                                isSwipedOpen = swipedGoodsId == device.goodsId,
                                isDragging = isDragging,
                                isCrushing = isCrushing,
                                dragY = if (isDragging) dragOffsetY else animatedShift,
                                onSwipeStateChange = { open ->
                                    swipedGoodsId = if (open) device.goodsId else if (swipedGoodsId == device.goodsId) null else swipedGoodsId
                                },
                                onClick = { bounds ->
                                    if (swipedGoodsId != null) {
                                        swipedGoodsId = null
                                    } else {
                                        onOpenWater(device, bounds)
                                    }
                                },
                                onRequestDelete = {
                                    pendingDeleteDevice = device
                                },
                                onCrushFinished = {
                                    crushingGoodsIds = crushingGoodsIds - device.goodsId
                                    collapsedGoodsIds = collapsedGoodsIds - device.goodsId
                                    onFinalizeRemoveDevice(device.goodsId)
                                },
                                onDragStart = { currentIdx ->
                                    swipedGoodsId = null
                                    onBuzz(22, 120)
                                    draggingIndex = currentIdx
                                    dragOffsetY = 0f
                                },
                                onDragDelta = { dy ->
                                    dragOffsetY += dy
                                },
                                onDragEnd = {
                                    val from = draggingIndex
                                    val count = latestDeviceCount
                                    if (from >= 0 && count > 0) {
                                        val delta = (dragOffsetY / itemHeightPx).roundToInt()
                                        val to = (from + delta).coerceIn(0, count - 1)
                                        draggingIndex = -1
                                        dragOffsetY = 0f
                                        if (to != from) onReorder(from, to)
                                    } else {
                                        draggingIndex = -1
                                        dragOffsetY = 0f
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        HotWaterModalOverlay(
            visible = showManualDialog,
            onDismiss = { showManualDialog = false }
        ) {
            Text("输入设备码", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = HotWaterColors.OnSurface)
            Text("填写机器二维码中的设备编号", fontSize = 12.sp, color = HotWaterColors.OnSurfaceVar)
            androidx.compose.foundation.text.BasicTextField(
                value = manualDeviceCode,
                onValueChange = { manualDeviceCode = it.trim() },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().background(HotWaterColors.Surface, RoundedCornerShape(8.dp)).padding(14.dp)
            )
            MorphingActionButton(
                text = "查找设备",
                state = MorphButtonState.IDLE,
                onClick = {
                    val code = manualDeviceCode.trim()
                    if (code.length < 6) Toast.makeText(context, "设备码长度不正确", Toast.LENGTH_SHORT).show()
                    else { showManualDialog = false; onManualAdd(code) }
                }
            )
        }

        HotWaterModalOverlay(
            visible = pendingDeleteDevice != null,
            onDismiss = { pendingDeleteDevice = null }
        ) {
            val target = pendingDeleteDevice
            Text(
                text = "删掉这台设备？",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = HotWaterColors.OnSurface
            )
            Text(
                text = target?.name?.ifBlank { "这台设备" } ?: "这台设备",
                fontSize = 12.5.sp,
                color = HotWaterColors.Muted
            )
            Spacer(Modifier.height(4.dp))
            MorphingActionButton(
                text = "删掉它",
                state = MorphButtonState.IDLE,
                containerColor = HotWaterColors.Danger,
                onClick = {
                    val dev = target ?: return@MorphingActionButton
                    pendingDeleteDevice = null
                    swipedGoodsId = null
                    onBuzz(26, 150)
                    onPersistRemoveDevice(dev.goodsId)
                    crushingGoodsIds = crushingGoodsIds + dev.goodsId
                    scope.launch {
                        delay(260)
                        collapsedGoodsIds = collapsedGoodsIds + dev.goodsId
                    }
                }
            )
            MorphingActionButton(
                text = "算了",
                state = MorphButtonState.IDLE,
                containerColor = HotWaterColors.Dark,
                onClick = { pendingDeleteDevice = null }
            )
        }
    }
}

private fun themeModeLabel(mode: String): String = when (mode) {
    "light" -> "亮色"
    "dark" -> "暗色"
    else -> "跟随系统"
}

@Composable
private fun HeaderIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tint: Color,
    iconSize: androidx.compose.ui.unit.Dp = 22.dp,
    container: Color = Color.Transparent,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.size(28.dp).clip(CircleShape).background(container),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(iconSize))
        }
    }
}

@Composable
private fun QuickScanWaterCard(onClick: (Rect) -> Unit) {
    var bounds by remember { mutableStateOf<Rect?>(null) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(HotWaterColors.Surface)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick(bounds ?: Rect.Zero) }
            .onGloballyPositioned { bounds = it.boundsInRoot() }
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(HotWaterColors.PillTint),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.QrCodeScanner,
                contentDescription = "一键扫码开水",
                tint = HotWaterColors.Primary,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "一键扫码开水",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = HotWaterColors.OnSurface
            )
            Text(
                text = "扫码后自动添加设备并开始接水",
                fontSize = 12.sp,
                color = HotWaterColors.Muted
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = HotWaterColors.Hint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun EmptyDevicesCard(onScan: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(HotWaterColors.Surface)
            .padding(horizontal = 20.dp, vertical = 38.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(modifier = Modifier.size(width = 34.dp, height = 45.dp)) {
            val sx = size.width / 76f
            val sy = size.height / 100f
            val p = Path().apply {
                moveTo(38f * sx, 6f * sy)
                cubicTo(46f * sx, 32f * sy, 68f * sx, 44f * sy, 68f * sx, 62f * sy)
                cubicTo(68f * sx, 82f * sy, 54f * sx, 94f * sy, 38f * sx, 94f * sy)
                cubicTo(22f * sx, 94f * sy, 8f * sx, 82f * sy, 8f * sx, 62f * sy)
                cubicTo(8f * sx, 44f * sy, 30f * sx, 32f * sy, 38f * sx, 6f * sy)
                close()
            }
            drawPath(p, Color(0xFFEADCD8))
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = "还没有设备",
            fontSize = 13.sp,
            color = HotWaterColors.Muted
        )
        Spacer(Modifier.height(16.dp))
        MorphingActionButton(
            text = "扫一扫",
            state = MorphButtonState.IDLE,
            onClick = onScan,
            modifier = Modifier.width(156.dp),
            height = 46.dp
        )
    }
}
