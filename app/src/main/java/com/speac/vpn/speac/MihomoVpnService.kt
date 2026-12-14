package com.speac.vpn.speac

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.getSystemService
import io.github.oviron.libmihomo.Clash
import io.github.oviron.libmihomo.TunInterface
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.io.File

class MihomoVpnService : VpnService() {
    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(serviceJob + Dispatchers.IO)
    private var activeProfileId: String? = null
    private var trafficJob: Job? = null
    private val notificationManager by lazy { getSystemService<NotificationManager>()!! }
    private val mihomoCallbacks = object : TunInterface {
        override fun protect(fd: Int) {
            if (!this@MihomoVpnService.protect(fd)) Log.w(TAG, "Failed to protect Mihomo outbound socket $fd")
        }

        override fun resolverProcess(protocol: Int, source: String, target: String, uid: Int): String =
            MihomoProfileStore.packageNameForUid(uid)
    }

    override fun onCreate() {
        super.onCreate()
        MihomoProfileStore.initialize(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, buildNotification(getString(com.speac.vpn.R.string.app_name)))
        when (intent?.action) {
            ACTION_CONNECT -> {
                val profileId = intent.getStringExtra(EXTRA_PROFILE_ID)
                serviceScope.launch { startTunnel(profileId) }
            }
            ACTION_DISCONNECT -> serviceScope.launch { stopTunnel() }
            ACTION_SELECT_NODE -> serviceScope.launch {
                val group = intent.getStringExtra(EXTRA_GROUP).orEmpty()
                val node = intent.getStringExtra(EXTRA_NODE).orEmpty()
                if (group.isNotBlank() && node.isNotBlank()) {
                    MihomoEngine.updateState { it.copy(connecting = true, error = null) }
                    val result = MihomoController.selectProxy(group, node)
                    MihomoEngine.updateState { state ->
                        state.copy(
                            connecting = false,
                            selectedNode = if (result.isSuccess) node else state.selectedNode,
                            error = result.exceptionOrNull()?.message,
                        )
                    }
                    refreshNotification()
                }
            }
            else -> {
                if (MihomoEngine.state.value.connected) startTrafficUpdates()
            }
        }
        return START_STICKY
    }

    private suspend fun startTunnel(profileId: String?) {
        val profile = MihomoProfileStore.profile(profileId) ?: MihomoProfileStore.activeProfile()
        if (profile == null) {
            publishError("Import a Mihomo/Clash profile before connecting.")
            return
        }
        if (MihomoEngine.state.value.connected && activeProfileId == profile.id) return
        if (MihomoEngine.state.value.connected) stopTunCore()
        activeProfileId = profile.id
        val selectedGroup = MihomoProfileStore.selectedGroup(profile.id)
        val selectedNode = MihomoProfileStore.selectedNode(profile.id)
        MihomoEngine.setState(
            EngineUiState(
                connecting = true,
                selectedNode = selectedNode,
            ),
        )
        refreshNotification()
        try {
            MihomoEngine.load(applicationContext)
            MihomoProfileStore.prepareProcessResolver()
            val configFile = MihomoProfileStore.makeRuntimeConfig(profile, selectedGroup, selectedNode)
            val homeDir = configFile.parentFile ?: File(filesDir, "mihomo")
            val result = withTimeout(60_000) {
                MihomoEngine.applyProfile(homeDir.absolutePath, MihomoProfileStore.lastSelectedMapJson())
            }
            check(result.isBlank()) { result }

            val builder = Builder()
                .setSession("SPEAC · ${profile.name}")
                .setMtu(1400)
                .addAddress("172.19.0.1", 30)
                .addRoute("0.0.0.0", 0)
                .addDnsServer("1.1.1.1")
                .addAddress("fdfe:dcba:9876::1", 126)
                .addRoute("::", 0)
            val descriptor = builder.establish() ?: error("Android did not grant the VPN interface.")
            val tunError = Clash.startTUN(
                descriptor.detachFd(),
                mihomoCallbacks,
                "speac0",
                "system",
                "172.19.0.1/30",
                "1.1.1.1",
                1400,
            )
            check(tunError.isNullOrBlank()) { tunError ?: "Mihomo did not start the TUN interface." }
            MihomoEngine.setState(
                EngineUiState(
                    connected = true,
                    startedAt = System.currentTimeMillis(),
                    selectedNode = selectedNode,
                ),
            )
            refreshNotification()
            startTrafficUpdates()
        } catch (error: Throwable) {
            Log.e(TAG, "Unable to start Mihomo VPN", error)
            runCatching { Clash.stopTun() }
            activeProfileId = null
            publishError(error.message ?: "Mihomo could not start this profile.")
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private suspend fun stopTunnel() {
        trafficJob?.cancel()
        trafficJob = null
        runCatching { Clash.stopTun() }
        activeProfileId = null
        MihomoEngine.setState(EngineUiState())
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun stopTunCore() {
        trafficJob?.cancel()
        trafficJob = null
        runCatching { Clash.stopTun() }
        MihomoEngine.setState(EngineUiState())
    }

    private fun publishError(message: String) {
        MihomoEngine.setState(EngineUiState(error = message))
        refreshNotification()
    }

    private fun startTrafficUpdates() {
        if (trafficJob?.isActive == true) return
        trafficJob = serviceScope.launch {
            while (MihomoEngine.state.value.connected) {
                val (upload, download) = MihomoEngine.readTraffic()
                MihomoEngine.updateState { current ->
                    if (current.connected) current.copy(uploadBytesPerSecond = upload, downloadBytesPerSecond = download) else current
                }
                delay(1000)
            }
        }
    }

    override fun onRevoke() {
        serviceScope.launch { stopTunnel() }
        super.onRevoke()
    }

    override fun onDestroy() {
        trafficJob?.cancel()
        runCatching { Clash.stopTun() }
        if (MihomoEngine.state.value.connected || MihomoEngine.state.value.connecting) {
            MihomoEngine.setState(EngineUiState())
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = super.onBind(intent)

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notificationManager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, getString(com.speac.vpn.R.string.app_name), NotificationManager.IMPORTANCE_LOW)
                    .apply { description = "SPEAC VPN connection status" },
            )
        }
    }

    private fun buildNotification(text: String): Notification {
        val openIntent = Intent(this, SpeacActivity::class.java)
        val pending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, MihomoVpnService::class.java).setAction(ACTION_DISCONNECT),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(com.speac.vpn.R.drawable.ic_menu)
            .setContentTitle("SPEAC · Mihomo")
            .setContentText(text)
            .setContentIntent(pending)
            .setOngoing(MihomoEngine.state.value.connected || MihomoEngine.state.value.connecting)
            .addAction(0, getString(com.speac.vpn.R.string.speac_disconnect), stopIntent)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun refreshNotification() {
        val state = MihomoEngine.state.value
        val title = when {
            state.connected -> state.selectedNode?.let { "Connected · $it" } ?: "SPEAC connected"
            state.connecting -> "Connecting with Mihomo…"
            else -> state.error ?: "SPEAC VPN"
        }
        notificationManager.notify(NOTIFICATION_ID, buildNotification(title))
    }

    companion object {
        const val ACTION_CONNECT = "com.speac.vpn.mihomo.CONNECT"
        const val ACTION_DISCONNECT = "com.speac.vpn.mihomo.DISCONNECT"
        const val ACTION_SELECT_NODE = "com.speac.vpn.mihomo.SELECT_NODE"
        const val EXTRA_PROFILE_ID = "profile_id"
        const val EXTRA_GROUP = "group"
        const val EXTRA_NODE = "node"
        private const val TAG = "MihomoVpnService"
        private const val CHANNEL_ID = "speac_mihomo_vpn"
        private const val NOTIFICATION_ID = 20261214
    }
}
