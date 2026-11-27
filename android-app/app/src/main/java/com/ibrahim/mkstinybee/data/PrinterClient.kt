package com.ibrahim.mkstinybee.data

import android.content.ContentResolver
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.BufferedSink
import okio.ByteString
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class SdListResponse(
    val files: List<SdFileItem>,
    val usageText: String,
    val status: String
)

class PrinterClient {

    private val wsClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(180, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private var webSocket: WebSocket? = null

    private var rxBuffer = StringBuilder()

    fun connectWebSocket(
        ip: String,
        onOpen: () -> Unit,
        onLine: (String) -> Unit,
        onClosed: (String) -> Unit
    ) {
        disconnectWebSocket()
        rxBuffer.clear()
        val url = "ws://$ip:81/"
        val req = Request.Builder().url(url).build()
        webSocket = wsClient.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                onOpen()
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                text.lineSequence().forEach { raw ->
                    val s = raw.trim()
                    if (s.isNotEmpty() && !s.startsWith("PING:")) {
                        onLine(s)
                    }
                }
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                consumeChunk(bytes.utf8(), onLine)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
                onClosed(reason.ifEmpty { "Closed ($code)" })
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                onClosed(t.message ?: "Connection failed")
            }
        })
    }

    private fun consumeChunk(chunk: String, onLine: (String) -> Unit) {
        if (chunk.isEmpty()) return
        synchronized(rxBuffer) {
            rxBuffer.append(chunk)
            while (true) {
                val nl = rxBuffer.indexOf("\n")
                if (nl < 0) break
                val line = rxBuffer.substring(0, nl).trim()
                rxBuffer.delete(0, nl + 1)
                if (line.isNotEmpty() && !line.startsWith("PING:")) {
                    onLine(line)
                }
            }
        }
    }

    fun disconnectWebSocket() {
        try {
            webSocket?.cancel()
        } catch (_: Exception) {
        }
        webSocket = null
    }

    suspend fun sendCommand(ip: String, cmd: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val normalized = cmd.split(';', '\r', '\n')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString("\n")
            val encoded = URLEncoder.encode(normalized, "UTF-8")
            val req = Request.Builder()
                .url("http://$ip/command?commandText=$encoded")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                resp.body?.string()?.trim().orEmpty()
            }
        }
    }

    suspend fun listSdFiles(ip: String, path: String): Result<SdListResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val encodedPath = URLEncoder.encode(path, "UTF-8")
            val req = Request.Builder()
                .url("http://$ip/upload?path=$encodedPath")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                val raw = resp.body?.string().orEmpty()
                val json = JSONObject(raw)
                val arr = json.optJSONArray("files")
                val list = mutableListOf<SdFileItem>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val name = o.optString("name")
                        val shortname = o.optString("shortname").ifEmpty { name }
                        val size = o.optString("size")
                        val rawSize = o.optLong("rawsize", -1L)
                        val datetime = o.optString("datetime")
                        val ts = o.optLong("ts", 0L)
                        list += SdFileItem(
                            name = name,
                            shortname = shortname,
                            sizeLabel = if (size == "-1") "Folder" else size,
                            rawSize = rawSize,
                            datetime = datetime,
                            timestampSec = ts,
                            isDir = size == "-1"
                        )
                    }
                }
                val used = json.optString("used")
                val total = json.optString("total")
                val occ = json.optString("occupation")
                val status = json.optString("status", "Ok")
                val usageText = if (used.isNotEmpty() && total.isNotEmpty()) {
                    "$used / $total ($occ%)"
                } else {
                    status
                }
                SdListResponse(list, usageText, status)
            }
        }
    }

    suspend fun deleteSdEntry(ip: String, path: String, shortname: String, isDir: Boolean): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val action = if (isDir) "deletedir" else "delete"
                val url = "http://$ip/upload?path=${URLEncoder.encode(path, "UTF-8")}" +
                    "&action=$action&filename=${URLEncoder.encode(shortname, "UTF-8")}"
                val req = Request.Builder().url(url).get().build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                    resp.body?.string().orEmpty()
                }
            }
        }

    suspend fun createSdDir(ip: String, path: String, folderName: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = "http://$ip/upload?path=${URLEncoder.encode(path, "UTF-8")}" +
                    "&action=createdir&filename=${URLEncoder.encode(folderName, "UTF-8")}"
                val req = Request.Builder().url(url).get().build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                    resp.body?.string().orEmpty()
                }
            }
        }

    suspend fun uploadFileToSd(
        ip: String,
        contentResolver: ContentResolver,
        uri: Uri,
        filename: String,
        path: String,
        epochSec: Long,
        onProgress: (sent: Long, total: Long, kbps: Float) -> Unit
    ): Result<SdListResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val fileSize = contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
            val fileBody = StreamingUriRequestBody(contentResolver, uri, fileSize, onProgress)
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("path", path)
                .addFormDataPart("ts", epochSec.toString())
                .apply {
                    if (fileSize > 0) {
                        addFormDataPart("${filename}S", fileSize.toString())
                    }
                }
                .addFormDataPart("myfile[]", filename, fileBody)
                .build()

            val req = Request.Builder()
                .url("http://$ip/upload")
                .post(multipart)
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("Upload HTTP ${resp.code}")
                val raw = resp.body?.string().orEmpty()
                val json = JSONObject(raw)
                val status = json.optString("status", "Ok")
                SdListResponse(emptyList(), "", status)
            }
        }
    }

    suspend fun uploadFirmwareOta(
        ip: String,
        contentResolver: ContentResolver,
        uri: Uri,
        onProgress: (sent: Long, total: Long, kbps: Float) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val fileSize = contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
            val fileBody = StreamingUriRequestBody(contentResolver, uri, fileSize, onProgress)
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .apply {
                    if (fileSize > 0) addFormDataPart("firmware.binS", fileSize.toString())
                }
                .addFormDataPart("myfile[]", "firmware.bin", fileBody)
                .build()

            val req = Request.Builder()
                .url("http://$ip/updatefw")
                .post(multipart)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("OTA HTTP ${resp.code}")
                resp.body?.string().orEmpty()
            }
        }
    }

    private class StreamingUriRequestBody(
        private val resolver: ContentResolver,
        private val uri: Uri,
        private val knownLength: Long,
        private val onProgress: (Long, Long, Float) -> Unit
    ) : RequestBody() {
        override fun contentType() = "application/octet-stream".toMediaTypeOrNull()

        override fun contentLength(): Long = if (knownLength > 0) knownLength else -1L

        override fun writeTo(sink: BufferedSink) {
            val buf = ByteArray(32 * 1024)
            var sent = 0L
            val t0 = System.nanoTime()
            var lastEmit = 0L
            resolver.openInputStream(uri)?.use { input ->
                while (true) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    sink.write(buf, 0, n)
                    sent += n
                    val now = System.nanoTime()
                    if (now - lastEmit > 120_000_000L || (knownLength in 1..sent)) {
                        val elapsedSec = ((now - t0) / 1_000_000_000f).coerceAtLeast(0.05f)
                        val kbps = (sent / 1024f) / elapsedSec
                        onProgress(sent, knownLength.coerceAtLeast(sent), kbps)
                        lastEmit = now
                    }
                }
            } ?: throw IOException("Cannot read selected file")
            sink.flush()
            val totalSec = ((System.nanoTime() - t0) / 1_000_000_000f).coerceAtLeast(0.05f)
            onProgress(sent, knownLength.coerceAtLeast(sent), (sent / 1024f) / totalSec)
        }
    }
}
