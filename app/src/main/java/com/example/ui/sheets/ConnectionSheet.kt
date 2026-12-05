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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ConnectionState
import com.example.model.DiscoveredHost
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVdjPalette

@Composable
fun ConnectionSheet(
    connectionState: ConnectionState,
    discoveredHosts: List<DiscoveredHost>,
    initialHost: String,
    initialPort: Int,
    initialToken: String,
    onStartDiscovery: () -> Unit,
    onConnect: (host: String, port: Int, token: String) -> Unit,
    onDisconnect: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val palette = LocalVdjPalette.current

    var hostInput by remember(initialHost) { mutableStateOf(initialHost) }
    var portInput by remember(initialPort) { mutableStateOf(initialPort.toString()) }
    var tokenInput by remember(initialToken) { mutableStateOf(initialToken) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "VirtualDJ Network Control",
                color = palette.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            OutlinedButton(
                onClick = onClose,
                modifier = Modifier
                    .sizeIn(minHeight = 48.dp)
                    .testTag("conn_close_btn")
            ) {
                Text("Close")
            }
        }

        // Live connection status & error card
        val statusSummary = when (connectionState) {
            is ConnectionState.Connected ->
                "Connected to ${connectionState.host}:${connectionState.port} • Latency ${connectionState.latencyMs} ms"
            is ConnectionState.Connecting ->
                "Connecting to ${connectionState.host}:${connectionState.port}…"
            is ConnectionState.Discovering ->
                "Scanning local Wi-Fi (Bonjour mDNS & LAN HTTP ports 80, 8090, 8088)…"
            is ConnectionState.Reconnecting ->
                "Reconnecting to ${connectionState.host}:${connectionState.port} (Attempt #${connectionState.attempt}) — ${connectionState.lastError}"
            is ConnectionState.Lost ->
                "Connection lost (${connectionState.host}:${connectionState.port}): ${connectionState.errorMessage}"
            is ConnectionState.Disconnected ->
                connectionState.reason ?: "Not connected to VirtualDJ."
        }
        val statusBorder = when (connectionState) {
            is ConnectionState.Connected -> palette.playGreen
            is ConnectionState.Lost -> palette.cueRed
            is ConnectionState.Reconnecting, is ConnectionState.Connecting -> palette.warningAmber
            else -> palette.border
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(palette.surfaceElevated)
                .border(1.dp, statusBorder, RoundedCornerShape(8.dp))
                .padding(12.dp)
        ) {
            Text(
                text = statusSummary,
                color = palette.textPrimary,
                fontSize = 13.sp
            )
        }

        // Auto-Discovery section
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Auto-Discovered Computers",
                color = palette.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Button(
                onClick = onStartDiscovery,
                modifier = Modifier
                    .sizeIn(minHeight = 48.dp)
                    .testTag("conn_scan_lan_btn")
            ) {
                Text("Scan LAN")
            }
        }

        if (discoveredHosts.isEmpty()) {
            Text(
                text = "Tap Scan LAN to search for VirtualDJ on Wi-Fi, or enter the IP and port manually below.",
                color = palette.textSecondary,
                fontSize = 12.sp
            )
        } else {
            discoveredHosts.forEach { host ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.surfaceElevated)
                        .border(1.dp, palette.deckA, RoundedCornerShape(8.dp))
                        .clickable {
                            hostInput = host.ip
                            portInput = host.port.toString()
                            onConnect(host.ip, host.port, tokenInput)
                        }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(host.name, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(
                            "${host.ip}:${host.port} • ${host.source}",
                            color = palette.deckA,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp
                        )
                    }
                    Text("TAP TO CONNECT", color = palette.playGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Manual IP / Port / Token Entry
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = hostInput,
                onValueChange = { hostInput = it },
                label = { Text("Host IP (e.g. 192.168.1.42)") },
                singleLine = true,
                modifier = Modifier
                    .weight(2f)
                    .testTag("conn_host_input")
            )
            OutlinedTextField(
                value = portInput,
                onValueChange = { portInput = it.filter { ch -> ch.isDigit() } },
                label = { Text("Port") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .weight(1f)
                    .testTag("conn_port_input")
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(80, 8090, 8088).forEach { preset ->
                OutlinedButton(
                    onClick = { portInput = preset.toString() },
                    modifier = Modifier.sizeIn(minHeight = 48.dp)
                ) {
                    Text("Port $preset")
                }
            }
        }

        OutlinedTextField(
            value = tokenInput,
            onValueChange = { tokenInput = it },
            label = { Text("Optional Bearer Password (if enabled in Network Control)") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("conn_token_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    val p = portInput.toIntOrNull() ?: 80
                    onConnect(hostInput, p, tokenInput)
                },
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = 48.dp)
                    .testTag("conn_connect_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = palette.deckA, contentColor = palette.background)
            ) {
                Text("Connect", fontWeight = FontWeight.Bold)
            }
            if (connectionState is ConnectionState.Connected || connectionState is ConnectionState.Reconnecting) {
                OutlinedButton(
                    onClick = onDisconnect,
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("conn_disconnect_btn")
                ) {
                    Text("Disconnect")
                }
            }
        }

        // Quick setup reminder
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(palette.background)
                .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "VirtualDJ Setup (HTTP Network Control API)",
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
            Text(
                text = "1. Open VirtualDJ on Windows/Mac -> Config -> Extensions -> Effects -> Other -> install Network Control.\n" +
                    "2. Select Network Control in Master Auto-Start Effects and check its HTTP port (default 80 or 8090).\n" +
                    "3. Ensure phone and computer are on the same Wi-Fi network without client isolation.",
                color = palette.textSecondary,
                fontSize = 11.sp
            )
        }
    }
}
