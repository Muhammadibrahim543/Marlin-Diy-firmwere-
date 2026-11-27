package com.ibrahim.mkstinybee.data

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

class PrinterViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("tinybee_prefs", Context.MODE_PRIVATE)
    private val client = PrinterClient()

    private val _state = MutableStateFlow(
        PrinterUiState(
            printerIp = prefs.getString("ip", "192.168.0.101") ?: "192.168.0.101",
            darkMode = prefs.getBoolean("dark", false),
            autoReconnect = prefs.getBoolean("reconn", true),
            hideTempSpam = prefs.getBoolean("hide_t", true),
            psuMaxW = prefs.getInt("pwr_psu", 240),
            hotendMaxW = prefs.getInt("pwr_hot", 40),
            bedMaxW = prefs.getInt("pwr_bed", 144),
            motorsMoveW = prefs.getInt("pwr_mot_m", 24),
            motorsHoldW = prefs.getInt("pwr_mot_h", 11),
            partFanMaxW = prefs.getFloat("pwr_pfan", 3.0f),
            hotendFanMaxW = prefs.getFloat("pwr_hfan", 2.4f),
            logicBoardW = prefs.getFloat("pwr_logic", 5.5f),
            psuEfficiencyPct = prefs.getInt("pwr_eff", 85),
            tariffBdt = prefs.getFloat("pwr_rate", 8.5f)
        )
    )
    val state: StateFlow<PrinterUiState> = _state.asStateFlow()

    private var pollJob: Job? = null
    private var reconnectJob: Job? = null
    private var meshCollecting = false
    private val meshBuffer = mutableListOf<List<Float>>()
    private var lastPowerSampleMs = 0L
    private var movingUntilMs = 0L
    private var lastMotionMs = 0L
    private var posInitialized = false
    private var hotDutyLast = 0f
    private var bedDutyLast = 0f

    private val tempRegex = Regex("""T:(-?\d+(?:\.\d+)?)\s*/(-?\d+(?:\.\d+)?).*?B:(-?\d+(?:\.\d+)?)\s*/(-?\d+(?:\.\d+)?)""")
    private val atPwmRegex = Regex("""(?:^|\s)@:(\d+)""")
    private val batPwmRegex = Regex("""B@:(\d+)""")
    private val posRegex = Regex("""X:(-?\d+\.\d+)\s+Y:(-?\d+\.\d+)\s+Z:(-?\d+\.\d+)""")
    private val m851Regex = Regex("""M851\s+X(-?\d+(?:\.\d+)?)\s+Y(-?\d+(?:\.\d+)?)\s+Z(-?\d+(?:\.\d+)?)""")
    private val m206Regex = Regex("""M206\s+X(-?\d+(?:\.\d+)?)\s+Y(-?\d+(?:\.\d+)?)""")
    private val m900Regex = Regex("""M900\s+.*K(-?\d+(?:\.\d+)?)""")
    private val sdByteRegex = Regex("""SD printing byte\s+(\d+)/(\d+)""", RegexOption.IGNORE_CASE)
    private val elapsedRegex = Regex("""Print time:\s*(.+)""", RegexOption.IGNORE_CASE)
    private val leftRegex = Regex("""(?:Time left|Remaining):\s*(.+)""", RegexOption.IGNORE_CASE)
    private val m73Regex = Regex("""P(\d+)\s+R(\d+)""")
    private val meshRowRegex = Regex("""^\s*\d+\s+([+-]?\d+\.\d+(?:\s+[+-]?\d+\.\d+){2,})""")

    init {
        connect()
        startPolling()
    }

    fun connect() {
        val ip = _state.value.printerIp.trim().ifEmpty { "192.168.0.101" }
        _state.update { it.copy(connection = ConnectionState.CONNECTING) }
        client.connectWebSocket(
            ip = ip,
            onOpen = {
                _state.update { it.copy(connection = ConnectionState.CONNECTED) }
                viewModelScope.launch {
                    delay(350)
                    sendCommand("M105;M114;M420 V;M851;M900", quiet = true)
                    refreshSdFiles()
                }
            },
            onLine = { line ->
                handlePrinterLine(line)
            },
            onClosed = {
                _state.update { it.copy(connection = ConnectionState.DISCONNECTED) }
                if (_state.value.autoReconnect) {
                    reconnectJob?.cancel()
                    reconnectJob = viewModelScope.launch {
                        delay(3000)
                        if (_state.value.connection == ConnectionState.DISCONNECTED && _state.value.autoReconnect) {
                            connect()
                        }
                    }
                }
            }
        )
    }

    private fun startPolling() {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            var tick = 0
            while (isActive) {
                delay(2500)
                val st = _state.value
                if (st.connection == ConnectionState.CONNECTED && !st.uploadProgress.active) {
                    sendCommand("M105", quiet = true)
                    if (st.isPrinting && tick % 2 == 0) {
                        sendCommand("M27;M31;M73", quiet = true)
                    }
                    tick++
                }
            }
        }
    }

    private fun handlePrinterLine(line: String) {
        if (line.startsWith("CURRENT_ID:") || line.startsWith("ACTIVE_ID:")) {
            _state.update { it.copy(connection = ConnectionState.CONNECTED) }
            return
        }

        val tm = tempRegex.find(line)
        if (tm != null) {
            val hc = tm.groupValues[1].toFloatOrNull() ?: 0f
            val ht = tm.groupValues[2].toFloatOrNull() ?: 0f
            val bc = tm.groupValues[3].toFloatOrNull() ?: 0f
            val bt = tm.groupValues[4].toFloatOrNull() ?: 0f
            val atVal = atPwmRegex.find(line)?.groupValues?.get(1)?.toIntOrNull()
            val batVal = batPwmRegex.find(line)?.groupValues?.get(1)?.toIntOrNull()
            val nowMs = System.currentTimeMillis()
            _state.update { st ->
                val nextHist = (st.tempHistory + TempPoint(hc, ht, bc, bt)).takeLast(72)
                hotDutyLast = if (atVal != null) (atVal / 127f).coerceIn(0f, 1f) else if (ht > 0f && hc < ht - 1f) 1f else 0f
                bedDutyLast = if (batVal != null) (batVal / 127f).coerceIn(0f, 1f) else if (bt > 0f && bc < bt - 1f) 1f else 0f
                val updated = computePowerState(
                    st.copy(hotendCur = hc, hotendTgt = ht, bedCur = bc, bedTgt = bt, tempHistory = nextHist),
                    nowMs = nowMs,
                    integrateEnergy = true
                )
                updated
            }
            appendConsole(line, ConsoleEntry.Kind.TEMP)
            return
        }

        val isErr = line.startsWith("Error:") || line.startsWith("echo:busy")
        appendConsole(line, if (isErr) ConsoleEntry.Kind.ERR else ConsoleEntry.Kind.NORMAL)

        val pm = posRegex.find(line)
        if (pm != null && !line.contains("M851")) {
            val nx = pm.groupValues[1].toFloatOrNull()
            val ny = pm.groupValues[2].toFloatOrNull()
            val nz = pm.groupValues[3].toFloatOrNull()
            val nowMs = System.currentTimeMillis()
            _state.update { st ->
                val rx = nx ?: st.posX
                val ry = ny ?: st.posY
                val rz = nz ?: st.posZ
                if (posInitialized && (kotlin.math.abs(rx - st.posX) > 0.05f || kotlin.math.abs(ry - st.posY) > 0.05f || kotlin.math.abs(rz - st.posZ) > 0.05f)) {
                    movingUntilMs = nowMs + 6000L
                    lastMotionMs = nowMs
                }
                posInitialized = true
                computePowerState(st.copy(posX = rx, posY = ry, posZ = rz), nowMs, integrateEnergy = false)
            }
        }

        m851Regex.find(line)?.let { m ->
            _state.update {
                it.copy(
                    probeOffsetX = m.groupValues[1],
                    probeOffsetY = m.groupValues[2],
                    probeOffsetZ = m.groupValues[3]
                )
            }
        }
        m206Regex.find(line)?.let { m ->
            _state.update { it.copy(homeOffsetX = m.groupValues[1], homeOffsetY = m.groupValues[2]) }
        }
        m900Regex.find(line)?.let { m ->
            _state.update { it.copy(linearAdvanceK = m.groupValues[1]) }
        }

        sdByteRegex.find(line)?.let { m ->
            val a = m.groupValues[1].toFloatOrNull() ?: 0f
            val b = (m.groupValues[2].toFloatOrNull() ?: 1f).coerceAtLeast(1f)
            _state.update { it.copy(isPrinting = true, printPercent = ((a / b) * 100f).coerceIn(0f, 100f)) }
        }
        if (line.contains("Not SD printing", ignoreCase = true)) {
            _state.update { it.copy(isPrinting = false, isPaused = false, printPercent = 0f) }
        }
        elapsedRegex.find(line)?.let { m ->
            _state.update { it.copy(elapsedTime = m.groupValues[1].trim()) }
        }
        leftRegex.find(line)?.let { m ->
            _state.update { it.copy(remainingTime = m.groupValues[1].trim()) }
        }
        if (line.contains("M73")) {
            m73Regex.find(line)?.let { m ->
                val p = m.groupValues[1].toFloatOrNull() ?: _state.value.printPercent
                val r = m.groupValues[2]
                _state.update { it.copy(printPercent = p, remainingTime = "${r}m") }
            }
        }

        if (line.contains("Bilinear Leveling Grid:", ignoreCase = true)) {
            meshCollecting = true
            meshBuffer.clear()
            return
        }
        if (meshCollecting) {
            if (line.contains("Subdivided", ignoreCase = true)) {
                meshCollecting = false
                return
            }
            val rm = meshRowRegex.find(line)
            if (rm != null) {
                val nums = rm.groupValues[1].trim().split(Regex("\\s+")).mapNotNull { it.toFloatOrNull() }
                if (nums.isNotEmpty()) {
                    meshBuffer += nums
                    if (meshBuffer.size >= 4) {
                        _state.update { it.copy(mesh = meshBuffer.toList()) }
                        meshCollecting = false
                    }
                }
            } else if (line.equals("ok", ignoreCase = true) || line.isEmpty()) {
                if (meshBuffer.size >= 2) {
                    _state.update { it.copy(mesh = meshBuffer.toList()) }
                }
                meshCollecting = false
            }
        }
    }

    private fun appendConsole(line: String, kind: ConsoleEntry.Kind) {
        _state.update { st ->
            val updated = (st.consoleLines + ConsoleEntry(line, kind)).takeLast(240)
            st.copy(consoleLines = updated)
        }
    }

    fun sendCommand(cmd: String, quiet: Boolean = false) {
        val clean = cmd.trim()
        if (clean.isEmpty()) return
        if (!quiet) {
            appendConsole("> $clean", ConsoleEntry.Kind.TX)
            trackCommandForPower(clean)
        }
        val ip = _state.value.printerIp.trim()
        viewModelScope.launch {
            val res = client.sendCommand(ip, clean)
            res.onFailure {
                if (!quiet) showToast("Command could not reach printer")
            }.onSuccess { body ->
                if (body.isNotEmpty() && body != "ok" && !quiet) {
                    appendConsole(body, ConsoleEntry.Kind.NORMAL)
                }
            }
        }
    }

    fun jog(axis: String, delta: Float) {
        val feed = if (axis == "Z") 300 else 3000
        sendCommand(String.format(Locale.US, "G91;G1 %s%.2f F%d;G90", axis, delta, feed))
    }

    fun extrude(deltaMm: Float, speedMmMin: Int) {
        sendCommand(String.format(Locale.US, "G91;G1 E%.1f F%d;G90", deltaMm, speedMmMin))
    }

    fun babystep(delta: Float) {
        _state.update { it.copy(babystepTotal = it.babystepTotal + delta) }
        sendCommand(String.format(Locale.US, "M290 Z%.2f", delta))
    }

    fun preheat(hotend: Int, bed: Int) {
        sendCommand("M104 S$hotend;M140 S$bed")
        showToast(if (hotend == 0 && bed == 0) "Heaters turned off" else "Preheating $hotend / $bed C")
    }

    fun setFanPct(pct: Int) {
        val clamped = pct.coerceIn(0, 100)
        val pwm = (clamped * 255) / 100
        _state.update { it.copy(fanPct = clamped) }
        sendCommand("M106 S$pwm")
    }

    fun setSpeedPct(pct: Int) {
        _state.update { it.copy(speedPct = pct) }
        sendCommand("M220 S$pct")
    }

    fun setFlowPct(pct: Int) {
        _state.update { it.copy(flowPct = pct) }
        sendCommand("M221 S$pct")
    }

    fun refreshSdFiles(path: String = _state.value.currentPath) {
        val norm = normalizePath(path)
        _state.update { it.copy(currentPath = norm, sdLoading = true) }
        val ip = _state.value.printerIp.trim()
        viewModelScope.launch {
            val res = client.listSdFiles(ip, norm)
            res.onSuccess { resp ->
                _state.update {
                    it.copy(
                        sdFiles = resp.files,
                        sdUsageText = resp.usageText,
                        sdLoading = false
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        sdLoading = false,
                        sdUsageText = "Unable to load SD files (${err.message ?: "offline"})"
                    )
                }
            }
        }
    }

    fun setSortMode(mode: FileSortMode) {
        _state.update { it.copy(sortMode = mode) }
    }

    fun setSearchQuery(q: String) {
        _state.update { it.copy(searchQuery = q) }
    }

    fun startSdPrint(item: SdFileItem) {
        val full = normalizePath("${_state.value.currentPath}/${item.shortname}").removeSuffix("/")
        _state.update {
            it.copy(isPrinting = true, isPaused = false, activeFile = item.name, printPercent = 0f)
        }
        sendCommand("M23 $full;M24")
        showToast("Started printing ${item.name}")
    }

    fun deleteSdItem(item: SdFileItem) {
        val ip = _state.value.printerIp.trim()
        val path = _state.value.currentPath
        viewModelScope.launch {
            client.deleteSdEntry(ip, path, item.shortname, item.isDir)
                .onSuccess {
                    showToast("Deleted ${item.name}")
                    refreshSdFiles(path)
                }
                .onFailure {
                    showToast("Delete failed")
                }
        }
    }

    fun createFolder(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val ip = _state.value.printerIp.trim()
        val path = _state.value.currentPath
        viewModelScope.launch {
            client.createSdDir(ip, path, clean)
                .onSuccess {
                    showToast("Folder created")
                    refreshSdFiles(path)
                }
                .onFailure {
                    showToast("Unable to create folder")
                }
        }
    }

    fun uploadGcodeUri(uri: Uri) {
        val app = getApplication<Application>()
        val resolver = app.contentResolver
        val displayName = resolveFilename(resolver, uri) ?: "upload_${System.currentTimeMillis()}.gcode"
        val ip = _state.value.printerIp.trim()
        val path = _state.value.currentPath
        val epochSec = System.currentTimeMillis() / 1000L

        _state.update {
            it.copy(uploadProgress = UploadProgress(active = true, filename = displayName))
        }

        viewModelScope.launch {
            val res = client.uploadFileToSd(ip, resolver, uri, displayName, path, epochSec) { sent, total, kbps ->
                _state.update {
                    it.copy(
                        uploadProgress = UploadProgress(
                            active = true,
                            filename = displayName,
                            sentBytes = sent,
                            totalBytes = total,
                            speedKbps = kbps
                        )
                    )
                }
            }
            res.onSuccess {
                val spd = _state.value.uploadProgress.speedKbps.toInt()
                _state.update { it.copy(uploadProgress = UploadProgress(active = false)) }
                showToast("Uploaded $displayName at $spd KB/s")
                refreshSdFiles(path)
            }.onFailure { err ->
                _state.update { it.copy(uploadProgress = UploadProgress(active = false)) }
                showToast("Upload failed: ${err.message ?: "error"}")
            }
        }
    }

    fun uploadFirmwareUri(uri: Uri) {
        val resolver = getApplication<Application>().contentResolver
        val ip = _state.value.printerIp.trim()
        _state.update {
            it.copy(uploadProgress = UploadProgress(active = true, filename = "firmware.bin"))
        }
        viewModelScope.launch {
            val res = client.uploadFirmwareOta(ip, resolver, uri) { sent, total, kbps ->
                _state.update {
                    it.copy(
                        uploadProgress = UploadProgress(
                            active = true,
                            filename = "firmware.bin",
                            sentBytes = sent,
                            totalBytes = total,
                            speedKbps = kbps
                        )
                    )
                }
            }
            _state.update { it.copy(uploadProgress = UploadProgress(active = false)) }
            res.onSuccess {
                showToast("Firmware uploaded, printer rebooting")
            }.onFailure { err ->
                showToast("OTA upload failed: ${err.message ?: "error"}")
            }
        }
    }

    fun updateSettings(ip: String, darkMode: Boolean, autoReconnect: Boolean) {
        val cleanIp = ip.trim().ifEmpty { "192.168.0.101" }
        val ipChanged = cleanIp != _state.value.printerIp
        prefs.edit()
            .putString("ip", cleanIp)
            .putBoolean("dark", darkMode)
            .putBoolean("reconn", autoReconnect)
            .apply()
        _state.update {
            it.copy(printerIp = cleanIp, darkMode = darkMode, autoReconnect = autoReconnect)
        }
        if (ipChanged) {
            connect()
        }
        showToast("Settings saved")
    }

    fun toggleDarkMode() {
        val next = !_state.value.darkMode
        prefs.edit().putBoolean("dark", next).apply()
        _state.update { it.copy(darkMode = next) }
    }

    fun setHideTempSpam(hide: Boolean) {
        prefs.edit().putBoolean("hide_t", hide).apply()
        _state.update { it.copy(hideTempSpam = hide) }
    }

    fun resetPowerSession() {
        lastPowerSampleMs = 0L
        _state.update { computePowerState(it.copy(peakWatts = 0f, sessionWh = 0f, sessionActiveSec = 0L), System.currentTimeMillis(), false) }
        showToast("Session energy reset")
    }

    fun updatePowerConfig(
        psuW: Int,
        hotW: Int,
        bedW: Int,
        motMoveW: Int,
        motHoldW: Int,
        partFanW: Float,
        hotFanW: Float,
        logicW: Float,
        effPct: Int,
        tariff: Float
    ) {
        val cPsu = psuW.coerceAtLeast(50)
        val cHot = hotW.coerceAtLeast(10)
        val cBed = bedW.coerceAtLeast(20)
        val cMotM = motMoveW.coerceAtLeast(0)
        val cMotH = motHoldW.coerceAtLeast(0)
        val cPFan = partFanW.coerceAtLeast(0f)
        val cHFan = hotFanW.coerceAtLeast(0f)
        val cLogic = logicW.coerceAtLeast(0f)
        val cEff = effPct.coerceIn(50, 99)
        val cRate = tariff.coerceAtLeast(0f)
        prefs.edit()
            .putInt("pwr_psu", cPsu)
            .putInt("pwr_hot", cHot)
            .putInt("pwr_bed", cBed)
            .putInt("pwr_mot_m", cMotM)
            .putInt("pwr_mot_h", cMotH)
            .putFloat("pwr_pfan", cPFan)
            .putFloat("pwr_hfan", cHFan)
            .putFloat("pwr_logic", cLogic)
            .putInt("pwr_eff", cEff)
            .putFloat("pwr_rate", cRate)
            .apply()
        _state.update { st ->
            computePowerState(
                st.copy(
                    psuMaxW = cPsu,
                    hotendMaxW = cHot,
                    bedMaxW = cBed,
                    motorsMoveW = cMotM,
                    motorsHoldW = cMotH,
                    partFanMaxW = cPFan,
                    hotendFanMaxW = cHFan,
                    logicBoardW = cLogic,
                    psuEfficiencyPct = cEff,
                    tariffBdt = cRate
                ),
                System.currentTimeMillis(),
                false
            )
        }
        showToast("Power calibration saved")
    }

    private fun trackCommandForPower(cmd: String) {
        val nowMs = System.currentTimeMillis()
        cmd.split(';', '\r', '\n').map { it.trim().uppercase(Locale.US) }.filter { it.isNotEmpty() }.forEach { u ->
            when {
                u.startsWith("M84") || u.startsWith("M18") || u.startsWith("M112") -> {
                    movingUntilMs = 0L
                    lastMotionMs = 0L
                }
                u.startsWith("G29") -> {
                    movingUntilMs = nowMs + 45000L
                    lastMotionMs = nowMs
                }
                u.startsWith("G28") -> {
                    movingUntilMs = nowMs + 12000L
                    lastMotionMs = nowMs
                }
                u.startsWith("G0") || u.startsWith("G1") || u.startsWith("M701") || u.startsWith("M702") -> {
                    movingUntilMs = nowMs + 6000L
                    lastMotionMs = nowMs
                }
                u.startsWith("M25") -> {
                    movingUntilMs = 0L
                    lastMotionMs = nowMs
                    _state.update { it.copy(isPaused = true) }
                }
                u.startsWith("M24") -> {
                    lastMotionMs = nowMs
                    _state.update { it.copy(isPaused = false) }
                }
                u.startsWith("M107") -> {
                    _state.update { it.copy(fanPct = 0) }
                }
                u.startsWith("M106") -> {
                    val sVal = Regex("""S(\d+)""").find(u)?.groupValues?.get(1)?.toIntOrNull() ?: 255
                    _state.update { it.copy(fanPct = ((sVal.coerceIn(0, 255) / 255f) * 100f).toInt()) }
                }
                u.startsWith("M220") -> {
                    val sVal = Regex("""S(\d+)""").find(u)?.groupValues?.get(1)?.toIntOrNull()
                    if (sVal != null) _state.update { it.copy(speedPct = sVal.coerceIn(25, 200)) }
                }
            }
        }
        _state.update { computePowerState(it, nowMs, integrateEnergy = false) }
    }

    private fun computePowerState(st: PrinterUiState, nowMs: Long, integrateEnergy: Boolean): PrinterUiState {
        val motState = when {
            st.isPrinting && !st.isPaused -> {
                lastMotionMs = nowMs
                "Moving"
            }
            nowMs < movingUntilMs -> "Moving"
            lastMotionMs > 0L && (nowMs - lastMotionMs) < 120_000L -> "Hold"
            else -> "Off"
        }
        val spdFactor = (st.speedPct / 100f).coerceIn(0.5f, 1.5f)
        val motW = when (motState) {
            "Moving" -> st.motorsHoldW + (st.motorsMoveW - st.motorsHoldW) * spdFactor
            "Hold" -> st.motorsHoldW.toFloat()
            else -> 0f
        }
        val autoFanOn = st.hotendCur >= 50f
        val hotFanW = if (autoFanOn) st.hotendFanMaxW * 0.5f else 0f
        val partFanW = st.partFanMaxW * (st.fanPct / 100f)
        val fanW = hotFanW + partFanW

        val hotW = st.hotendMaxW * hotDutyLast
        val bedW = st.bedMaxW * bedDutyLast
        val totalDcW = st.logicBoardW + hotW + bedW + motW + fanW
        val wallW = totalDcW / (st.psuEfficiencyPct / 100f)

        val anyActive = st.hotendTgt > 0f || st.bedTgt > 0f || hotDutyLast > 0f || bedDutyLast > 0f ||
            motState != "Off" || fanW > 0.1f || st.isPrinting

        var nextWh = st.sessionWh
        var nextSec = st.sessionActiveSec
        var nextPeak = st.peakWatts
        if (integrateEnergy) {
            if (anyActive) {
                if (lastPowerSampleMs > 0L) {
                    val dtSec = ((nowMs - lastPowerSampleMs) / 1000f).coerceIn(0.2f, 15f)
                    nextWh += wallW * (dtSec / 3600f)
                    nextSec += dtSec.toLong().coerceAtLeast(1L)
                }
                lastPowerSampleMs = nowMs
                if (totalDcW > nextPeak) nextPeak = totalDcW
            } else {
                lastPowerSampleMs = 0L
            }
        }
        return st.copy(
            hotendPwmPct = (hotDutyLast * 100f).toInt(),
            bedPwmPct = (bedDutyLast * 100f).toInt(),
            motorPowerState = motState,
            liveWatts = totalDcW,
            liveWallWatts = wallW,
            liveHotW = hotW,
            liveBedW = bedW,
            liveMotorW = motW,
            liveFanW = fanW,
            hotendAutoFanOn = autoFanOn,
            peakWatts = nextPeak,
            sessionWh = nextWh,
            sessionActiveSec = nextSec
        )
    }

    fun clearConsole() {
        _state.update { it.copy(consoleLines = emptyList()) }
    }

    fun showToast(msg: String) {
        _state.update { it.copy(toastMessage = msg) }
    }

    fun clearToast() {
        _state.update { it.copy(toastMessage = null) }
    }

    private fun normalizePath(p: String): String {
        var s = p.trim().replace(Regex("/+"), "/")
        if (!s.startsWith("/")) s = "/$s"
        if (!s.endsWith("/")) s = "$s/"
        return s
    }

    private fun resolveFilename(resolver: android.content.ContentResolver, uri: Uri): String? {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return c.getString(idx)
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    override fun onCleared() {
        super.onCleared()
        client.disconnectWebSocket()
    }
}
