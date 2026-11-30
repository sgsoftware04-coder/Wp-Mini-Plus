package com.wa.beastclient.domain.notifications

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.provider.Settings
import com.wa.beastclient.core.service.WpNotificationListenerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

enum class SmartNotificationCategory(val storageKey: String, val label: String) {
    DM("dm", "Bireysel Sohbet"),
    GROUP("group", "Grup Sohbeti"),
    CALL("call", "Aramalar"),
    STATUS_UPDATE("status", "Durum / Güncelleme"),
    SYSTEM("system", "Sistem & Senkronizasyon"),
    LISTENER_CAPTURE("listener", "Bildirim Dinleyici");

    companion object {
        fun fromKey(raw: String?): SmartNotificationCategory =
            entries.firstOrNull { it.storageKey.equals(raw, ignoreCase = true) } ?: DM
    }
}

data class SmartNotificationConfig(
    val smartFilteringEnabled: Boolean = true,
    val dmAlertsEnabled: Boolean = true,
    val groupAlertsEnabled: Boolean = true,
    val callAlertsEnabled: Boolean = true,
    val statusAlertsEnabled: Boolean = true,
    val systemAlertsEnabled: Boolean = true,
    val groupDigestEnabled: Boolean = false,
    val muteWhileInChat: Boolean = true,
    val listenerCaptureEnabled: Boolean = false,
    val listenerConsentAccepted: Boolean = false
)

data class SmartNotificationRecord(
    val id: String = UUID.randomUUID().toString(),
    val category: SmartNotificationCategory,
    val sender: String,
    val preview: String,
    val chatJid: String = "",
    val sourcePackage: String = "com.wupp.app",
    val timestampMs: Long = System.currentTimeMillis(),
    val isUnread: Boolean = true
)

/**
 * Smart Notifications engine for Wp Mini Plus:
 * - Category-level filtering & digest controls
 * - Local persisted notification history (`wupp_notif_history.json`)
 * - Opt-in Android NotificationListenerService integration with explicit user consent
 */
object SmartNotificationManager {
    private const val PREFS_NAME = "wupp_smart_notifications"
    private const val HISTORY_FILE = "wupp_notif_history.json"
    private const val MAX_HISTORY = 250

    private const val KEY_SMART_FILTERING = "smart_filtering_enabled"
    private const val KEY_DM_ALERTS = "dm_alerts_enabled"
    private const val KEY_GROUP_ALERTS = "group_alerts_enabled"
    private const val KEY_CALL_ALERTS = "call_alerts_enabled"
    private const val KEY_STATUS_ALERTS = "status_alerts_enabled"
    private const val KEY_SYSTEM_ALERTS = "system_alerts_enabled"
    private const val KEY_GROUP_DIGEST = "group_digest_enabled"
    private const val KEY_MUTE_IN_CHAT = "mute_while_in_chat"
    private const val KEY_LISTENER_CAPTURE = "listener_capture_enabled"
    private const val KEY_LISTENER_CONSENT = "listener_consent_accepted"

    private val lock = Any()
    private var prefs: SharedPreferences? = null
    private var appContextRef: Context? = null

    private val _config = MutableStateFlow(SmartNotificationConfig())
    val config: StateFlow<SmartNotificationConfig> = _config.asStateFlow()

    private val _history = MutableStateFlow<List<SmartNotificationRecord>>(emptyList())
    val history: StateFlow<List<SmartNotificationRecord>> = _history.asStateFlow()

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        synchronized(lock) {
            if (initialized) return
            val appCtx = context.applicationContext
            appContextRef = appCtx
            val sp = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            _config.value = SmartNotificationConfig(
                smartFilteringEnabled = sp.getBoolean(KEY_SMART_FILTERING, true),
                dmAlertsEnabled = sp.getBoolean(KEY_DM_ALERTS, true),
                groupAlertsEnabled = sp.getBoolean(KEY_GROUP_ALERTS, true),
                callAlertsEnabled = sp.getBoolean(KEY_CALL_ALERTS, true),
                statusAlertsEnabled = sp.getBoolean(KEY_STATUS_ALERTS, true),
                systemAlertsEnabled = sp.getBoolean(KEY_SYSTEM_ALERTS, true),
                groupDigestEnabled = sp.getBoolean(KEY_GROUP_DIGEST, false),
                muteWhileInChat = sp.getBoolean(KEY_MUTE_IN_CHAT, true),
                listenerCaptureEnabled = sp.getBoolean(KEY_LISTENER_CAPTURE, false),
                listenerConsentAccepted = sp.getBoolean(KEY_LISTENER_CONSENT, false)
            )
            _history.value = loadHistoryFromDisk(appCtx)
            initialized = true
        }
    }

    fun updateConfig(context: Context, transform: (SmartNotificationConfig) -> SmartNotificationConfig) {
        init(context)
        synchronized(lock) {
            val next = transform(_config.value)
            _config.value = next
            prefs?.edit()
                ?.putBoolean(KEY_SMART_FILTERING, next.smartFilteringEnabled)
                ?.putBoolean(KEY_DM_ALERTS, next.dmAlertsEnabled)
                ?.putBoolean(KEY_GROUP_ALERTS, next.groupAlertsEnabled)
                ?.putBoolean(KEY_CALL_ALERTS, next.callAlertsEnabled)
                ?.putBoolean(KEY_STATUS_ALERTS, next.statusAlertsEnabled)
                ?.putBoolean(KEY_SYSTEM_ALERTS, next.systemAlertsEnabled)
                ?.putBoolean(KEY_GROUP_DIGEST, next.groupDigestEnabled)
                ?.putBoolean(KEY_MUTE_IN_CHAT, next.muteWhileInChat)
                ?.putBoolean(KEY_LISTENER_CAPTURE, next.listenerCaptureEnabled)
                ?.putBoolean(KEY_LISTENER_CONSENT, next.listenerConsentAccepted)
                ?.apply()
        }
    }

    fun shouldAllowCategory(category: SmartNotificationCategory, cfg: SmartNotificationConfig = _config.value): Boolean {
        if (!cfg.smartFilteringEnabled) return true
        return when (category) {
            SmartNotificationCategory.DM -> cfg.dmAlertsEnabled
            SmartNotificationCategory.GROUP -> cfg.groupAlertsEnabled
            SmartNotificationCategory.CALL -> cfg.callAlertsEnabled
            SmartNotificationCategory.STATUS_UPDATE -> cfg.statusAlertsEnabled
            SmartNotificationCategory.SYSTEM -> cfg.systemAlertsEnabled
            SmartNotificationCategory.LISTENER_CAPTURE -> cfg.listenerCaptureEnabled && cfg.listenerConsentAccepted
        }
    }

    fun recordNotification(
        context: Context,
        category: SmartNotificationCategory,
        sender: String,
        preview: String,
        chatJid: String = "",
        sourcePackage: String = context.packageName,
        timestampMs: Long = System.currentTimeMillis()
    ) {
        init(context)
        val cleanSender = sender.trim().ifBlank { "Wp Mini Plus" }
        val cleanPreview = preview.trim().ifBlank { "Yeni bildirim" }
        synchronized(lock) {
            val current = _history.value
            val latestSame = current.firstOrNull()
            if (latestSame != null &&
                latestSame.sender == cleanSender &&
                latestSame.preview == cleanPreview &&
                kotlin.math.abs(timestampMs - latestSame.timestampMs) < 1500L
            ) {
                return
            }
            val next = (listOf(
                SmartNotificationRecord(
                    category = category,
                    sender = cleanSender,
                    preview = cleanPreview,
                    chatJid = chatJid,
                    sourcePackage = sourcePackage,
                    timestampMs = timestampMs,
                    isUnread = true
                )
            ) + current).take(MAX_HISTORY)
            _history.value = next
            saveHistoryToDisk(appContextRef ?: context.applicationContext, next)
        }
    }

    fun markAllRead(context: Context) {
        init(context)
        synchronized(lock) {
            val next = _history.value.map { it.copy(isUnread = false) }
            _history.value = next
            saveHistoryToDisk(appContextRef ?: context.applicationContext, next)
        }
    }

    fun deleteEntry(context: Context, id: String) {
        init(context)
        synchronized(lock) {
            val next = _history.value.filterNot { it.id == id }
            _history.value = next
            saveHistoryToDisk(appContextRef ?: context.applicationContext, next)
        }
    }

    fun clearHistory(context: Context) {
        init(context)
        synchronized(lock) {
            _history.value = emptyList()
            runCatching { File((appContextRef ?: context.applicationContext).filesDir, HISTORY_FILE).delete() }
        }
    }

    fun isNotificationListenerEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        val cn = ComponentName(context, WpNotificationListenerService::class.java)
        return enabled.contains(cn.flattenToString()) || enabled.contains(cn.flattenToShortString())
    }

    fun openNotificationListenerSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    private fun loadHistoryFromDisk(context: Context): List<SmartNotificationRecord> {
        val file = File(context.filesDir, HISTORY_FILE)
        if (!file.exists() || !file.isFile) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        SmartNotificationRecord(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            category = SmartNotificationCategory.fromKey(o.optString("category")),
                            sender = o.optString("sender", "Wp Mini Plus"),
                            preview = o.optString("preview", ""),
                            chatJid = o.optString("chatJid", ""),
                            sourcePackage = o.optString("sourcePackage", context.packageName),
                            timestampMs = o.optLong("timestampMs", System.currentTimeMillis()),
                            isUnread = o.optBoolean("isUnread", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveHistoryFromList(records: List<SmartNotificationRecord>): String {
        val arr = JSONArray()
        records.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("category", r.category.storageKey)
                    put("sender", r.sender)
                    put("preview", r.preview)
                    put("chatJid", r.chatJid)
                    put("sourcePackage", r.sourcePackage)
                    put("timestampMs", r.timestampMs)
                    put("isUnread", r.isUnread)
                }
            )
        }
        return arr.toString()
    }

    private fun saveHistoryToDisk(context: Context, records: List<SmartNotificationRecord>) {
        runCatching {
            val file = File(context.filesDir, HISTORY_FILE)
            file.writeText(saveHistoryFromList(records))
        }
    }
}
