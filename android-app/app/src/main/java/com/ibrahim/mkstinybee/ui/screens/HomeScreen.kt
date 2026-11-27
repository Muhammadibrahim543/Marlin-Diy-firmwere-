package com.ibrahim.mkstinybee.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ibrahim.mkstinybee.data.PrinterUiState
import com.ibrahim.mkstinybee.data.PrinterViewModel
import com.ibrahim.mkstinybee.ui.components.ClayButton
import com.ibrahim.mkstinybee.ui.components.ClayCard
import com.ibrahim.mkstinybee.ui.components.ClayTextField
import com.ibrahim.mkstinybee.ui.components.ClayTone
import com.ibrahim.mkstinybee.ui.components.ClayWell
import com.ibrahim.mkstinybee.ui.components.SectionHeader
import com.ibrahim.mkstinybee.ui.components.ThermalCurveCanvas
import com.ibrahim.mkstinybee.ui.theme.LocalClay
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    state: PrinterUiState,
    vm: PrinterViewModel
) {
    val clay = LocalClay.current
    var hotInput by remember { mutableStateOf("205") }
    var bedInput by remember { mutableStateOf("60") }
    var speedSlider by remember(state.speedPct) { mutableFloatStateOf(state.speedPct.toFloat()) }
    var flowSlider by remember(state.flowPct) { mutableFloatStateOf(state.flowPct.toFloat()) }
    var fanSlider by remember(state.fanPct) { mutableFloatStateOf(state.fanPct.toFloat()) }
    var confirmAbort by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Quick safety actions
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ClayButton(
                text = "Quick Stop (M410)",
                onClick = { vm.sendCommand("M410") },
                modifier = Modifier.weight(1f),
                compact = true
            )
            ClayButton(
                text = "Refresh Status",
                onClick = { vm.sendCommand("M105;M114;M27;M31;M73") },
                modifier = Modifier.weight(1f),
                compact = true
            )
        }

        // Thermal Card
        ClayCard {
            SectionHeader(
                title = "Thermal & Cooling",
                icon = Icons.Rounded.Thermostat,
                trailing = {
                    ClayButton(text = "M105", onClick = { vm.sendCommand("M105") }, compact = true)
                }
            )
            Spacer(Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ClayWell(modifier = Modifier.weight(1f), radius = 14.dp, padding = 10.dp) {
                    Column {
                        Text("Hotend", fontSize = 12.sp, color = clay.ink2)
                        Text(
                            text = String.format(Locale.US, "%.1f °C", state.hotendCur),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp,
                            color = clay.primary
                        )
                        Text("Target ${state.hotendTgt.toInt()} °C", fontFamily = FontFamily.Monospace, fontSize = 11.5.sp, color = clay.muted)
                    }
                }
                ClayWell(modifier = Modifier.weight(1f), radius = 14.dp, padding = 10.dp) {
                    Column {
                        Text("Bed", fontSize = 12.sp, color = clay.ink2)
                        Text(
                            text = String.format(Locale.US, "%.1f °C", state.bedCur),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp,
                            color = clay.bedBlue
                        )
                        Text("Target ${state.bedTgt.toInt()} °C", fontFamily = FontFamily.Monospace, fontSize = 11.5.sp, color = clay.muted)
                    }
                }
                ClayWell(modifier = Modifier.weight(0.8f), radius = 14.dp, padding = 10.dp) {
                    Column {
                        Text("Fan", fontSize = 12.sp, color = clay.ink2)
                        Text(
                            text = "${state.fanPct}%",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp,
                            color = clay.sage
                        )
                        Text("PWM ${(state.fanPct * 255) / 100}", fontFamily = FontFamily.Monospace, fontSize = 11.5.sp, color = clay.muted)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClayButton(text = "Cool", onClick = { vm.preheat(0, 0) }, compact = true, modifier = Modifier.weight(1f))
                ClayButton(text = "PLA", onClick = { hotInput = "205"; bedInput = "60"; vm.preheat(205, 60) }, compact = true, modifier = Modifier.weight(1f))
                ClayButton(text = "PETG", onClick = { hotInput = "235"; bedInput = "75"; vm.preheat(235, 75) }, compact = true, modifier = Modifier.weight(1f))
                ClayButton(text = "ABS", onClick = { hotInput = "245"; bedInput = "95"; vm.preheat(245, 95) }, compact = true, modifier = Modifier.weight(1f))
            }

            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Hotend", fontSize = 12.5.sp, color = clay.ink2, modifier = Modifier.width(52.dp))
                ClayTextField(
                    value = hotInput,
                    onValueChange = { hotInput = it },
                    modifier = Modifier.weight(1f),
                    monospace = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                ClayButton(
                    text = "Set",
                    onClick = { vm.sendCommand("M104 S${hotInput.toIntOrNull() ?: 0}") },
                    tone = ClayTone.PRIMARY,
                    compact = true
                )
                ClayButton(text = "Off", onClick = { vm.sendCommand("M104 S0") }, compact = true)
            }

            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Bed", fontSize = 12.5.sp, color = clay.ink2, modifier = Modifier.width(52.dp))
                ClayTextField(
                    value = bedInput,
                    onValueChange = { bedInput = it },
                    modifier = Modifier.weight(1f),
                    monospace = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                ClayButton(
                    text = "Set",
                    onClick = { vm.sendCommand("M140 S${bedInput.toIntOrNull() ?: 0}") },
                    tone = ClayTone.PRIMARY,
                    compact = true
                )
                ClayButton(text = "Off", onClick = { vm.sendCommand("M140 S0") }, compact = true)
            }

            Spacer(Modifier.height(12.dp))
            ThermalCurveCanvas(history = state.tempHistory)
        }

        // Print Status & Overrides
        ClayCard {
            SectionHeader(
                title = "Print Status & Overrides",
                icon = Icons.Rounded.PlayArrow,
                trailing = {
                    Text(
                        text = if (state.isPrinting) "Printing" else "Idle",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (state.isPrinting) clay.sage else clay.muted
                    )
                }
            )
            Spacer(Modifier.height(10.dp))

            Text(
                text = if (state.isPrinting && state.activeFile.isNotEmpty()) state.activeFile else if (state.isPrinting) "SD Print Running" else "No active SD print",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = clay.ink
            )
            Spacer(Modifier.height(8.dp))

            // Single-hue terracotta clay progress bar
            val pct = (state.printPercent / 100f).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(clay.well)
                    .border(1.dp, clay.hairline, RoundedCornerShape(99.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(pct)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(99.dp))
                        .background(clay.primary)
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(String.format(Locale.US, "%.1f%%", state.printPercent), fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = clay.ink)
                Text("Elapsed ${state.elapsedTime} · Left ${state.remainingTime}", fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = clay.ink2)
            }

            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClayButton(text = "Resume", onClick = { vm.sendCommand("M24") }, tone = ClayTone.SAGE, compact = true, modifier = Modifier.weight(1f))
                ClayButton(text = "Pause", onClick = { vm.sendCommand("M25") }, compact = true, modifier = Modifier.weight(1f))
                ClayButton(text = "Abort", onClick = { confirmAbort = true }, tone = ClayTone.CRIMSON, compact = true, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClayButton(text = "Resume PLR (M1000)", onClick = { vm.sendCommand("M1000") }, compact = true, modifier = Modifier.weight(1f))
                ClayButton(text = "Clear PLR", onClick = { vm.sendCommand("M1000 C") }, compact = true, modifier = Modifier.weight(1f))
            }

            Spacer(Modifier.height(12.dp))
            OverrideSlider("Speed", speedSlider, 25f..200f, "%") { speedSlider = it }
            OverrideSlider("Flow", flowSlider, 50f..150f, "%") { flowSlider = it }
            OverrideSlider("Fan", fanSlider, 0f..100f, "%") { fanSlider = it }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClayButton(text = "Apply Speed", onClick = { vm.setSpeedPct(speedSlider.roundToInt()) }, compact = true, modifier = Modifier.weight(1f))
                ClayButton(text = "Apply Flow", onClick = { vm.setFlowPct(flowSlider.roundToInt()) }, compact = true, modifier = Modifier.weight(1f))
                ClayButton(text = "Apply Fan", onClick = { vm.setFanPct(fanSlider.roundToInt()) }, compact = true, modifier = Modifier.weight(1f))
            }
        }

        // Power & Energy Monitor (24V 10A: Heaters + Motors + Fans + Board + AC Wall)
        ClayCard {
            val psuPct = ((state.liveWatts / state.psuMaxW.coerceAtLeast(1)) * 100f).coerceIn(0f, 125f)
            val amps = state.liveWatts / 24f
            val costBdt = (state.sessionWh / 1000f) * state.tariffBdt
            val statusColor = when {
                psuPct >= 92f -> clay.crimson
                psuPct >= 80f -> clay.amber
                else -> clay.sage
            }
            val statusText = when {
                psuPct >= 92f -> "Near PSU limit"
                psuPct >= 80f -> "High load"
                else -> "Safe headroom"
            }

            SectionHeader(
                title = "Power & Energy (24V 10A)",
                icon = Icons.Rounded.Bolt,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(statusText, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = statusColor)
                        ClayButton(text = "Reset", onClick = vm::resetPowerSession, compact = true)
                    }
                }
            )
            Spacer(Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ClayWell(modifier = Modifier.weight(1f), radius = 14.dp, padding = 10.dp) {
                    Column {
                        Text("Estimated draw", fontSize = 12.sp, color = clay.ink2)
                        Text("${state.liveWatts.roundToInt()} W", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = clay.ink)
                        Text(String.format(Locale.US, "%.2f A · Wall ~%d W", amps, state.liveWallWatts.roundToInt()), fontFamily = FontFamily.Monospace, fontSize = 11.5.sp, color = clay.muted)
                    }
                }
                ClayWell(modifier = Modifier.weight(1f), radius = 14.dp, padding = 10.dp) {
                    Column {
                        Text("Heaters (PID)", fontSize = 12.sp, color = clay.ink2)
                        Text("${state.liveHotW.roundToInt()} + ${state.liveBedW.roundToInt()} W", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = clay.primary)
                        Text("@ ${state.hotendPwmPct}% · B@ ${state.bedPwmPct}%", fontFamily = FontFamily.Monospace, fontSize = 11.5.sp, color = clay.muted)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ClayWell(modifier = Modifier.weight(1f), radius = 14.dp, padding = 10.dp) {
                    Column {
                        Text("Motors & fans", fontSize = 12.sp, color = clay.ink2)
                        val auxTotal = state.liveMotorW + state.liveFanW + state.logicBoardW
                        Text(String.format(Locale.US, "%.1f W", auxTotal), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = clay.ink)
                        val fanNote = if (state.hotendAutoFanOn) " (E0)" else ""
                        Text(
                            String.format(Locale.US, "%s %dW · Fan %.1fW%s", state.motorPowerState, state.liveMotorW.roundToInt(), state.liveFanW, fanNote),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = clay.muted
                        )
                    }
                }
                ClayWell(modifier = Modifier.weight(1f), radius = 14.dp, padding = 10.dp) {
                    Column {
                        Text("Session (AC)", fontSize = 12.sp, color = clay.ink2)
                        Text(String.format(Locale.US, "%.1f Wh", state.sessionWh), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = clay.ink)
                        Text(String.format(Locale.US, "%.2f BDT · Peak %d W", costBdt, state.peakWatts.roundToInt()), fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = clay.muted)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(clay.well)
                    .border(1.dp, clay.hairline, RoundedCornerShape(99.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((psuPct / 100f).coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(99.dp))
                        .background(statusColor)
                )
            }
            Spacer(Modifier.height(4.dp))
            Text("${state.liveWatts.roundToInt()} / ${state.psuMaxW} W DC (80% continuous safe = ${(state.psuMaxW * 0.8f).roundToInt()} W)", fontFamily = FontFamily.Monospace, fontSize = 11.5.sp, color = clay.muted)
        }
        Spacer(Modifier.height(8.dp))
    }

    if (confirmAbort) {
        AlertDialog(
            onDismissRequest = { confirmAbort = false },
            title = { Text("Abort SD print") },
            text = { Text("Pause and cancel the active print and turn off hotend and bed heaters?") },
            confirmButton = {
                TextButton(onClick = {
                    confirmAbort = false
                    vm.sendCommand("M25;M26;M104 S0;M140 S0;M107;M84")
                }) { Text("Abort", color = clay.crimson) }
            },
            dismissButton = {
                TextButton(onClick = { confirmAbort = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun OverrideSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    suffix: String,
    onChange: (Float) -> Unit
) {
    val clay = LocalClay.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 12.5.sp, color = clay.ink2, modifier = Modifier.width(46.dp))
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = clay.primary,
                activeTrackColor = clay.primary,
                inactiveTrackColor = clay.well
            ),
            modifier = Modifier.weight(1f)
        )
        Text("${value.roundToInt()}$suffix", fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = clay.ink, modifier = Modifier.width(46.dp))
    }
}
