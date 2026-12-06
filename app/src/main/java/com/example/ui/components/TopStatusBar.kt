package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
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
import com.example.ui.theme.SpaceGroteskFontFamily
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
    isAnyDeckPlaying: Boolean,
    hasVideoLoaded: Boolean,
    hasStemsActive: Boolean = false,
    hasSamplerLoaded: Boolean = false,
    onOpenConnection: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenFileBrowser: () -> Unit,
    onOpenStems: () -> Unit = {},
    onOpenSampler: () -> Unit = {},
    onOpenControllers: () -> Unit,
    onOpenRecording: () -> Unit,
    onOpenVideoMix: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleSetTimer: () -> Unit,
    onToggleNightMode: () -> Unit,
    onRequestExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVdjPalette.current

    val (connDotColor, connText) = when (connectionState) {
        is ConnectionState.Connected -> palette.playGreen to "VDJ ${connectionState.latencyMs}ms"
        is ConnectionState.Connecting -> palette.warningAmber to "LINKING…"
        is ConnectionState.Discovering -> palette.deckA to "SCAN…"
        is ConnectionState.Reconnecting -> palette.warningAmber to "RETRY #${connectionState.attempt}"
        is ConnectionState.Lost -> palette.cueRed to "LOST"
        is ConnectionState.Disconnected -> palette.textSecondary to "CONNECT"
    }

    val animatedConnColor by animateColorAsState(targetValue = connDotColor, label = "conn_dot")
    val isRecording = recordingState is RecordingState.RecordingPhone ||
        recordingState is RecordingState.RecordingComputer
    val connectedControllers = controllers.count { it.isConnected }

    val pulseTransition = rememberInfiniteTransition(label = "top_pulse")
    val beatAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beat_led_alpha"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.surfaceElevated, palette.surface)
                )
            )
            .border(width = 1.dp, color = palette.border)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Brand Badge with beat pulse dot
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(palette.deckA, palette.fxPurple)
                    )
                )
                .padding(horizontal = 9.dp, vertical = 5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .alpha(if (isAnyDeckPlaying) beatAlpha else 0.7f)
                    .clip(CircleShape)
                    .background(palette.background)
            )
            Text(
                text = "MARQUEZ",
                color = palette.background,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = SpaceGroteskFontFamily,
                maxLines = 1
            )
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StatusChip(
                dotColor = animatedConnColor,
                label = connText,
                tag = "top_connection_btn",
                accessibilityLabel = "VirtualDJ connection status: $connText. Tap to configure.",
                onClick = onOpenConnection,
                highlightBorder = connectionState is ConnectionState.Connected || connectionState is ConnectionState.Lost
            )

            StatusChip(
                dotColor = palette.deckA,
                label = "CRATES",
                tag = "top_library_btn",
                accessibilityLabel = "Open track crates browser",
                onClick = onOpenLibrary
            )

            StatusChip(
                dotColor = palette.playGreen,
                label = "FILES",
                tag = "top_files_btn",
                accessibilityLabel = "Open custom in-app file browser and auto-finder",
                onClick = onOpenFileBrowser
            )

            StatusChip(
                dotColor = if (hasStemsActive) palette.fxPurple else palette.fxPurple.copy(alpha = 0.78f),
                label = "STEMS",
                tag = "top_stems_btn",
                accessibilityLabel = "Open real-time Stem Separation Studio and Stem Button Library",
                onClick = onOpenStems,
                highlightBorder = hasStemsActive
            )

            StatusChip(
                dotColor = if (hasSamplerLoaded) palette.fxPurple else palette.deckB,
                label = "SAMPLER",
                tag = "top_sampler_btn",
                accessibilityLabel = "Open custom user audio sampler rack",
                onClick = onOpenSampler,
                highlightBorder = hasSamplerLoaded
            )

            StatusChip(
                dotColor = if (hasVideoLoaded) palette.playGreen else palette.textSecondary,
                label = "VIDEO",
                tag = "top_video_btn",
                accessibilityLabel = "Open real-time MP4 Video Mix Studio",
                onClick = onOpenVideoMix,
                highlightBorder = hasVideoLoaded
            )

            StatusChip(
                dotColor = if (connectedControllers > 0) palette.playGreen else palette.textSecondary,
                label = if (connectedControllers > 0) "MIDI ($connectedControllers)" else "MIDI",
                tag = "top_controllers_btn",
                accessibilityLabel = "Open USB and Bluetooth MIDI controllers and mapping",
                onClick = onOpenControllers,
                highlightBorder = connectedControllers > 0
            )

            StatusChip(
                dotColor = if (isRecording) palette.cueRed else palette.textSecondary,
                label = if (isRecording) "REC ●" else "REC",
                tag = "top_recording_btn",
                accessibilityLabel = "Open recording and session log",
                onClick = onOpenRecording,
                highlightBorder = isRecording,
                dotAlpha = if (isRecording) beatAlpha else 1f
            )

            StatusChip(
                dotColor = if (isSetTimerRunning) palette.playGreen else palette.textSecondary,
                label = formatTimerClock(setTimerSeconds),
                tag = "top_set_timer_btn",
                accessibilityLabel = "Set timer ${formatTimerClock(setTimerSeconds)}. Tap to ${if (isSetTimerRunning) "pause" else "start"}.",
                onClick = onToggleSetTimer
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            StatusChip(
                dotColor = if (nightMode || highContrastMode) palette.warningAmber else palette.fxPurple,
                label = when {
                    highContrastMode -> "HI-CON"
                    nightMode -> "NIGHT"
                    else -> "CLUB"
                },
                tag = "top_night_mode_btn",
                accessibilityLabel = "Toggle night mode theme",
                onClick = onToggleNightMode
            )

            StatusChip(
                dotColor = palette.textSecondary,
                label = "SETUP",
                tag = "top_settings_btn",
                accessibilityLabel = "Open settings and extensions store",
                onClick = onOpenSettings
            )

            StatusChip(
                dotColor = palette.cueRed,
                label = "EXIT",
                tag = "top_exit_btn",
                accessibilityLabel = "Exit Marquez DJ Pro",
                onClick = onRequestExit,
                highlightBorder = true
            )
        }
    }
}

@Composable
private fun StatusChip(
    dotColor: Color,
    label: String,
    tag: String,
    accessibilityLabel: String,
    onClick: () -> Unit,
    highlightBorder: Boolean = false,
    dotAlpha: Float = 1f
) {
    val palette = LocalVdjPalette.current
    Row(
        modifier = Modifier
            .height(29.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(
                if (highlightBorder) dotColor.copy(alpha = 0.18f) else palette.background.copy(alpha = 0.78f)
            )
            .border(
                width = if (highlightBorder || palette.isHighContrast) 1.3.dp else 1.dp,
                color = if (highlightBorder) dotColor.copy(alpha = 0.85f) else palette.border,
                shape = RoundedCornerShape(7.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp)
            .testTag(tag)
            .semantics { contentDescription = accessibilityLabel },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .alpha(dotAlpha)
                .shadow(elevation = if (highlightBorder) 4.dp else 0.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = label,
            color = if (highlightBorder) palette.textPrimary else palette.textPrimary.copy(alpha = 0.94f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = JetBrainsMonoFontFamily,
            maxLines = 1
        )
    }
}

fun formatTimerClock(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
}
