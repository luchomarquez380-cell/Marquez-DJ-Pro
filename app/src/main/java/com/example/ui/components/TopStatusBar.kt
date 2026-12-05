package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ConnectionState
import com.example.model.ControllerDeviceInfo
import com.example.model.RecordingState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVdjPalette
import java.util.Locale

@Composable
fun TopStatusBar(
    connectionState: ConnectionState,
    controllers: List<ControllerDeviceInfo>,
    recordingState: RecordingState,
    setTimerSeconds: Long,
    isSetTimerRunning: Boolean,
    nightMode: Boolean,
    highContrastMode: Boolean,
    onOpenConnection: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenControllers: () -> Unit,
    onOpenRecording: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleSetTimer: () -> Unit,
    onToggleNightMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVdjPalette.current

    val (connDotColor, connText) = when (connectionState) {
        is ConnectionState.Connected -> palette.playGreen to "VDJ • ${connectionState.latencyMs}ms"
        is ConnectionState.Connecting -> palette.warningAmber to "Connecting…"
        is ConnectionState.Discovering -> palette.deckA to "Scanning LAN…"
        is ConnectionState.Reconnecting -> palette.warningAmber to "Reconnecting #${connectionState.attempt}"
        is ConnectionState.Lost -> palette.cueRed to "Link Lost"
        is ConnectionState.Disconnected -> palette.textSecondary to "Connect VDJ"
    }

    val isRecording = recordingState is RecordingState.RecordingPhone ||
        recordingState is RecordingState.RecordingComputer

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.surface)
            .border(1.dp, palette.border)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // VirtualDJ Connection Pill
        StatusChip(
            dotColor = connDotColor,
            label = connText,
            tag = "top_connection_btn",
            accessibilityLabel = "VirtualDJ connection status: $connText. Tap to configure.",
            onClick = onOpenConnection
        )

        // Library Browser
        StatusChip(
            dotColor = palette.deckA,
            label = "LIBRARY",
            tag = "top_library_btn",
            accessibilityLabel = "Open track library browser",
            onClick = onOpenLibrary
        )

        // USB / Bluetooth MIDI Controllers
        val connectedControllers = controllers.count { it.isConnected }
        StatusChip(
            dotColor = if (connectedControllers > 0) palette.playGreen else palette.textSecondary,
            label = if (connectedControllers > 0) "MIDI ($connectedControllers)" else "MIDI",
            tag = "top_controllers_btn",
            accessibilityLabel = "Open USB and Bluetooth MIDI controllers and mapping",
            onClick = onOpenControllers
        )

        // Recording & Session Log
        StatusChip(
            dotColor = if (isRecording) palette.cueRed else palette.textSecondary,
            label = if (isRecording) "REC ON" else "REC / LOG",
            tag = "top_recording_btn",
            accessibilityLabel = "Open recording and session log",
            onClick = onOpenRecording,
            highlightBorder = isRecording
        )

        // Set Timer
        StatusChip(
            dotColor = if (isSetTimerRunning) palette.playGreen else palette.textSecondary,
            label = "SET ${formatTimerClock(setTimerSeconds)}",
            tag = "top_set_timer_btn",
            accessibilityLabel = "Set timer ${formatTimerClock(setTimerSeconds)}. Tap to ${if (isSetTimerRunning) "pause" else "start"}.",
            onClick = onToggleSetTimer
        )

        // Quick Night Mode toggle
        StatusChip(
            dotColor = if (nightMode || highContrastMode) palette.warningAmber else palette.textSecondary,
            label = when {
                highContrastMode -> "HI-CON"
                nightMode -> "NIGHT"
                else -> "CLUB"
            },
            tag = "top_night_mode_btn",
            accessibilityLabel = "Toggle night mode theme",
            onClick = onToggleNightMode
        )

        // Settings
        StatusChip(
            dotColor = palette.textSecondary,
            label = "SETUP",
            tag = "top_settings_btn",
            accessibilityLabel = "Open settings and layout options",
            onClick = onOpenSettings
        )
    }
}

@Composable
private fun StatusChip(
    dotColor: Color,
    label: String,
    tag: String,
    accessibilityLabel: String,
    onClick: () -> Unit,
    highlightBorder: Boolean = false
) {
    val palette = LocalVdjPalette.current
    Row(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(palette.surfaceElevated)
            .border(
                width = if (highlightBorder || palette.isHighContrast) 1.5.dp else 1.dp,
                color = if (highlightBorder) dotColor else palette.border,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(tag)
            .semantics { contentDescription = accessibilityLabel },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = label,
            color = palette.textPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = JetBrainsMonoFontFamily
        )
    }
}

fun formatTimerClock(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
}
