package com.qiekj.hotwater.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.qiekj.hotwater.data.model.Device
import com.qiekj.hotwater.data.remote.QiekjSigner
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class LocalStore(context: Context) {
    private val appContext = context.applicationContext
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /**
     * 加密存储（主）。密钥来自 Android Keystore，密钥材料不出 TEE。
     *
     * 这里只拿句柄、绝不让它决定登录态：签名变更、Keystore 密钥失效（换机 / 恢复 / 某些
     * _module_ 干扰 keystore2）时，create 或 getString 都可能抛异常。旧实现的
     * `getOrElse { 明文 }` 会把「加密读失败」静默变成「空存储」，导致明明有 token 却判成未登录。
     * 现在改为 [readCredential] 里的「加密优先 + 明文副本兜底」。
     */
    private val securePrefs: SharedPreferences? by lazy {
        runCatching {
            val masterKey = MasterKey.Builder(appContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                appContext,
                "hotwater_secure",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }.getOrNull()
    }

    /**
     * 明文兜底副本，位于应用私有目录（未 root 的设备上其它应用读不到）。
     * 每次写入凭证都同步一份到这里；加密存储读不出时从这里恢复。
     * 复用旧名 "hotwater" 以兼容历史上曾降级写入的 token。
     */
    private val fallbackPrefs: SharedPreferences by lazy {
        appContext.getSharedPreferences("hotwater", Context.MODE_PRIVATE)
    }

    /**
     * 读凭证：两侧都读，取「非空」的那个；读到就补写另一侧保持一致。
     *
     * 为什么不用「加密优先、加密有值就直接返回」：登出时写入的是空串，若加密侧因签名变更
     * 已经打不开（getOrNull 返回 null），只写进了明文副本；此时加密侧可能还残留旧 token，
     * 单看加密侧会把登出误判成仍登录。两侧都读、任一非空即视为有凭证，配合
     * [writeCredential] 的空串双清，登出与登录态才不会互相打架。
     *
     * 两侧都为空/读失败 → 返回空串 = 已登出。
     */
    private fun readCredential(key: String): String {
        val fromSecure = runCatching { securePrefs?.getString(key, null) }.getOrNull()
        val fromFallback = runCatching { fallbackPrefs.getString(key, null) }.getOrNull()
        val value = listOf(fromSecure, fromFallback).firstOrNull { !it.isNullOrEmpty() }.orEmpty()
        // 回填：哪侧缺/不一致就补上，保证下次任一侧都能读到。
        if (value.isNotEmpty()) {
            if (fromSecure != value) runCatching { securePrefs?.edit()?.putString(key, value)?.commit() }
            if (fromFallback != value) runCatching { fallbackPrefs.edit().putString(key, value).commit() }
        }
        return value
    }

    /** 双写凭证（含空串 = 登出，必须两侧都清）。commit 保证登录后进程被回收前已落盘。 */
    private fun writeCredential(key: String, value: String) {
        fallbackPrefs.edit().putString(key, value).commit()
        runCatching { securePrefs?.edit()?.putString(key, value)?.commit() }
    }

    private val devicePrefs: SharedPreferences by lazy {
        appContext.getSharedPreferences("devices_native", Context.MODE_PRIVATE)
    }

    var token: String
        get() = readCredential("token")
        set(value) = writeCredential("token", value)

    var phone: String
        get() = readCredential("phone")
        set(value) = writeCredential("phone", value)

    var apiVersion: String
        get() = readCredential("api_version")
            .ifBlank { QiekjSigner.DEFAULT_VERSION }
        set(value) = writeCredential("api_version", value.trim())

    var themeMode: String
        get() = devicePrefs.getString("theme_mode", "system").orEmpty().ifBlank { "system" }
        set(value) { devicePrefs.edit().putString("theme_mode", value).apply() }

    fun loadDevices(): List<Device> {
        migrateLegacyDevicesOnce()
        val raw = devicePrefs.getString(deviceListKey(), null) ?: return emptyList()
        return runCatching {
            json.decodeFromString<List<Device>>(raw)
        }.getOrDefault(emptyList())
    }

    fun saveDevices(list: List<Device>) {
        migrateLegacyDevicesOnce()
        devicePrefs.edit().putString(deviceListKey(), json.encodeToString(list)).apply()
    }

    fun addDeviceToTop(device: Device): List<Device> {
        val updated = listOf(device) + loadDevices().filterNot { it.goodsId == device.goodsId }
        saveDevices(updated)
        return updated
    }

    fun removeDevice(goodsId: String): List<Device> {
        val updated = loadDevices().filterNot { it.goodsId == goodsId }
        saveDevices(updated)
        return updated
    }

    fun reorderDevices(orderedGoodsIds: List<String>): List<Device> {
        val all = loadDevices()
        val byId = all.associateBy { it.goodsId }
        val picked = orderedGoodsIds.mapNotNull { byId[it] }
        val pickedIds = picked.map { it.goodsId }.toSet()
        val merged = picked + all.filterNot { it.goodsId in pickedIds }
        saveDevices(merged)
        return merged
    }

    /**
     * 每个手机号各自一份设备列表：切换账号只换当前作用域，不会覆盖或丢弃上一个账号的数据。
     */
    private fun accountTag(): String =
        phone.trim().filter { it.isLetterOrDigit() }.ifBlank { "default" }

    private fun deviceListKey(): String = "list_${accountTag()}"

    private fun migrateLegacyDevicesOnce() {
        if (devicePrefs.contains(KEY_DEVICE_MIGRATED)) return
        val tag = accountTag()
        // 未登录时不动老数据，等真正登录后再归属到该手机号
        if (tag == "default") return
        val legacy = devicePrefs.getString("list", null)
        val editor = devicePrefs.edit().putBoolean(KEY_DEVICE_MIGRATED, true)
        if (legacy != null && !devicePrefs.contains(deviceListKey())) {
            editor.putString(deviceListKey(), legacy)
        }
        editor.remove("list").apply()
    }

    private companion object {
        const val KEY_DEVICE_MIGRATED = "device_migrated_v2"
    }
}
