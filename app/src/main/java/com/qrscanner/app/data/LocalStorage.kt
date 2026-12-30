package com.qrscanner.app.data

import android.content.Context
import com.qrscanner.app.model.AppSettings
import com.qrscanner.app.model.HistorySource
import com.qrscanner.app.model.QrContentType
import com.qrscanner.app.model.ScanHistoryItem
import com.qrscanner.app.ui.i18n.AppLanguage
import org.json.JSONArray
import org.json.JSONObject

class LocalStorage(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadHistory(): List<ScanHistoryItem> {
        val rawJson = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return try {
            val array = JSONArray(rawJson)
            val result = mutableListOf<ScanHistoryItem>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val type = runCatching { QrContentType.valueOf(obj.getString("contentType")) }
                    .getOrDefault(QrContentType.TEXT)
                val source = runCatching { HistorySource.valueOf(obj.getString("source")) }
                    .getOrDefault(HistorySource.SCANNED)
                result.add(
                    ScanHistoryItem(
                        id = obj.getString("id"),
                        rawValue = obj.getString("rawValue"),
                        formatLabel = obj.optString("formatLabel", "QR Code"),
                        contentType = type,
                        title = obj.optString("title", obj.getString("rawValue")),
                        subtitle = obj.optString("subtitle", ""),
                        source = source,
                        timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis())
                    )
                )
            }
            result.sortedByDescending { it.timestampMillis }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveHistory(items: List<ScanHistoryItem>) {
        val array = JSONArray()
        items.take(MAX_HISTORY_ITEMS).forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("rawValue", item.rawValue)
                put("formatLabel", item.formatLabel)
                put("contentType", item.contentType.name)
                put("title", item.title)
                put("subtitle", item.subtitle)
                put("source", item.source.name)
                put("timestampMillis", item.timestampMillis)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_HISTORY, array.toString()).apply()
    }

    fun loadSettings(): AppSettings = AppSettings(
        vibrateOnScan = prefs.getBoolean(KEY_VIBRATE, true),
        beepOnScan = prefs.getBoolean(KEY_BEEP, true),
        autoCopy = prefs.getBoolean(KEY_AUTO_COPY, false),
        autoOpenUrl = prefs.getBoolean(KEY_AUTO_OPEN_URL, false),
        language = AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, AppLanguage.ENGLISH.code))
    )

    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putBoolean(KEY_VIBRATE, settings.vibrateOnScan)
            .putBoolean(KEY_BEEP, settings.beepOnScan)
            .putBoolean(KEY_AUTO_COPY, settings.autoCopy)
            .putBoolean(KEY_AUTO_OPEN_URL, settings.autoOpenUrl)
            .putString(KEY_LANGUAGE, settings.language.code)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "qr_scanner_prefs"
        private const val KEY_HISTORY = "history_json"
        private const val KEY_VIBRATE = "vibrate_on_scan"
        private const val KEY_BEEP = "beep_on_scan"
        private const val KEY_AUTO_COPY = "auto_copy"
        private const val KEY_AUTO_OPEN_URL = "auto_open_url"
        private const val KEY_LANGUAGE = "app_language"
        private const val MAX_HISTORY_ITEMS = 250
    }
}
