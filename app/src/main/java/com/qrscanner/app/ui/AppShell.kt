package com.qrscanner.app.ui

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.qrscanner.app.data.LocalStorage
import com.qrscanner.app.model.AppSettings
import com.qrscanner.app.model.HistorySource
import com.qrscanner.app.model.ParsedQrContent
import com.qrscanner.app.model.QrContentParser
import com.qrscanner.app.model.QrContentType
import com.qrscanner.app.model.ScanHistoryItem
import com.qrscanner.app.ui.components.ResultBottomSheet
import com.qrscanner.app.ui.components.copyToClipboard
import com.qrscanner.app.ui.components.safeStartActivity
import com.qrscanner.app.ui.i18n.AppLanguage
import com.qrscanner.app.ui.i18n.AppStrings
import com.qrscanner.app.ui.i18n.LocalStrings
import com.qrscanner.app.ui.i18n.stringsFor
import com.qrscanner.app.ui.screens.GenerateScreen
import com.qrscanner.app.ui.screens.HistoryScreen
import com.qrscanner.app.ui.screens.ScanScreen
import kotlinx.coroutines.launch
import java.util.UUID

private enum class AppTab(val icon: ImageVector) {
    SCAN(Icons.Outlined.QrCodeScanner),
    GENERATE(Icons.Outlined.QrCode2),
    HISTORY(Icons.Outlined.History);

    fun label(s: AppStrings): String = when (this) {
        SCAN -> s.tabScan
        GENERATE -> s.tabCreate
        HISTORY -> s.tabHistory
    }
}

@Composable
fun AppShell() {
    val context = LocalContext.current
    val storage = remember { LocalStorage(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableStateOf(AppTab.SCAN) }
    var history by remember { mutableStateOf(storage.loadHistory()) }
    var settings by remember { mutableStateOf(storage.loadSettings()) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    var activeResult by remember { mutableStateOf<Pair<ParsedQrContent, String>?>(null) }

    val strings = stringsFor(settings.language)

    fun toggleLanguage() {
        val next = if (settings.language == AppLanguage.ENGLISH) AppLanguage.BANGLA else AppLanguage.ENGLISH
        val updated = settings.copy(language = next)
        settings = updated
        storage.saveSettings(updated)
    }

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun addHistoryEntry(raw: String, formatLabel: String, source: HistorySource): ParsedQrContent {
        val parsed = QrContentParser.parse(raw, formatLabel)
        val item = ScanHistoryItem(
            id = UUID.randomUUID().toString(),
            rawValue = raw,
            formatLabel = formatLabel,
            contentType = parsed.type,
            title = parsed.displayTitle,
            subtitle = parsed.displaySubtitle,
            source = source,
            timestampMillis = System.currentTimeMillis()
        )
        val updated = listOf(item) + history.filterNot {
            it.rawValue == raw && it.source == source &&
                (System.currentTimeMillis() - it.timestampMillis) < 5_000L
        }
        history = updated
        storage.saveHistory(updated)
        return parsed
    }

    fun triggerScanFeedback(context: Context, currentSettings: AppSettings) {
        if (currentSettings.vibrateOnScan) {
            runCatching {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(55L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(55L)
                }
            }
        }
        if (currentSettings.beepOnScan) {
            runCatching {
                val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75)
                tg.startTone(ToneGenerator.TONE_PROP_BEEP, 120)
            }
        }
    }

    CompositionLocalProvider(LocalStrings provides strings) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                NavigationBar {
                    AppTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = currentTab == tab,
                            onClick = { currentTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.label(strings)) },
                            label = { Text(tab.label(strings)) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            when (currentTab) {
                AppTab.SCAN -> {
                    ScanScreen(
                        isPaused = activeResult != null || showSettingsDialog,
                        onDetected = { detection ->
                            triggerScanFeedback(context, settings)
                            val parsed = addHistoryEntry(
                                raw = detection.rawValue,
                                formatLabel = detection.formatLabel,
                                source = HistorySource.SCANNED
                            )
                            if (settings.autoCopy) {
                                copyToClipboard(context, "QR Result", detection.rawValue)
                            }
                            if (settings.autoOpenUrl && parsed.type == QrContentType.URL && parsed.url != null) {
                                safeStartActivity(context, Intent(Intent.ACTION_VIEW, Uri.parse(parsed.url))) {
                                    activeResult = parsed to detection.formatLabel
                                }
                            } else {
                                activeResult = parsed to detection.formatLabel
                            }
                        },
                        onToggleLanguage = ::toggleLanguage,
                        onOpenSettings = { showSettingsDialog = true },
                        onMessage = ::showMessage,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }

                AppTab.GENERATE -> {
                    GenerateScreen(
                        onToggleLanguage = ::toggleLanguage,
                        onSaveToHistory = { payload ->
                            addHistoryEntry(
                                raw = payload,
                                formatLabel = "QR Code",
                                source = HistorySource.CREATED
                            )
                        },
                        onMessage = ::showMessage,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }

                AppTab.HISTORY -> {
                    HistoryScreen(
                        items = history,
                        onToggleLanguage = ::toggleLanguage,
                        onSelectItem = { item ->
                            val parsed = QrContentParser.parse(item.rawValue, item.formatLabel)
                            activeResult = parsed to item.formatLabel
                        },
                        onDeleteItem = { id ->
                            val updated = history.filterNot { it.id == id }
                            history = updated
                            storage.saveHistory(updated)
                        },
                        onClearAll = {
                            history = emptyList()
                            storage.saveHistory(emptyList())
                            showMessage(strings.historyClearedMsg)
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }
            }
        }

        activeResult?.let { (content, formatLabel) ->
            ResultBottomSheet(
                content = content,
                formatLabel = formatLabel,
                onDismiss = { activeResult = null },
                onMessage = ::showMessage
            )
        }

        if (showSettingsDialog) {
            SettingsDialog(
                settings = settings,
                onUpdate = { updated ->
                    settings = updated
                    storage.saveSettings(updated)
                },
                onDismiss = { showSettingsDialog = false }
            )
        }
    }
}

@Composable
private fun SettingsDialog(
    settings: AppSettings,
    onUpdate: (AppSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.settingsTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column {
                    Text(
                        text = s.setLanguage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = s.setLanguageDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = settings.language == lang,
                                onClick = { onUpdate(settings.copy(language = lang)) },
                                label = { Text(lang.displayName) }
                            )
                        }
                    }
                }
                SettingToggleRow(
                    title = s.setVibrate,
                    subtitle = s.setVibrateDesc,
                    checked = settings.vibrateOnScan,
                    onCheckedChange = { onUpdate(settings.copy(vibrateOnScan = it)) }
                )
                SettingToggleRow(
                    title = s.setBeep,
                    subtitle = s.setBeepDesc,
                    checked = settings.beepOnScan,
                    onCheckedChange = { onUpdate(settings.copy(beepOnScan = it)) }
                )
                SettingToggleRow(
                    title = s.setAutoCopy,
                    subtitle = s.setAutoCopyDesc,
                    checked = settings.autoCopy,
                    onCheckedChange = { onUpdate(settings.copy(autoCopy = it)) }
                )
                SettingToggleRow(
                    title = s.setAutoOpen,
                    subtitle = s.setAutoOpenDesc,
                    checked = settings.autoOpenUrl,
                    onCheckedChange = { onUpdate(settings.copy(autoOpenUrl = it)) }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(s.doneBtn)
            }
        }
    )
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
