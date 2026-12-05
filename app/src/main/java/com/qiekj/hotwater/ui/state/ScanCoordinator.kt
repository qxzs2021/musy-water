package com.qiekj.hotwater.ui.state

import com.qiekj.hotwater.data.model.Device
import com.qiekj.hotwater.data.remote.QiekjApi
import com.qiekj.hotwater.domain.QrParser
import com.qiekj.hotwater.ui.ScanLookupState
import com.qiekj.hotwater.ui.ScanUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ScanCoordinator(
    private val scope: CoroutineScope,
    private val api: QiekjApi,
    private val showToast: (String) -> Unit,
    private val onDeviceConfirmed: (Device) -> Unit,
    /** 一键扫码开水：设备查到后自动添加并直接进入接水页，无需再点确认。 */
    private val onDeviceAutoWatered: (Device) -> Unit = {}
) {
    private val _state = MutableStateFlow(ScanUiState())
    val state: StateFlow<ScanUiState> = _state.asStateFlow()

    private var lookupJob: Job? = null
    /** 一次性标志：本次打开扫码是否为「一键扫码开水」模式。 */
    private var autoWaterMode = false

    /** @param autoWater true = 一键扫码开水（查到即添加并开水）；false = 普通扫码添加。 */
    fun open(autoWater: Boolean = false) {
        lookupJob?.cancel()
        autoWaterMode = autoWater
        _state.value = ScanUiState(scanOpen = true)
    }

    fun resetToIdle() {
        lookupJob?.cancel()
        _state.update {
            it.copy(
                scanState = ScanLookupState.IDLE,
                scanMessage = "把机器上的二维码放进取景框",
                pendingScanDevice = null
            )
        }
    }

    fun close() {
        lookupJob?.cancel()
        _state.value = ScanUiState(scanOpen = false)
    }

    fun lookupFromQr(raw: String) {
        if (_state.value.scanState == ScanLookupState.SEARCHING) return
        _state.update {
            it.copy(
                scanState = ScanLookupState.SEARCHING,
                scanMessage = "扫到了，正在查这台机器…"
            )
        }
        lookupInternal(raw, fromManual = false)
    }

    fun lookupByManualNo(no: String) {
        val clean = no.trim()
        if (clean.length < 6) {
            showToast("设备码至少需要 6 位")
            return
        }
        lookupJob?.cancel()
        lookupJob = scope.launch {
            val candidates = QrParser.extractCandidates(clean).ifEmpty {
                if (clean.matches(Regex("^[0-9]{6,32}$"))) listOf(clean) else emptyList()
            }
            if (candidates.isEmpty()) {
                showToast("设备码格式不正确，请核对后重试")
                return@launch
            }
            for (candidate in candidates) {
                val scanned = api.scanDevice(candidate) ?: continue
                val detail = api.fillDeviceDetail(scanned)
                if (detail.goodsId.isBlank()) continue
                if (detail.skuId.isBlank()) {
                    showToast("这台设备未开通饮水规格")
                    return@launch
                }
                val sync = api.waterSync(detail.skuId)
                val device = if (sync != null) detail.copy(workStatus = sync.workStatus) else detail
                onDeviceConfirmed(device)
                showToast("已添加 · ${device.name.ifBlank { "饮水机" }}")
                return@launch
            }
            showToast("设备码无效或设备不存在，请检查后重试")
        }
    }

    fun confirmAdd() {
        val dev = _state.value.pendingScanDevice ?: return
        close()
        onDeviceConfirmed(dev)
        showToast("已添加 · ${dev.name.ifBlank { "饮水机" }}")
    }

    fun cancel() {
        lookupJob?.cancel()
    }

    private fun lookupInternal(raw: String, fromManual: Boolean) {
        lookupJob?.cancel()
        lookupJob = scope.launch {
            val cands = QrParser.extractCandidates(raw)
            if (cands.isEmpty()) {
                handleFailure("看不出这是哪台机器", fromManual)
                return@launch
            }

            var errMsg = "查不到这台机器"
            for (c in cands) {
                val scanned = api.scanDevice(c) ?: continue
                val detailed = api.fillDeviceDetail(scanned)
                if (detailed.goodsId.isBlank()) continue
                if (detailed.skuId.isBlank()) {
                    errMsg = "这台机器没开热水规格"
                    continue
                }
                val sync = api.waterSync(detailed.skuId)
                val ready = if (sync != null) detailed.copy(workStatus = sync.workStatus) else detailed
                if (!_state.value.scanOpen) return@launch
                // 一键扫码开水：跳过确认页，自动添加并直接进入接水页。
                if (autoWaterMode) {
                    autoWaterMode = false
                    close()
                    onDeviceConfirmed(ready)
                    showToast("已添加 · ${ready.name.ifBlank { "饮水机" }}")
                    onDeviceAutoWatered(ready)
                    return@launch
                }
                _state.update {
                    it.copy(
                        scanState = ScanLookupState.FOUND,
                        scanMessage = if (fromManual) "查到了这台机器" else "扫到了这台机器",
                        pendingScanDevice = ready
                    )
                }
                return@launch
            }
            handleFailure(errMsg, fromManual)
        }
    }

    private fun handleFailure(msg: String, fromManual: Boolean) {
        if (!_state.value.scanOpen) return
        if (fromManual) {
            showToast(msg)
            resetToIdle()
        } else {
            _state.update {
                it.copy(
                    scanState = ScanLookupState.ERROR,
                    scanMessage = "$msg —— 3 秒后重试"
                )
            }
            lookupJob = scope.launch {
                delay(3000)
                if (_state.value.scanOpen && _state.value.scanState == ScanLookupState.ERROR) {
                    resetToIdle()
                }
            }
        }
    }
}
