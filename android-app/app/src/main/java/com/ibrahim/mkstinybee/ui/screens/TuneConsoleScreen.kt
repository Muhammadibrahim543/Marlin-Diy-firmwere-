package com.ibrahim.mkstinybee.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ibrahim.mkstinybee.data.ConsoleEntry
import com.ibrahim.mkstinybee.data.PrinterUiState
import com.ibrahim.mkstinybee.data.PrinterViewModel
import com.ibrahim.mkstinybee.ui.components.ClayButton
import com.ibrahim.mkstinybee.ui.components.ClayCard
import com.ibrahim.mkstinybee.ui.components.ClayTextField
import com.ibrahim.mkstinybee.ui.components.ClayTone
import com.ibrahim.mkstinybee.ui.components.ClayWell
import com.ibrahim.mkstinybee.ui.components.SectionHeader
import com.ibrahim.mkstinybee.ui.components.SegmentedChip
import com.ibrahim.mkstinybee.ui.theme.LocalClay

@Composable
fun TuneConsoleScreen(
    state: PrinterUiState,
    vm: PrinterViewModel
) {
    val clay = LocalClay.current
    var showTuneSub by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ClayWell(radius = 12.dp, padding = 4.dp, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SegmentedChip(
                    label = "G-code Console",
                    selected = !showTuneSub,
                    onClick = { showTuneSub = false },
                    modifier = Modifier.weight(1f)
                )
                SegmentedChip(
                    label = "Tune & PID",
                    selected = showTuneSub,
                    onClick = { showTuneSub = true },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (!showTuneSub) {
            ConsolePanel(state, vm)
        } else {
            TunePanel(state, vm)
        }
    }
}

@Composable
private fun ConsolePanel(
    state: PrinterUiState,
    vm: PrinterViewModel
) {
    val clay = LocalClay.current
    var cmdInput by remember { mutableStateOf("") }
    val visibleLines = remember(state.consoleLines, state.hideTempSpam) {
        if (state.hideTempSpam) state.consoleLines.filter { it.kind != ConsoleEntry.Kind.TEMP }
        else state.consoleLines
    }
    val listState = rememberLazyListState()
    LaunchedEffect(visibleLines.size) {
        if (visibleLines.isNotEmpty()) {
            listState.animateScrollToItem(visibleLines.lastIndex)
        }
    }

    ClayCard(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(
            title = "G-code Terminal",
            icon = Icons.Rounded.Terminal,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Hide T:", fontSize = 12.sp, color = clay.ink2)
                    Switch(
                        checked = state.hideTempSpam,
                        onCheckedChange = vm::setHideTempSpam,
                        colors = SwitchDefaults.colors(checkedTrackColor = clay.primary)
                    )
                    ClayButton(text = "Clear", onClick = vm::clearConsole, compact = true)
                }
            }
        )
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("M115", "M503", "M119", "M851", "M420 V", "M900", "M413", "M105").forEach { quick ->
                ClayButton(text = quick, onClick = { vm.sendCommand(quick) }, compact = true)
            }
        }

        Spacer(Modifier.height(10.dp))
        ClayWell(radius = 12.dp, padding = 10.dp, modifier = Modifier.fillMaxWidth().height(340.dp)) {
            LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                items(visibleLines) { entry ->
                    val col = when (entry.kind) {
                        ConsoleEntry.Kind.TX -> clay.primary
                        ConsoleEntry.Kind.ERR -> clay.crimson
                        ConsoleEntry.Kind.TEMP -> clay.muted
                        ConsoleEntry.Kind.NORMAL -> clay.ink
                    }
                    Text(
                        text = entry.text,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = col,
                        fontWeight = if (entry.kind == ConsoleEntry.Kind.TX) FontWeight.Medium else FontWeight.Normal
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ClayTextField(
                value = cmdInput,
                onValueChange = { cmdInput = it },
                placeholder = "Enter G-code or [ESP420]",
                monospace = true,
                modifier = Modifier.weight(1f)
            )
            ClayButton(
                text = "Send",
                onClick = {
                    if (cmdInput.isNotBlank()) {
                        vm.sendCommand(cmdInput)
                        cmdInput = ""
                    }
                },
                tone = ClayTone.PRIMARY
            )
        }
    }
}

@Composable
private fun TunePanel(
    state: PrinterUiState,
    vm: PrinterViewModel
) {
    val clay = LocalClay.current
    var laK by remember(state.linearAdvanceK) { mutableStateOf(state.linearAdvanceK) }
    var m204p by remember { mutableStateOf("800") }
    var m204r by remember { mutableStateOf("1000") }
    var m204t by remember { mutableStateOf("1200") }
    var hp by remember { mutableStateOf("28.50") }
    var hi by remember { mutableStateOf("2.40") }
    var hd by remember { mutableStateOf("85.00") }
    var bp by remember { mutableStateOf("30.64") }
    var bi by remember { mutableStateOf("2.77") }
    var bd by remember { mutableStateOf("225.95") }

    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ClayCard {
            SectionHeader(title = "Linear Advance & PLR", icon = Icons.Rounded.Tune)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("M900 K", fontSize = 12.5.sp, color = clay.ink2, modifier = Modifier.width(56.dp))
                ClayTextField(
                    value = laK,
                    onValueChange = { laK = it },
                    monospace = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                ClayButton(text = "Apply", onClick = { vm.sendCommand("M900 K$laK") }, tone = ClayTone.PRIMARY, compact = true)
                ClayButton(text = "Save", onClick = { vm.sendCommand("M500") }, tone = ClayTone.SAGE, compact = true)
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClayButton(text = "PLR On (M413 S1)", onClick = { vm.sendCommand("M413 S1") }, tone = ClayTone.SAGE, compact = true, modifier = Modifier.weight(1f))
                ClayButton(text = "PLR Off (M413 S0)", onClick = { vm.sendCommand("M413 S0") }, compact = true, modifier = Modifier.weight(1f))
            }
        }

        ClayCard {
            SectionHeader(title = "Acceleration (M204)", icon = Icons.Rounded.Speed)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClayTextField(value = m204p, onValueChange = { m204p = it }, placeholder = "Print", monospace = true, modifier = Modifier.weight(1f))
                ClayTextField(value = m204r, onValueChange = { m204r = it }, placeholder = "Retract", monospace = true, modifier = Modifier.weight(1f))
                ClayTextField(value = m204t, onValueChange = { m204t = it }, placeholder = "Travel", monospace = true, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClayButton(
                    text = "Set M204",
                    onClick = { vm.sendCommand("M204 P$m204p R$m204r T$m204t") },
                    tone = ClayTone.PRIMARY,
                    compact = true,
                    modifier = Modifier.weight(1f)
                )
                ClayButton(text = "Save M500", onClick = { vm.sendCommand("M500") }, tone = ClayTone.SAGE, compact = true, modifier = Modifier.weight(1f))
            }
        }

        ClayCard {
            SectionHeader(title = "PID Tuning", icon = Icons.Rounded.Tune)
            Spacer(Modifier.height(8.dp))
            Text("Hotend M301 (P / I / D)", fontSize = 12.sp, color = clay.ink2)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ClayTextField(value = hp, onValueChange = { hp = it }, monospace = true, modifier = Modifier.weight(1f))
                ClayTextField(value = hi, onValueChange = { hi = it }, monospace = true, modifier = Modifier.weight(1f))
                ClayTextField(value = hd, onValueChange = { hd = it }, monospace = true, modifier = Modifier.weight(1f))
                ClayButton(text = "Set", onClick = { vm.sendCommand("M301 P$hp I$hi D$hd") }, tone = ClayTone.PRIMARY, compact = true)
            }
            Spacer(Modifier.height(10.dp))
            Text("Bed M304 (P / I / D)", fontSize = 12.sp, color = clay.ink2)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ClayTextField(value = bp, onValueChange = { bp = it }, monospace = true, modifier = Modifier.weight(1f))
                ClayTextField(value = bi, onValueChange = { bi = it }, monospace = true, modifier = Modifier.weight(1f))
                ClayTextField(value = bd, onValueChange = { bd = it }, monospace = true, modifier = Modifier.weight(1f))
                ClayButton(text = "Set", onClick = { vm.sendCommand("M304 P$bp I$bi D$bd") }, tone = ClayTone.PRIMARY, compact = true)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClayButton(text = "Autotune E0 205°C", onClick = { vm.sendCommand("M303 E0 S205 C5 U1") }, compact = true, modifier = Modifier.weight(1f))
                ClayButton(text = "Autotune Bed 60°C", onClick = { vm.sendCommand("M303 E-1 S60 C5 U1") }, compact = true, modifier = Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}
