package com.ibrahim.mkstinybee.data

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR
}

enum class FileSortMode(val label: String) {
    NEWEST("Newest"),
    NAME("Name"),
    SIZE("Size")
}

data class TempPoint(
    val hotend: Float,
    val hotendTarget: Float,
    val bed: Float,
    val bedTarget: Float
)

data class SdFileItem(
    val name: String,
    val shortname: String,
    val sizeLabel: String,
    val rawSize: Long,
    val datetime: String,
    val timestampSec: Long,
    val isDir: Boolean
)

data class UploadProgress(
    val active: Boolean = false,
    val filename: String = "",
    val sentBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val speedKbps: Float = 0f,
    val doneMessage: String? = null
)

data class ConsoleEntry(
    val text: String,
    val kind: Kind = Kind.NORMAL
) {
    enum class Kind { NORMAL, TX, ERR, TEMP }
}

data class PrinterUiState(
    val printerIp: String = "192.168.0.101",
    val darkMode: Boolean = false,
    val autoReconnect: Boolean = true,
    val hideTempSpam: Boolean = true,
    val connection: ConnectionState = ConnectionState.DISCONNECTED,
    val hotendCur: Float = 0f,
    val hotendTgt: Float = 0f,
    val bedCur: Float = 0f,
    val bedTgt: Float = 0f,
    val fanPct: Int = 0,
    val posX: Float = 0f,
    val posY: Float = 0f,
    val posZ: Float = 0f,
    val tempHistory: List<TempPoint> = emptyList(),
    val isPrinting: Boolean = false,
    val isPaused: Boolean = false,
    val activeFile: String = "",
    val printPercent: Float = 0f,
    val elapsedTime: String = "--",
    val remainingTime: String = "--",
    val speedPct: Int = 100,
    val flowPct: Int = 100,
    val babystepTotal: Float = 0f,
    val mesh: List<List<Float>>? = null,
    val homeOffsetX: String = "0.00",
    val homeOffsetY: String = "0.00",
    val probeOffsetX: String = "-24.00",
    val probeOffsetY: String = "-34.00",
    val probeOffsetZ: String = "-0.96",
    val linearAdvanceK: String = "0.05",
    val currentPath: String = "/",
    val sdFiles: List<SdFileItem> = emptyList(),
    val sdUsageText: String = "Checking SD card",
    val sdLoading: Boolean = false,
    val sortMode: FileSortMode = FileSortMode.NEWEST,
    val searchQuery: String = "",
    val uploadProgress: UploadProgress = UploadProgress(),
    val psuMaxW: Int = 240,
    val hotendMaxW: Int = 40,
    val bedMaxW: Int = 144,
    val motorsMoveW: Int = 24,
    val motorsHoldW: Int = 11,
    val partFanMaxW: Float = 3.0f,
    val hotendFanMaxW: Float = 2.4f,
    val logicBoardW: Float = 5.5f,
    val psuEfficiencyPct: Int = 85,
    val tariffBdt: Float = 8.5f,
    val hotendPwmPct: Int = 0,
    val bedPwmPct: Int = 0,
    val motorPowerState: String = "Off",
    val liveWatts: Float = 5.5f,
    val liveWallWatts: Float = 6.5f,
    val liveHotW: Float = 0f,
    val liveBedW: Float = 0f,
    val liveMotorW: Float = 0f,
    val liveFanW: Float = 0f,
    val hotendAutoFanOn: Boolean = false,
    val peakWatts: Float = 0f,
    val sessionWh: Float = 0f,
    val sessionActiveSec: Long = 0L,
    val consoleLines: List<ConsoleEntry> = emptyList(),
    val toastMessage: String? = null
)
