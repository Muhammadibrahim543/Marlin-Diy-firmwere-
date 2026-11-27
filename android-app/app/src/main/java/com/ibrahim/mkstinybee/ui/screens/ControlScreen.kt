package com.ibrahim.mkstinybee.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ibrahim.mkstinybee.data.PrinterUiState
import com.ibrahim.mkstinybee.data.PrinterViewModel
import com.ibrahim.mkstinybee.ui.components.BedMeshHeatmap
import com.ibrahim.mkstinybee.ui.components.ClayButton
import com.ibrahim.mkstinybee.ui.components.ClayCard
import com.ibrahim.mkstinybee.ui.components.ClayTextField
import com.ibrahim.mkstinybee.ui.components.ClayTone
import com.ibrahim.mkstinybee.ui.components.SectionHeader
import com.ibrahim.mkstinybee.ui.components.SegmentedChip
import com.ibrahim.mkstinybee.ui.theme.LocalClay
import java.util.Locale

@Composable
fun ControlScreen(
    state: PrinterUiState,
    vm: PrinterViewModel
) {
    val clay = LocalClay.current
    var stepMm by remember { mutableFloatStateOf(10f) }
    var extLen by remember { mutableStateOf("10") }
    var extSpd by remember { mutableStateOf("180") }
    var hoX by remember(state.homeOffsetX) { mutableStateOf(state.homeOffsetX) }
    var hoY by remember(state.homeOffsetY) { mutableStateOf(state.homeOffsetY) }
    var poX by remember(state.probeOffsetX) { mutableStateOf(state.probeOffsetX) }
    var poY by remember(state.probeOffsetY) { mutableStateOf(state.probeOffsetY) }
    var poZ by remember(state.probeOffsetZ) { mutableStateOf(state.probeOffsetZ) }
    var confirmG29 by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Motion & Homing
        ClayCard {
            SectionHeader(
                title = "Motion & Homing",
                icon = Icons.Rounded.OpenWith
            )
            Spacer(Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0.1f, 1f, 10f, 50f).forEach { s ->
                    val label = if (s < 1f) "0.1" else s.toInt().toString()
                    SegmentedChip(
                        label = "$label mm",
                        selected = stepMm == s,
                        onClick = { stepMm = s },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Spacer(Modifier.weight(1f))
                ClayButton(text = "Y+", onClick = { vm.jog("Y", stepMm) }, modifier = Modifier.weight(1f))
                Spacer(Modifier.weight(1f))
                ClayButton(text = "Z+", onClick = { vm.jog("Z", stepMm) }, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClayButton(text = "X-", onClick = { vm.jog("X", -stepMm) }, modifier = Modifier.weight(1f))
                ClayButton(text = "XY", onClick = { vm.sendCommand("G28 X Y") }, tone = ClayTone.PRIMARY, modifier = Modifier.weight(1f))
                ClayButton(text = "X+", onClick = { vm.jog("X", stepMm) }, modifier = Modifier.weight(1f))
                ClayButton(text = "Z-", onClick = { vm.jog("Z", -stepMm) }, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Spacer(Modifier.weight(1f))
                ClayButton(text = "Y-", onClick = { vm.jog("Y", -stepMm) }, modifier = Modifier.weight(1f))
                Spacer(Modifier.weight(1f))
                ClayButton(text = "M114", onClick = { vm.sendCommand("M114") }, modifier = Modifier.weight(1f))
            }

            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClayButton(text = "Home X", onClick = { vm.sendCommand("G28 X") }, compact = true, modifier = Modifier.weight(1f))
                ClayButton(text = "Home Y", onClick = { vm.sendCommand("G28 Y") }, compact = true, modifier = Modifier.weight(1f))
                ClayButton(text = "Home Z", onClick = { vm.sendCommand("G28 Z") }, compact = true, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClayButton(text = "Home All (G28)", onClick = { vm.sendCommand("G28") }, tone = ClayTone.PRIMARY, compact = true, modifier = Modifier.weight(1f))
                ClayButton(text = "Motors Off (M84)", onClick = { vm.sendCommand("M84") }, tone = ClayTone.CRIMSON, compact = true, modifier = Modifier.weight(1f))
            }
        }

        // Extruder & Babystep Z
        ClayCard {
            SectionHeader(title = "Extruder & Live Z", icon = Icons.Rounded.Tune)
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Length (mm)", fontSize = 12.sp, color = clay.ink2)
                    Spacer(Modifier.height(4.dp))
                    ClayTextField(
                        value = extLen,
                        onValueChange = { extLen = it },
                        monospace = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Speed (mm/min)", fontSize = 12.sp, color = clay.ink2)
                    Spacer(Modifier.height(4.dp))
                    ClayTextField(
                        value = extSpd,
                        onValueChange = { extSpd = it },
                        monospace = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClayButton(
                    text = "Extrude",
                    onClick = { vm.extrude(extLen.toFloatOrNull() ?: 10f, extSpd.toIntOrNull() ?: 180) },
                    tone = ClayTone.PRIMARY,
                    compact = true,
                    modifier = Modifier.weight(1f)
                )
                ClayButton(
                    text = "Retract",
                    onClick = { vm.extrude(-(extLen.toFloatOrNull() ?: 10f), extSpd.toIntOrNull() ?: 180) },
                    compact = true,
                    modifier = Modifier.weight(1f)
                )
                ClayButton(text = "M701", onClick = { vm.sendCommand("M701") }, compact = true)
                ClayButton(text = "M702", onClick = { vm.sendCommand("M702") }, compact = true)
            }

            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Babystep Z (M290)", fontSize = 13.sp, color = clay.ink)
                Text(
                    String.format(Locale.US, "Total %+.2f mm", state.babystepTotal),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = clay.primary
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ClayButton(text = "-0.05", onClick = { vm.babystep(-0.05f) }, compact = true, modifier = Modifier.weight(1f))
                ClayButton(text = "-0.01", onClick = { vm.babystep(-0.01f) }, compact = true, modifier = Modifier.weight(1f))
                ClayButton(text = "+0.01", onClick = { vm.babystep(0.01f) }, compact = true, modifier = Modifier.weight(1f))
                ClayButton(text = "+0.05", onClick = { vm.babystep(0.05f) }, compact = true, modifier = Modifier.weight(1f))
                ClayButton(text = "Save", onClick = { vm.sendCommand("M500") }, tone = ClayTone.SAGE, compact = true)
            }
        }

        // BLTouch & Bed Mesh 4x4
        ClayCard {
            SectionHeader(
                title = "4×4 Bed Mesh & BLTouch",
                icon = Icons.Rounded.Layers,
                trailing = {
                    ClayButton(text = "M420 V", onClick = { vm.sendCommand("M420 V") }, compact = true)
                }
            )
            Spacer(Modifier.height(10.dp))
            BedMeshHeatmap(mesh = state.mesh)
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClayButton(text = "Run 4×4 G29", onClick = { confirmG29 = true }, tone = ClayTone.PRIMARY, compact = true, modifier = Modifier.weight(1f))
                ClayButton(text = "Mesh On", onClick = { vm.sendCommand("M420 S1") }, tone = ClayTone.SAGE, compact = true)
                ClayButton(text = "Mesh Off", onClick = { vm.sendCommand("M420 S0") }, compact = true)
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ClayButton(text = "Deploy", onClick = { vm.sendCommand("M280 P0 S10") }, compact = true, modifier = Modifier.weight(1f))
                ClayButton(text = "Stow", onClick = { vm.sendCommand("M280 P0 S90") }, compact = true, modifier = Modifier.weight(1f))
                ClayButton(text = "Test", onClick = { vm.sendCommand("M280 P0 S120") }, compact = true, modifier = Modifier.weight(1f))
                ClayButton(text = "Reset", onClick = { vm.sendCommand("M280 P0 S160") }, compact = true, modifier = Modifier.weight(1f))
            }

            Spacer(Modifier.height(12.dp))
            Text("Home Offset M206 (X / Y)", fontSize = 12.sp, color = clay.ink2)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClayTextField(value = hoX, onValueChange = { hoX = it }, modifier = Modifier.weight(1f), monospace = true)
                ClayTextField(value = hoY, onValueChange = { hoY = it }, modifier = Modifier.weight(1f), monospace = true)
                ClayButton(text = "Set", onClick = { vm.sendCommand("M206 X$hoX Y$hoY") }, tone = ClayTone.PRIMARY, compact = true)
            }

            Spacer(Modifier.height(10.dp))
            Text("Probe Offset M851 (X / Y / Z)", fontSize = 12.sp, color = clay.ink2)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ClayTextField(value = poX, onValueChange = { poX = it }, modifier = Modifier.weight(1f), monospace = true)
                ClayTextField(value = poY, onValueChange = { poY = it }, modifier = Modifier.weight(1f), monospace = true)
                ClayTextField(value = poZ, onValueChange = { poZ = it }, modifier = Modifier.weight(1f), monospace = true)
                ClayButton(text = "Set", onClick = { vm.sendCommand("M851 X$poX Y$poY Z$poZ") }, tone = ClayTone.PRIMARY, compact = true)
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClayButton(text = "Read M503", onClick = { vm.sendCommand("M503") }, compact = true, modifier = Modifier.weight(1f))
                ClayButton(text = "Save EEPROM M500", onClick = { vm.sendCommand("M500") }, tone = ClayTone.SAGE, compact = true, modifier = Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    if (confirmG29) {
        AlertDialog(
            onDismissRequest = { confirmG29 = false },
            title = { Text("Run 4×4 BLTouch probe") },
            text = { Text("Home all axes (G28) and run 4×4 bilinear bed leveling (G29)?") },
            confirmButton = {
                TextButton(onClick = { confirmG29 = false; vm.sendCommand("G28;G29;M420 V") }) { Text("Start") }
            },
            dismissButton = {
                TextButton(onClick = { confirmG29 = false }) { Text("Cancel") }
            }
        )
    }
}
