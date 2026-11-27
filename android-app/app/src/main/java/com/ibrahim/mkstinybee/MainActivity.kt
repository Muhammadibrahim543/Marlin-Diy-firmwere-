package com.ibrahim.mkstinybee

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ibrahim.mkstinybee.data.ConnectionState
import com.ibrahim.mkstinybee.data.PrinterViewModel
import com.ibrahim.mkstinybee.ui.components.ClayButton
import com.ibrahim.mkstinybee.ui.components.ClayTone
import com.ibrahim.mkstinybee.ui.components.ClayWell
import com.ibrahim.mkstinybee.ui.components.StatusPill
import com.ibrahim.mkstinybee.ui.screens.ControlScreen
import com.ibrahim.mkstinybee.ui.screens.FilesScreen
import com.ibrahim.mkstinybee.ui.screens.HomeScreen
import com.ibrahim.mkstinybee.ui.screens.SettingsScreen
import com.ibrahim.mkstinybee.ui.screens.TuneConsoleScreen
import com.ibrahim.mkstinybee.ui.theme.LocalClay
import com.ibrahim.mkstinybee.ui.theme.TinyBeeClayTheme
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: PrinterViewModel = viewModel()
            val state by vm.state.collectAsState()
            TinyBeeClayTheme(darkMode = state.darkMode) {
                TinyBeeAppShell(vm = vm)
            }
        }
    }
}

private data class NavTab(val label: String, val icon: ImageVector)

@Composable
private fun TinyBeeAppShell(vm: PrinterViewModel) {
    val state by vm.state.collectAsState()
    val clay = LocalClay.current
    var tabIndex by remember { mutableIntStateOf(0) }
    var confirmEstop by remember { mutableStateOf(false) }
    val snackHost = remember { SnackbarHostState() }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (msg != null) {
            snackHost.showSnackbar(msg)
            vm.clearToast()
        }
    }

    val tabs = listOf(
        NavTab("Home", Icons.Rounded.Home),
        NavTab("Control", Icons.Rounded.OpenWith),
        NavTab("Files", Icons.Rounded.Folder),
        NavTab("Console", Icons.Rounded.Terminal),
        NavTab("Settings", Icons.Rounded.Settings)
    )

    Scaffold(
        containerColor = clay.backdrop,
        snackbarHost = {
            SnackbarHost(hostState = snackHost) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = clay.raised,
                    contentColor = clay.ink
                )
            }
        },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("MKS TinyBee", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = clay.ink)
                        Text("Marlin 2.1 · ${state.printerIp}", fontSize = 12.sp, color = clay.muted)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(onClick = vm::toggleDarkMode) {
                            Icon(
                                imageVector = if (state.darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = "Toggle theme",
                                tint = clay.ink2
                            )
                        }
                        ClayButton(
                            text = "E-Stop",
                            onClick = { confirmEstop = true },
                            tone = ClayTone.CRIMSON,
                            compact = true,
                            icon = Icons.Rounded.PowerSettingsNew
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))

                // Signature Sculpted Clay Status Bezel
                ClayWell(radius = 12.dp, padding = 8.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val (dotCol, label) = when (state.connection) {
                            ConnectionState.CONNECTED -> clay.sage to "Connected"
                            ConnectionState.CONNECTING -> clay.amber to "Connecting"
                            ConnectionState.ERROR -> clay.crimson to "Error"
                            ConnectionState.DISCONNECTED -> clay.muted to "Offline"
                        }
                        StatusPill(label = label, dotColor = dotCol)
                        Text(
                            text = String.format(Locale.US, "X %.1f  Y %.1f  Z %.2f", state.posX, state.posY, state.posZ),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = clay.ink
                        )
                    }
                }
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(clay.surface)
                    .border(1.dp, clay.hairline, RoundedCornerShape(18.dp))
                    .padding(6.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    tabs.forEachIndexed { idx, tab ->
                        val active = tabIndex == idx
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) clay.raised else clay.surface)
                                .clickable {
                                    tabIndex = idx
                                    if (idx == 2) vm.refreshSdFiles()
                                }
                                .padding(vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (active) clay.primary else clay.muted,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (active) clay.ink else clay.muted
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (tabIndex) {
                0 -> HomeScreen(state = state, vm = vm)
                1 -> ControlScreen(state = state, vm = vm)
                2 -> FilesScreen(state = state, vm = vm)
                3 -> TuneConsoleScreen(state = state, vm = vm)
                4 -> SettingsScreen(state = state, vm = vm)
            }
        }
    }

    if (confirmEstop) {
        AlertDialog(
            onDismissRequest = { confirmEstop = false },
            title = { Text("Emergency Stop (M112)") },
            text = { Text("Immediately halt all steppers and shut down heaters?") },
            confirmButton = {
                TextButton(onClick = { confirmEstop = false; vm.sendCommand("M112") }) {
                    Text("Trigger M112", color = clay.crimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmEstop = false }) { Text("Cancel") }
            }
        )
    }
}
