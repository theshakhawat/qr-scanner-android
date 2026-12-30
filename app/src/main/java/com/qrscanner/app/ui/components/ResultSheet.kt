package com.qrscanner.app.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.qrscanner.app.model.ParsedQrContent
import com.qrscanner.app.model.QrContentType
import com.qrscanner.app.ui.i18n.LocalStrings
import java.net.URLEncoder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultBottomSheet(
    content: ParsedQrContent,
    formatLabel: String,
    onDismiss: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val s = LocalStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape
                        )
                ) {
                    Icon(
                        imageVector = iconForType(content.type),
                        contentDescription = s.typeLabel(content.type),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.typeLabel(content.type),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = formatLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (content.type) {
                QrContentType.WIFI -> content.wifi?.let { wifi ->
                    InfoCard {
                        DetailRow(s.wifiNetwork, wifi.ssid.ifBlank { "—" })
                        DetailRow(s.wifiSecurity, wifi.security)
                        if (wifi.password.isNotEmpty()) {
                            DetailRow(s.wifiPassword, wifi.password, monospace = true)
                        }
                        if (wifi.hidden) {
                            DetailRow(s.wifiVisibility, s.wifiHidden)
                        }
                    }
                }

                QrContentType.CONTACT -> content.contact?.let { c ->
                    InfoCard {
                        if (c.name.isNotBlank()) DetailRow(s.labelName, c.name)
                        if (c.phone.isNotBlank()) DetailRow(s.labelPhone, c.phone)
                        if (c.email.isNotBlank()) DetailRow(s.labelEmail, c.email)
                        if (c.organization.isNotBlank()) DetailRow(s.labelCompany, c.organization)
                    }
                }

                QrContentType.EMAIL -> content.email?.let { e ->
                    InfoCard {
                        DetailRow(s.labelTo, e.address.ifBlank { "—" })
                        if (e.subject.isNotBlank()) DetailRow(s.labelSubject, e.subject)
                        if (e.body.isNotBlank()) DetailRow(s.labelBody, e.body)
                    }
                }

                QrContentType.SMS -> content.sms?.let { sms ->
                    InfoCard {
                        DetailRow(s.labelNumber, sms.number.ifBlank { "—" })
                        if (sms.message.isNotBlank()) DetailRow(s.labelMessage, sms.message)
                    }
                }

                QrContentType.GEO -> content.geo?.let { geo ->
                    InfoCard {
                        if (geo.label.isNotBlank()) DetailRow(s.labelPlace, geo.label)
                        DetailRow(s.labelLatitude, geo.latitude, monospace = true)
                        DetailRow(s.labelLongitude, geo.longitude, monospace = true)
                    }
                }

                else -> {
                    InfoCard {
                        SelectionContainer {
                            Text(
                                text = content.raw,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            when (content.type) {
                QrContentType.URL -> content.url?.let { url ->
                    Button(
                        onClick = {
                            safeStartActivity(context, Intent(Intent.ACTION_VIEW, Uri.parse(url))) {
                                onMessage(s.noAppLink)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(s.openWebsite)
                    }
                }

                QrContentType.WIFI -> content.wifi?.let { wifi ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (wifi.password.isNotEmpty()) {
                            Button(
                                onClick = {
                                    copyToClipboard(context, "Wi-Fi Password", wifi.password)
                                    onMessage(s.wifiPassCopiedMsg)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(s.copyPass)
                            }
                        }
                        FilledTonalButton(
                            onClick = {
                                safeStartActivity(context, Intent(Settings.ACTION_WIFI_SETTINGS)) {
                                    onMessage(s.wifiSettingsError)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Wifi, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.wifiSettings)
                        }
                    }
                }

                QrContentType.PHONE -> content.phoneNumber?.let { phone ->
                    Button(
                        onClick = {
                            safeStartActivity(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))) {
                                onMessage(s.noDialer)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("${s.callPrefix} $phone")
                    }
                }

                QrContentType.SMS -> content.sms?.let { sms ->
                    Button(
                        onClick = {
                            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${sms.number}")).apply {
                                putExtra("sms_body", sms.message)
                            }
                            safeStartActivity(context, intent) { onMessage(s.noSms) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(s.sendSms)
                    }
                }

                QrContentType.EMAIL -> content.email?.let { email ->
                    Button(
                        onClick = {
                            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${email.address}")).apply {
                                putExtra(Intent.EXTRA_SUBJECT, email.subject)
                                putExtra(Intent.EXTRA_TEXT, email.body)
                            }
                            safeStartActivity(context, intent) { onMessage(s.noEmail) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(s.sendEmail)
                    }
                }

                QrContentType.GEO -> content.geo?.let { geo ->
                    Button(
                        onClick = {
                            val uri = Uri.parse("geo:${geo.latitude},${geo.longitude}?q=${geo.latitude},${geo.longitude}")
                            safeStartActivity(context, Intent(Intent.ACTION_VIEW, uri)) {
                                onMessage(s.noMaps)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(s.openInMaps)
                    }
                }

                QrContentType.CONTACT -> content.contact?.let { c ->
                    Button(
                        onClick = {
                            val intent = Intent(Intent.ACTION_INSERT).apply {
                                type = ContactsContract.Contacts.CONTENT_TYPE
                                putExtra(ContactsContract.Intents.Insert.NAME, c.name)
                                putExtra(ContactsContract.Intents.Insert.PHONE, c.phone)
                                putExtra(ContactsContract.Intents.Insert.EMAIL, c.email)
                                putExtra(ContactsContract.Intents.Insert.COMPANY, c.organization)
                            }
                            safeStartActivity(context, intent) { onMessage(s.noContacts) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(s.saveContact)
                    }
                }

                QrContentType.TEXT -> {
                    Button(
                        onClick = {
                            val encoded = URLEncoder.encode(content.raw, "UTF-8")
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$encoded"))
                            safeStartActivity(context, intent) { onMessage(s.noBrowser) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(s.searchWeb)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = {
                        copyToClipboard(context, "QR Result", content.raw)
                        onMessage(s.copiedMsg)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(s.copy)
                }

                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, content.raw)
                        }
                        safeStartActivity(context, Intent.createChooser(intent, s.share)) {
                            onMessage(s.shareError)
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(s.share)
                }
            }
        }
    }
}

@Composable
private fun InfoCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, monospace: Boolean = false) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SelectionContainer {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontFamily = if (monospace) FontFamily.Monospace else FontFamily.Default
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

fun iconForType(type: QrContentType): ImageVector = when (type) {
    QrContentType.URL -> Icons.Outlined.Language
    QrContentType.WIFI -> Icons.Outlined.Wifi
    QrContentType.PHONE -> Icons.Outlined.Call
    QrContentType.SMS -> Icons.Outlined.Sms
    QrContentType.EMAIL -> Icons.Outlined.Email
    QrContentType.GEO -> Icons.Outlined.LocationOn
    QrContentType.CONTACT -> Icons.Outlined.PersonAdd
    QrContentType.TEXT -> Icons.Outlined.TextFields
}

fun formatBadgeIcon(): ImageVector = Icons.Outlined.QrCode2

fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

fun safeStartActivity(context: Context, intent: Intent, onError: () -> Unit) {
    try {
        context.startActivity(intent.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
    } catch (_: Exception) {
        onError()
    }
}
