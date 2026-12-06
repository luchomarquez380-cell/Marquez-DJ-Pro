package com.example.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppSettings
import com.example.model.ExtensionItem
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVdjPalette

@Composable
fun SettingsSheet(
    settings: AppSettings,
    extensions: List<ExtensionItem>,
    onToggleNightMode: () -> Unit,
    onToggleHighContrast: () -> Unit,
    onToggleKeepAwake: () -> Unit,
    onToggleLeftHanded: () -> Unit,
    onToggleAutoReconnect: () -> Unit,
    onSelectPitchRange: (Float) -> Unit,
    onInstallExtension: (String) -> Unit,
    onUninstallExtension: (String) -> Unit,
    onDownloadCustomExtension: (String) -> Unit,
    onExitApp: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val palette = LocalVdjPalette.current
    var customUrl by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Booth Settings & Extensions",
                color = palette.textPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onExitApp,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.cueRed,
                        contentColor = palette.background
                    ),
                    modifier = Modifier
                        .sizeIn(minHeight = 44.dp)
                        .testTag("settings_exit_app_btn")
                ) {
                    Text("EXIT APP", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = onClose,
                    modifier = Modifier
                        .sizeIn(minHeight = 44.dp)
                        .testTag("settings_close_btn")
                ) {
                    Text("Close")
                }
            }
        }

        // --- Downloadable DJ Extensions Store ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(palette.background)
                .border(1.dp, palette.fxPurple.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "DJ EXTENSIONS & PACK DOWNLOADS",
                color = palette.fxPurple,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = JetBrainsMonoFontFamily
            )

            extensions.forEach { ext ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.surfaceElevated)
                        .border(1.dp, if (ext.isInstalled) palette.playGreen else palette.border, RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "${ext.name} • v${ext.version}",
                                color = palette.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${ext.category.label} • ${ext.sizeLabel} — ${ext.description}",
                                color = palette.textSecondary,
                                fontSize = 10.sp
                            )
                        }
                        if (ext.isInstalled) {
                            OutlinedButton(
                                onClick = { onUninstallExtension(ext.id) },
                                modifier = Modifier
                                    .sizeIn(minHeight = 40.dp)
                                    .testTag("ext_remove_${ext.id}")
                            ) {
                                Text("Installed ✓", color = palette.playGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = { onInstallExtension(ext.id) },
                                enabled = !ext.isDownloading,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.fxPurple,
                                    contentColor = palette.background
                                ),
                                modifier = Modifier
                                    .sizeIn(minHeight = 40.dp)
                                    .testTag("ext_download_${ext.id}")
                            ) {
                                Text(
                                    text = if (ext.isDownloading) "${(ext.progress * 100).toInt()}%" else "Download",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    if (ext.isDownloading) {
                        LinearProgressIndicator(
                            progress = { ext.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp),
                            color = palette.fxPurple
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = customUrl,
                    onValueChange = { customUrl = it },
                    placeholder = { Text("https://example.com/custom-mapping-or-extension.json", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ext_custom_url_input")
                )
                Button(
                    onClick = {
                        onDownloadCustomExtension(customUrl)
                        customUrl = ""
                    },
                    enabled = customUrl.isNotBlank(),
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("ext_custom_download_btn")
                ) {
                    Text("Fetch URL", fontSize = 11.sp)
                }
            }
        }

        SettingToggleRow(
            title = "Night Mode (Dark Club Red-Shift)",
            subtitle = "Dims bright cyan highlights to protect night vision in dark booths.",
            checked = settings.nightMode,
            tag = "settings_night_switch",
            onCheckedChange = onToggleNightMode
        )

        SettingToggleRow(
            title = "High-Contrast Mode",
            subtitle = "Maximum contrast borders and bright neon accents for outdoor daylight or accessibility.",
            checked = settings.highContrastMode,
            tag = "settings_high_contrast_switch",
            onCheckedChange = onToggleHighContrast
        )

        SettingToggleRow(
            title = "Keep Screen Awake During Set",
            subtitle = "Prevents screen timeout while performing.",
            checked = settings.keepScreenAwake,
            tag = "settings_keep_awake_switch",
            onCheckedChange = onToggleKeepAwake
        )

        SettingToggleRow(
            title = "Left-Handed Deck Mirroring",
            subtitle = "Mirrors Deck B to the left and Deck A to the right, including mixer channels and crossfader.",
            checked = settings.leftHandedLayout,
            tag = "settings_left_handed_switch",
            onCheckedChange = onToggleLeftHanded
        )

        SettingToggleRow(
            title = "Auto-Reconnect to VirtualDJ",
            subtitle = "Automatically retries the Wi-Fi Network Control link if dropped.",
            checked = settings.autoReconnect,
            tag = "settings_auto_reconnect_switch",
            onCheckedChange = onToggleAutoReconnect
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(palette.surfaceElevated)
                .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Pitch Fader Range", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(8f, 16f).forEach { range ->
                    val active = settings.pitchRangePercent == range
                    Box(
                        modifier = Modifier
                            .sizeIn(minWidth = 56.dp, minHeight = 44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) palette.deckA else palette.background)
                            .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                            .clickable { onSelectPitchRange(range) }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "±${range.toInt()}%",
                            color = if (active) palette.background else palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: () -> Unit
) {
    val palette = LocalVdjPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(palette.surfaceElevated)
            .border(1.dp, palette.border, RoundedCornerShape(8.dp))
            .clickable(onClick = onCheckedChange)
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(subtitle, color = palette.textSecondary, fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = { onCheckedChange() },
            modifier = Modifier.testTag(tag)
        )
    }
}
