package com.ibrahim.mkstinybee.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ibrahim.mkstinybee.data.FileSortMode
import com.ibrahim.mkstinybee.data.PrinterUiState
import com.ibrahim.mkstinybee.data.PrinterViewModel
import com.ibrahim.mkstinybee.data.SdFileItem
import com.ibrahim.mkstinybee.ui.components.ClayButton
import com.ibrahim.mkstinybee.ui.components.ClayCard
import com.ibrahim.mkstinybee.ui.components.ClayTextField
import com.ibrahim.mkstinybee.ui.components.ClayTone
import com.ibrahim.mkstinybee.ui.components.ClayWell
import com.ibrahim.mkstinybee.ui.components.SectionHeader
import com.ibrahim.mkstinybee.ui.components.SegmentedChip
import com.ibrahim.mkstinybee.ui.theme.LocalClay
import java.util.Locale

@Composable
fun FilesScreen(
    state: PrinterUiState,
    vm: PrinterViewModel
) {
    val clay = LocalClay.current
    var printTarget by remember { mutableStateOf<SdFileItem?>(null) }
    var deleteTarget by remember { mutableStateOf<SdFileItem?>(null) }
    var showNewFolder by remember { mutableStateOf(false) }
    var folderInput by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            vm.uploadGcodeUri(uri)
        }
    }

    val filtered = remember(state.sdFiles, state.searchQuery, state.sortMode) {
        val q = state.searchQuery.trim().lowercase(Locale.ROOT)
        state.sdFiles
            .filter {
                q.isEmpty() ||
                    it.name.lowercase(Locale.ROOT).contains(q) ||
                    it.shortname.lowercase(Locale.ROOT).contains(q)
            }
            .sortedWith { a, b ->
                if (a.isDir != b.isDir) return@sortedWith if (a.isDir) -1 else 1
                when (state.sortMode) {
                    FileSortMode.NEWEST -> {
                        val cmp = b.timestampSec.compareTo(a.timestampSec)
                        if (cmp != 0) cmp else a.name.compareTo(b.name, ignoreCase = true)
                    }
                    FileSortMode.NAME -> a.name.compareTo(b.name, ignoreCase = true)
                    FileSortMode.SIZE -> b.rawSize.compareTo(a.rawSize)
                }
            }
    }

    LazyColumn(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ClayCard {
                SectionHeader(
                    title = "SD Card Print Files",
                    icon = Icons.Rounded.Folder,
                    trailing = {
                        Text(state.sdUsageText, fontFamily = FontFamily.Monospace, fontSize = 11.5.sp, color = clay.muted)
                    }
                )
                Spacer(Modifier.height(10.dp))

                ClayButton(
                    text = if (state.uploadProgress.active) "Uploading G-code..." else "Upload G-code to SD Card",
                    onClick = { picker.launch(arrayOf("*/*")) },
                    enabled = !state.uploadProgress.active,
                    tone = ClayTone.PRIMARY,
                    icon = Icons.Rounded.UploadFile,
                    modifier = Modifier.fillMaxWidth()
                )

                if (state.uploadProgress.active) {
                    val up = state.uploadProgress
                    val pct = if (up.totalBytes > 0) (up.sentBytes.toFloat() / up.totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
                    Spacer(Modifier.height(10.dp))
                    ClayWell(radius = 12.dp, padding = 10.dp) {
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(up.filename, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = clay.ink, modifier = Modifier.weight(1f))
                                Text(
                                    String.format(Locale.US, "%.0f%% · %.0f KB/s", pct * 100f, up.speedKbps),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    color = clay.primary
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(clay.surface)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(pct)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(clay.primary)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ClayWell(radius = 8.dp, padding = 7.dp, modifier = Modifier.weight(1f)) {
                        Text(state.currentPath, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = clay.ink)
                    }
                    if (state.currentPath != "/") {
                        ClayButton(
                            text = "Up",
                            onClick = {
                                val parts = state.currentPath.split("/").filter { it.isNotEmpty() }.dropLast(1)
                                vm.refreshSdFiles(if (parts.isEmpty()) "/" else "/${parts.joinToString("/")}/")
                            },
                            compact = true
                        )
                    }
                    ClayButton(text = "Folder", onClick = { folderInput = ""; showNewFolder = true }, compact = true, icon = Icons.Rounded.CreateNewFolder)
                    ClayButton(text = "Sync", onClick = { vm.refreshSdFiles() }, compact = true, icon = Icons.Rounded.Refresh)
                }

                Spacer(Modifier.height(10.dp))
                ClayTextField(
                    value = state.searchQuery,
                    onValueChange = vm::setSearchQuery,
                    placeholder = "Search full filename",
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FileSortMode.entries.forEach { mode ->
                        SegmentedChip(
                            label = mode.label,
                            selected = state.sortMode == mode,
                            onClick = { vm.setSortMode(mode) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                ClayCard {
                    Text(
                        text = if (state.sdLoading) "Loading files from printer..." else "No files match your filter",
                        fontSize = 13.5.sp,
                        color = clay.muted
                    )
                }
            }
        } else {
            items(filtered, key = { "${state.currentPath}/${it.shortname}/${it.name}" }) { item ->
                FileRowCard(
                    item = item,
                    onOpenDir = { vm.refreshSdFiles("${state.currentPath}${item.shortname}/") },
                    onPrint = { printTarget = item },
                    onDelete = { deleteTarget = item }
                )
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
    }

    printTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { printTarget = null },
            title = { Text("Start SD print") },
            text = { Text("Start printing \"${target.name}\"?") },
            confirmButton = {
                TextButton(onClick = { vm.startSdPrint(target); printTarget = null }) { Text("Print") }
            },
            dismissButton = {
                TextButton(onClick = { printTarget = null }) { Text("Cancel") }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete item") },
            text = { Text("Permanently remove \"${target.name}\" from the SD card?") },
            confirmButton = {
                TextButton(onClick = { vm.deleteSdItem(target); deleteTarget = null }) {
                    Text("Delete", color = clay.crimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }

    if (showNewFolder) {
        AlertDialog(
            onDismissRequest = { showNewFolder = false },
            title = { Text("Create folder") },
            text = {
                ClayTextField(
                    value = folderInput,
                    onValueChange = { folderInput = it },
                    placeholder = "Folder name",
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = { vm.createFolder(folderInput); showNewFolder = false }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolder = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun FileRowCard(
    item: SdFileItem,
    onOpenDir: () -> Unit,
    onPrint: () -> Unit,
    onDelete: () -> Unit
) {
    val clay = LocalClay.current
    ClayCard(padding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ClayWell(radius = 10.dp, padding = 8.dp) {
                Icon(
                    imageVector = if (item.isDir) Icons.Rounded.Folder else Icons.Rounded.Description,
                    contentDescription = null,
                    tint = if (item.isDir) clay.primary else clay.ink2,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = clay.ink
                )
                Spacer(Modifier.height(4.dp))
                val tsLabel = formatRelativeTimestamp(item.timestampSec, item.datetime)
                val metaText = buildList {
                    add(item.sizeLabel)
                    if (!item.isDir && tsLabel.isNotEmpty()) add(tsLabel)
                    if (!item.isDir && item.shortname != item.name) add("8.3: ${item.shortname}")
                }.joinToString(" · ")
                Text(
                    text = metaText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.5.sp,
                    color = clay.muted
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (item.isDir) {
                ClayButton(text = "Open", onClick = onOpenDir, compact = true)
                Spacer(Modifier.width(8.dp))
                ClayButton(text = "Delete", onClick = onDelete, tone = ClayTone.CRIMSON, compact = true, icon = Icons.Rounded.Delete)
            } else {
                ClayButton(text = "Print", onClick = onPrint, tone = ClayTone.PRIMARY, compact = true, icon = Icons.Rounded.PlayArrow)
                Spacer(Modifier.width(8.dp))
                ClayButton(text = "Delete", onClick = onDelete, tone = ClayTone.CRIMSON, compact = true, icon = Icons.Rounded.Delete)
            }
        }
    }
}

private fun formatRelativeTimestamp(tsSec: Long, dtStr: String): String {
    if (tsSec < 1_577_836_800L) return dtStr.ifEmpty { "Unknown time" }
    val diff = (System.currentTimeMillis() / 1000L) - tsSec
    val rel = when {
        diff in 0..59 -> "Just now"
        diff in 60..3599 -> "${diff / 60}m ago"
        diff in 3600..86399 -> "${diff / 3600}h ago"
        else -> ""
    }
    return if (rel.isNotEmpty() && dtStr.isNotEmpty()) "$rel · $dtStr" else dtStr.ifEmpty { rel }
}
