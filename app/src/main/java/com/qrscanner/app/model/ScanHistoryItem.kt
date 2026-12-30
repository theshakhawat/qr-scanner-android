package com.qrscanner.app.model

import com.qrscanner.app.ui.i18n.AppLanguage

enum class HistorySource {
    SCANNED,
    CREATED
}

data class ScanHistoryItem(
    val id: String,
    val rawValue: String,
    val formatLabel: String,
    val contentType: QrContentType,
    val title: String,
    val subtitle: String,
    val source: HistorySource,
    val timestampMillis: Long
)

data class AppSettings(
    val vibrateOnScan: Boolean = true,
    val beepOnScan: Boolean = true,
    val autoCopy: Boolean = false,
    val autoOpenUrl: Boolean = false,
    val language: AppLanguage = AppLanguage.ENGLISH
)
