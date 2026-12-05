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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppSettings
import com.example.ui.theme.LocalVdjPalette

@Composable
fun SettingsSheet(
    settings: AppSettings,
    onToggleNightMode: () -> Unit,
    onToggleHighContrast: () -> Unit,
    onToggleKeepAwake: () -> Unit,
    onToggleLeftHanded: () -> Unit,
    onToggleAutoReconnect: () -> Unit,
    onSelectPitchRange: (Float) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val palette = LocalVdjPalette.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Booth & Display Settings",
                color = palette.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            OutlinedButton(
                onClick = onClose,
                modifier = Modifier
                    .sizeIn(minHeight = 48.dp)
                    .testTag("settings_close_btn")
            ) {
                Text("Close")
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
                            .sizeIn(minWidth = 56.dp, minHeight = 48.dp)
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
