package com.speac.vpn.speac

import android.content.Context
import io.github.oviron.libmihomo.Clash
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import kotlin.coroutines.resume

data class EngineUiState(
    val connected: Boolean = false,
    val connecting: Boolean = false,
    val startedAt: Long? = null,
    val uploadBytesPerSecond: Long = 0L,
    val downloadBytesPerSecond: Long = 0L,
    val error: String? = null,
    val selectedNode: String? = null,
)

object MihomoEngine {
    private val mutableState = kotlinx.coroutines.flow.MutableStateFlow(EngineUiState())
    private val setupMutex = Mutex()
    @Volatile private var configuredProfileFingerprint: String? = null
    val state: kotlinx.coroutines.flow.StateFlow<EngineUiState> = mutableState

    fun setState(newState: EngineUiState) {
        mutableState.value = newState
    }

    fun updateState(transform: (EngineUiState) -> EngineUiState) {
        mutableState.value = transform(mutableState.value)
    }

    fun load(context: Context) {
        if (!Clash.isLoaded()) {
            Clash.load(context.applicationContext.applicationInfo.nativeLibraryDir)
            check(Clash.bridgeABI() == Clash.EXPECTED_BRIDGE_ABI) {
                "Mihomo bridge ABI ${Clash.bridgeABI()} does not match ${Clash.EXPECTED_BRIDGE_ABI}"
            }
        }
    }

    suspend fun applyProfile(homeDir: String, selectedMapJson: String) =
        suspendCancellableCoroutine { continuation ->
            val init = JSONObject()
                .put("home-dir", homeDir)
                .put("version", android.os.Build.VERSION.SDK_INT)
                .put("memory-limit-mb", 0)
                .toString()
            val setup = JSONObject()
                .put("selected-map", JSONObject(selectedMapJson))
                .toString()
            try {
                Clash.quickSetup(init, setup) { result ->
                    if (continuation.isActive) continuation.resume(result.orEmpty())
                }
            } catch (error: Throwable) {
                if (continuation.isActive) continuation.resume(error.message ?: "Mihomo initialization failed")
            }
        }

    /** Starts/reloads Mihomo's controller without establishing an Android VPN TUN. */
    suspend fun configureProfile(context: Context, profile: MihomoProfile): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                setupMutex.withLock {
                    load(context.applicationContext)
                    MihomoProfileStore.prepareProcessResolver()
                    val configFile = MihomoProfileStore.makeRuntimeConfig(
                        profile,
                        MihomoProfileStore.selectedGroup(profile.id),
                        MihomoProfileStore.selectedNode(profile.id),
                    )
                    val selectedMap = MihomoProfileStore.lastSelectedMapJson()
                    val fingerprint = fingerprint(configFile, selectedMap)
                    if (fingerprint != configuredProfileFingerprint) {
                        configuredProfileFingerprint = null
                        val homeDir = configFile.parentFile ?: File(context.filesDir, "mihomo")
                        val result = withTimeout(60_000) {
                            applyProfile(homeDir.absolutePath, selectedMap)
                        }
                        check(result.isBlank()) { result }
                        configuredProfileFingerprint = fingerprint
                    }
                }
            }
        }

    fun isControllerConfigured(): Boolean = configuredProfileFingerprint != null

    private fun fingerprint(configFile: File, selectedMap: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(configFile.readBytes())
        digest.update(selectedMap.toByteArray(Charsets.UTF_8))
        return digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }

    fun readTraffic(): Pair<Long, Long> = runCatching {
        val stats = JSONObject(Clash.getTraffic())
        (stats.optLong("up", stats.optLong("upload", 0L))) to
            (stats.optLong("down", stats.optLong("download", 0L)))
    }.getOrDefault(0L to 0L)
}

object MihomoController {
    suspend fun testDelay(proxyName: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            check(MihomoEngine.state.value.connected || MihomoEngine.isControllerConfigured()) {
                "Import a profile before testing node latency."
            }
            awaitController()
            val path = URLEncoder.encode(proxyName, "UTF-8").replace("+", "%20")
            val target = URLEncoder.encode("https://www.gstatic.com/generate_204", "UTF-8")
            val url = "http://127.0.0.1:${MihomoProfileStore.controllerPort()}/proxies/$path/delay?url=$target&timeout=5000"
            val connection = URL(url).openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "GET"
                connection.connectTimeout = 4_000
                connection.readTimeout = 10_000
                connection.setRequestProperty("Authorization", "Bearer ${MihomoProfileStore.controllerSecret()}")
                val status = connection.responseCode
                check(status in 200..299) { "Mihomo latency test failed (HTTP $status)." }
                val delay = JSONObject(connection.inputStream.bufferedReader().use { it.readText() }).optInt("delay", -1)
                check(delay >= 0) { "Mihomo returned an invalid latency result." }
                delay
            } finally {
                connection.disconnect()
            }
        }
    }

    private suspend fun awaitController() {
        var lastError: Throwable? = null
        repeat(20) {
            val ready = runCatching {
                val connection = URL("http://127.0.0.1:${MihomoProfileStore.controllerPort()}/version")
                    .openConnection() as HttpURLConnection
                try {
                    connection.connectTimeout = 500
                    connection.readTimeout = 500
                    connection.setRequestProperty("Authorization", "Bearer ${MihomoProfileStore.controllerSecret()}")
                    connection.responseCode in 200..299
                } finally {
                    connection.disconnect()
                }
            }.onFailure { lastError = it }.getOrDefault(false)
            if (ready) return
            delay(250)
        }
        throw IllegalStateException("Mihomo local controller did not start.", lastError)
    }

    suspend fun selectProxy(groupName: String, nodeName: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val path = URLEncoder.encode(groupName, "UTF-8").replace("+", "%20")
            val connection = URL("http://127.0.0.1:${MihomoProfileStore.controllerPort()}/proxies/$path")
                .openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "PUT"
                connection.connectTimeout = 4_000
                connection.readTimeout = 4_000
                connection.doOutput = true
                connection.setRequestProperty("Authorization", "Bearer ${MihomoProfileStore.controllerSecret()}")
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.outputStream.use { output ->
                    output.write(JSONObject().put("name", nodeName).toString().toByteArray(Charsets.UTF_8))
                }
                val status = connection.responseCode
                check(status == HttpURLConnection.HTTP_NO_CONTENT || status in 200..299) {
                    "Mihomo rejected the location change (HTTP $status)."
                }
                MihomoEngine.updateState { it.copy(selectedNode = nodeName, error = null) }
            } finally {
                connection.disconnect()
            }
        }
    }
}

fun formatTrafficRate(bytesPerSecond: Long): String {
    val value = bytesPerSecond.coerceAtLeast(0L).toDouble()
    return when {
        value >= 1024.0 * 1024.0 -> String.format(java.util.Locale.ROOT, "%.1f MB/s", value / (1024.0 * 1024.0))
        value >= 1024.0 -> String.format(java.util.Locale.ROOT, "%.0f KB/s", value / 1024.0)
        else -> "${value.toLong()} B/s"
    }
}
