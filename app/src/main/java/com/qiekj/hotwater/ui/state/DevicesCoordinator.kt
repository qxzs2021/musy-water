package com.qiekj.hotwater.ui.state

import com.qiekj.hotwater.data.local.LocalStore
import com.qiekj.hotwater.data.model.Device
import com.qiekj.hotwater.data.remote.QiekjApi
import com.qiekj.hotwater.ui.DevicesUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DevicesCoordinator(
    private val scope: CoroutineScope,
    private val localStore: LocalStore,
    private val api: QiekjApi,
    private val showToast: (String) -> Unit,
    initialDevices: List<Device>,
    initialLoaded: Boolean
) {
    private val _state = MutableStateFlow(
        DevicesUiState(
            devices = initialDevices,
            devicesLoaded = initialLoaded
        )
    )
    val state: StateFlow<DevicesUiState> = _state.asStateFlow()

    private var refreshJob: Job? = null
    private var refreshGeneration: Long = 0
    private var refreshPending = false
    private var pendingUserInitiated = false

    fun refresh(userInitiated: Boolean = false, silent: Boolean = false) {
        if (refreshJob?.isActive == true) {
            refreshPending = true
            pendingUserInitiated = pendingUserInitiated || userInitiated
            if (userInitiated) _state.update { it.copy(devicesRefreshing = true) }
            return
        }
        val generation = ++refreshGeneration
        _state.update { it.copy(devicesRefreshing = userInitiated) }
        val job = scope.launch {
            try {
                val local = localStore.loadDevices()
                if (generation != refreshGeneration) return@launch
                val currentById = _state.value.devices.associateBy { it.goodsId }
                val displayLocal = local.map { stored ->
                    val current = currentById[stored.goodsId]
                    if (current != null && current.workStatus in 1..3 && stored.workStatus !in 1..3) {
                        stored.copy(workStatus = current.workStatus)
                    } else stored
                }
                _state.update { it.copy(devices = displayLocal, devicesLoaded = true) }
                if (local.isEmpty()) return@launch

                val updated = coroutineScope {
                    local.map { dev ->
                        async {
                            val detailed = api.fillDeviceDetail(dev)
                            val sync = api.waterSync(detailed.skuId)
                            if (sync != null) {
                                detailed.copy(workStatus = sync.workStatus)
                            } else detailed
                        }
                    }.awaitAll()
                }
                if (generation == refreshGeneration) {
                    val refreshedById = updated.associateBy { device -> device.goodsId }
                    val merged = _state.value.devices.map { current ->
                        val refreshed = refreshedById[current.goodsId] ?: return@map current
                        refreshed.copy(
                            workStatus = refreshed.workStatus.takeIf { status -> status in 1..3 } ?: current.workStatus,
                            deviceErrorCode = refreshed.deviceErrorCode.ifBlank { current.deviceErrorCode },
                            deviceErrorMessage = refreshed.deviceErrorMessage.ifBlank { current.deviceErrorMessage },
                            remainTime = refreshed.remainTime ?: current.remainTime
                        )
                    }
                    localStore.saveDevices(merged)
                    _state.update { it.copy(devices = merged, devicesLoaded = true) }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (!silent) showToast("设备刷新失败：${error.message ?: "请稍后重试"}")
            } finally {
                if (generation == refreshGeneration) {
                    _state.update { it.copy(devicesRefreshing = false) }
                    refreshJob = null
                    if (refreshPending) {
                        val nextUserInitiated = pendingUserInitiated
                        refreshPending = false
                        pendingUserInitiated = false
                        refresh(userInitiated = nextUserInitiated, silent = true)
                    }
                }
            }
        }
        refreshJob = job
    }

    fun importDevices(imported: List<Device>) {
        if (imported.isEmpty()) return
        val merged = (imported + localStore.loadDevices()).distinctBy { it.goodsId }
        localStore.saveDevices(merged)
        _state.update { it.copy(devices = merged, devicesLoaded = true) }
        showToast("已导入 ${imported.size} 台设备，正在同步状态")
        refresh(userInitiated = false)
    }

    fun addDeviceToTop(device: Device) {
        val saved = localStore.addDeviceToTop(device)
        _state.update { it.copy(devices = saved, devicesLoaded = true) }
        refresh(userInitiated = false)
    }

    fun reorder(fromIndex: Int, toIndex: Int) {
        val list = _state.value.devices.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)
        _state.update { it.copy(devices = list) }
        localStore.reorderDevices(list.map { it.goodsId })
    }

    fun persistRemove(goodsId: String) {
        localStore.removeDevice(goodsId)
    }

    fun finalizeRemove(goodsId: String) {
        _state.update { st -> st.copy(devices = st.devices.filterNot { it.goodsId == goodsId }) }
        localStore.removeDevice(goodsId)
    }

    fun updateWorkStatus(goodsId: String, workStatus: Int) {
        _state.update { st ->
            st.copy(
                devices = st.devices.map { dev ->
                    if (dev.goodsId == goodsId && workStatus in 1..3) dev.copy(workStatus = workStatus) else dev
                }
            )
        }
    }

    /** 切换账号后用新账号自己的本地设备列表重建内存状态，旧账号列表不会被覆盖。 */
    fun reloadForAccount() {
        cancel()
        val local = localStore.loadDevices()
        _state.value = DevicesUiState(devices = local, devicesLoaded = true)
    }

    fun reset() {
        cancel()
        _state.value = DevicesUiState()
    }

    fun cancel() {
        refreshGeneration++
        refreshJob?.cancel()
        _state.update { it.copy(devicesRefreshing = false) }
    }
}
