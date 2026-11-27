package com.ibrahim.mkstinybee.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ibrahim.mkstinybee.data.PrinterUiState
import com.ibrahim.mkstinybee.data.PrinterViewModel
import com.ibrahim.mkstinybee.ui.components.ClayButton
import com.ibrahim.mkstinybee.ui.components.ClayCard
import com.ibrahim.mkstinybee.ui.components.ClayTextField
import com.ibrahim.mkstinybee.ui.components.ClayTone
import com.ibrahim.mkstinybee.ui.components.SectionHeader
import com.ibrahim.mkstinybee.ui.theme.LocalClay

@Composable
fun SettingsScreen(
    state: PrinterUiState,
    vm: PrinterViewModel
) {
    val clay = LocalClay.current
    var ipInput by remember(state.printerIp) { mutableStateOf(state.printerIp) }
    var darkInput by remember(state.darkMode) { mutableStateOf(state.darkMode) }
    var reconnInput by remember(state.autoReconnect) { mutableStateOf(state.autoReconnect) }
    var psuInput by remember(state.psuMaxW) { mutableStateOf(state.psuMaxW.toString()) }
    var hotInput by remember(state.hotendMaxW) { mutableStateOf(state.hotendMaxW.toString()) }
    var bedInput by remember(state.bedMaxW) { mutableStateOf(state.bedMaxW.toString()) }
    var motMoveInput by remember(state.motorsMoveW) { mutableStateOf(state.motorsMoveW.toString()) }
    var motHoldInput by remember(state.motorsHoldW) { mutableStateOf(state.motorsHoldW.toString()) }
    var partFanInput by remember(state.partFanMaxW) { mutableStateOf(state.partFanMaxW.toString()) }
    var hotFanInput by remember(state.hotendFanMaxW) { mutableStateOf(state.hotendFanMaxW.toString()) }
    var baseInput by remember(state.logicBoardW) { mutableStateOf(state.logicBoardW.toString()) }
    var effInput by remember(state.psuEfficiencyPct) { mutableStateOf(state.psuEfficiencyPct.toString()) }
    var tariffInput by remember(state.tariffBdt) { mutableStateOf(state.tariffBdt.toString()) }
    var confirmRestart by remember { mutableStateOf(false) }

    val fwPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            vm.uploadFirmwareUri(uri)
        }
    }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ClayCard {
            SectionHeader(title = "Printer Connection", icon = Icons.Rounded.Settings)
            Spacer(Modifier.height(10.dp))
            Text("Printer IP Address (HTTP :80 & WebSocket :81)", fontSize = 12.5.sp, color = clay.ink2)
            Spacer(Modifier.height(6.dp))
            ClayTextField(
                value = ipInput,
                onValueChange = { ipInput = it },
                placeholder = "192.168.0.101",
                monospace = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
            )

            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Dark Clay Theme", fontSize = 14.sp, color = clay.ink)
                    Text("Switch between warm putty and espresso clay", fontSize = 12.sp, color = clay.muted)
                }
                Switch(
                    checked = darkInput,
                    onCheckedChange = { darkInput = it; vm.toggleDarkMode() },
                    colors = SwitchDefaults.colors(checkedTrackColor = clay.primary)
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Auto Reconnect", fontSize = 14.sp, color = clay.ink)
                    Text("Retry WebSocket connection if printer disconnects", fontSize = 12.sp, color = clay.muted)
                }
                Switch(
                    checked = reconnInput,
                    onCheckedChange = { reconnInput = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = clay.primary)
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClayButton(
                    text = "Save & Reconnect",
                    onClick = { vm.updateSettings(ipInput, darkInput, reconnInput) },
                    tone = ClayTone.PRIMARY,
                    modifier = Modifier.weight(1f)
                )
                ClayButton(
                    text = "Ping WebSocket",
                    onClick = vm::connect
                )
            }
        }

        ClayCard {
            SectionHeader(title = "Power & Wattage Calibration", icon = Icons.Rounded.Bolt)
            Spacer(Modifier.height(8.dp))
            Text("MK2B 220mm on 24V = 144W nominal; 24V 10A PSU = 240W max", fontSize = 12.sp, color = clay.muted)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("PSU (W)", fontSize = 11.5.sp, color = clay.ink2)
                    ClayTextField(value = psuInput, onValueChange = { psuInput = it }, monospace = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
                Column(Modifier.weight(1f)) {
                    Text("Hotend (W)", fontSize = 11.5.sp, color = clay.ink2)
                    ClayTextField(value = hotInput, onValueChange = { hotInput = it }, monospace = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
                Column(Modifier.weight(1f)) {
                    Text("Bed (W)", fontSize = 11.5.sp, color = clay.ink2)
                    ClayTextField(value = bedInput, onValueChange = { bedInput = it }, monospace = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Mot Move (W)", fontSize = 11.5.sp, color = clay.ink2)
                    ClayTextField(value = motMoveInput, onValueChange = { motMoveInput = it }, monospace = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
                Column(Modifier.weight(1f)) {
                    Text("Mot Hold (W)", fontSize = 11.5.sp, color = clay.ink2)
                    ClayTextField(value = motHoldInput, onValueChange = { motHoldInput = it }, monospace = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
                Column(Modifier.weight(1f)) {
                    Text("Part Fan (W)", fontSize = 11.5.sp, color = clay.ink2)
                    ClayTextField(value = partFanInput, onValueChange = { partFanInput = it }, monospace = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Hotend Fan", fontSize = 11.5.sp, color = clay.ink2)
                    ClayTextField(value = hotFanInput, onValueChange = { hotFanInput = it }, monospace = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
                Column(Modifier.weight(1f)) {
                    Text("Board (W)", fontSize = 11.5.sp, color = clay.ink2)
                    ClayTextField(value = baseInput, onValueChange = { baseInput = it }, monospace = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
                Column(Modifier.weight(1f)) {
                    Text("PSU Eff (%)", fontSize = 11.5.sp, color = clay.ink2)
                    ClayTextField(value = effInput, onValueChange = { effInput = it }, monospace = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text("Tariff (BDT/kWh)", fontSize = 11.5.sp, color = clay.ink2)
                    ClayTextField(value = tariffInput, onValueChange = { tariffInput = it }, monospace = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
                ClayButton(
                    text = "Save Calibration",
                    onClick = {
                        vm.updatePowerConfig(
                            psuInput.toIntOrNull() ?: 240,
                            hotInput.toIntOrNull() ?: 40,
                            bedInput.toIntOrNull() ?: 144,
                            motMoveInput.toIntOrNull() ?: 24,
                            motHoldInput.toIntOrNull() ?: 11,
                            partFanInput.toFloatOrNull() ?: 3.0f,
                            hotFanInput.toFloatOrNull() ?: 2.4f,
                            baseInput.toFloatOrNull() ?: 5.5f,
                            effInput.toIntOrNull() ?: 85,
                            tariffInput.toFloatOrNull() ?: 8.5f
                        )
                    },
                    tone = ClayTone.PRIMARY
                )
            }
        }

        ClayCard {
            SectionHeader(title = "ESP3D & Board System", icon = Icons.Rounded.Memory)
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClayButton(
                    text = "System Info [ESP420]",
                    onClick = { vm.sendCommand("[ESP420]") },
                    modifier = Modifier.weight(1f)
                )
                ClayButton(
                    text = "Restart Board",
                    onClick = { confirmRestart = true },
                    tone = ClayTone.CRIMSON
                )
            }
        }

        ClayCard {
            SectionHeader(title = "Firmware OTA Update", icon = Icons.Rounded.SystemUpdate)
            Spacer(Modifier.height(8.dp))
            Text(
                "Select a compiled Marlin firmware.bin file to flash your MKS TinyBee over WiFi.",
                fontSize = 12.5.sp,
                color = clay.muted
            )
            Spacer(Modifier.height(10.dp))
            ClayButton(
                text = if (state.uploadProgress.active) "Flashing ${state.uploadProgress.filename}..." else "Select firmware.bin",
                onClick = { fwPicker.launch(arrayOf("*/*")) },
                enabled = !state.uploadProgress.active,
                tone = ClayTone.PRIMARY,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(10.dp))
    }

    if (confirmRestart) {
        AlertDialog(
            onDismissRequest = { confirmRestart = false },
            title = { Text("Restart printer board") },
            text = { Text("Send [ESP444]RESTART to reboot the MKS TinyBee ESP32?") },
            confirmButton = {
                TextButton(onClick = { confirmRestart = false; vm.sendCommand("[ESP444]RESTART") }) {
                    Text("Restart", color = clay.crimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRestart = false }) { Text("Cancel") }
            }
        )
    }
}
