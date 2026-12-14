package com.speac.vpn.speac

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.provider.Settings
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import com.speac.vpn.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

private enum class SpeacPage { Home, Locations, Profiles, Settings }

class SpeacActivity : AppCompatActivity() {
    private var pendingProfileId: String? = null

    private val vpnPermission = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) startMihomoService(pendingProfileId)
    }

    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        requestVpnAuthorization()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uiPrefs = getSharedPreferences("speac_ui", MODE_PRIVATE)
        if (uiPrefs.getString("language", null) == null) {
            uiPrefs.edit().putString("language", "ko").apply()
            if (AppCompatDelegate.getApplicationLocales().isEmpty) {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("ko"))
            }
        }
        MihomoProfileStore.initialize(this)
        isDarkMode = uiPrefs.getBoolean("dark_mode", true)
        enableEdgeToEdge()
        setContent {
            SpeacTheme(isDarkMode) {
                SpeacRoot(
                    darkMode = isDarkMode,
                    onDarkModeChange = { enabled ->
                        isDarkMode = enabled
                        uiPrefs.edit().putBoolean("dark_mode", enabled).apply()
                    },
                    onLanguageChange = { tag ->
                        uiPrefs.edit().putString("language", tag).apply()
                        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
                    },
                    onConnect = ::requestConnect,
                    onDisconnect = ::requestDisconnect,
                )
            }
        }
        if (MihomoProfileStore.autoConnect()) {
            MihomoProfileStore.activeProfile()?.let { requestConnect(it.id) }
        }
    }

    private var isDarkMode by mutableStateOf(true)

    private fun requestConnect(profileId: String?) {
        pendingProfileId = profileId
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            requestVpnAuthorization()
        }
    }

    private fun requestVpnAuthorization() {
        val prepareIntent = VpnService.prepare(this)
        if (prepareIntent == null) startMihomoService(pendingProfileId) else vpnPermission.launch(prepareIntent)
    }

    private fun startMihomoService(profileId: String?) {
        val intent = Intent(this, MihomoVpnService::class.java)
            .setAction(MihomoVpnService.ACTION_CONNECT)
            .putExtra(MihomoVpnService.EXTRA_PROFILE_ID, profileId)
        ContextCompat.startForegroundService(this, intent)
    }

    private fun requestDisconnect() {
        val intent = Intent(this, MihomoVpnService::class.java).setAction(MihomoVpnService.ACTION_DISCONNECT)
        ContextCompat.startForegroundService(this, intent)
    }
}

@Composable
private fun SpeacRoot(
    darkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    onLanguageChange: (String) -> Unit,
    onConnect: (String?) -> Unit,
    onDisconnect: () -> Unit,
) {
    var page by rememberSaveable { mutableStateOf(SpeacPage.Home) }
    var refreshKey by remember { mutableIntStateOf(0) }
    val profiles = remember(refreshKey) { MihomoProfileStore.profiles() }
    val activeProfile = remember(refreshKey) { MihomoProfileStore.activeProfile() }
    val nodes = remember(refreshKey, activeProfile?.id) { MihomoProfileStore.nodes(activeProfile) }
    val engine by MihomoEngine.state.collectAsState()
    var latencies by remember(activeProfile?.id) { mutableStateOf(emptyMap<String, Int>()) }
    var testingNodes by remember(activeProfile?.id) { mutableStateOf(emptySet<String>()) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val activity = androidx.compose.ui.platform.LocalContext.current

    fun reload() { refreshKey += 1 }
    fun inform(message: String) { scope.launch { snackbar.showSnackbar(message) } }
    suspend fun ensureLatencyController(profile: MihomoProfile): Boolean {
        if (MihomoEngine.state.value.connected) return true
        val result = MihomoEngine.configureProfile(activity, profile)
        if (result.isFailure) {
            inform(result.exceptionOrNull()?.message ?: activity.getString(R.string.locations_test_failed))
            return false
        }
        return true
    }

    val importFile = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        val fileName = runCatching {
                            activity.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                                ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
                        }.getOrNull() ?: "SPEAC profile.yaml"
                        val content = activity.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: error("The selected file could not be opened.")
                        MihomoProfileStore.addLocalProfile(fileName, content)
                    }
                }.onSuccess {
                    reload()
                    inform(activity.getString(R.string.profile_imported))
                }.onFailure { error ->
                    inform(error.message ?: activity.getString(R.string.error_profile_import))
                }
            }
        }
    }

    suspend fun chooseNode(node: MihomoNode): Boolean {
        val profile = MihomoProfileStore.activeProfile() ?: return false
        if (node.groupName.isNullOrBlank()) {
            inform(activity.getString(R.string.location_not_selectable))
            return false
        }
        if (engine.connected) {
            val result = MihomoController.selectProxy(node.groupName, node.name)
            if (result.isFailure) {
                inform(result.exceptionOrNull()?.message ?: activity.getString(R.string.location_switch_failed))
                return false
            }
        }
        MihomoProfileStore.chooseNode(profile.id, node.groupName, node.name)
        reload()
        inform(activity.getString(R.string.location_selected, node.name))
        return true
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 8.dp),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                val destinations = listOf(
                    SpeacPage.Home to R.string.nav_home,
                    SpeacPage.Locations to R.string.nav_locations,
                    SpeacPage.Profiles to R.string.nav_profiles,
                    SpeacPage.Settings to R.string.nav_settings,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().height(64.dp).padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    destinations.forEach { (destination, label) ->
                        val icon = when (destination) {
                            SpeacPage.Home -> Icons.Default.Home
                            SpeacPage.Locations -> Icons.Default.Search
                            SpeacPage.Profiles -> Icons.Default.Storage
                            SpeacPage.Settings -> Icons.Default.Settings
                        }
                        Surface(
                            onClick = { page = destination },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            shape = RoundedCornerShape(14.dp),
                            color = if (page == destination) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent,
                            contentColor = if (page == destination) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = stringResource(label),
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(stringResource(label), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            verticalArrangement = Arrangement.Top,
        ) {
            when (page) {
                SpeacPage.Home -> HomePage(
                    profile = activeProfile,
                    selectedNode = activeProfile?.id?.let { MihomoProfileStore.selectedNode(it) },
                    state = engine,
                    onConnect = {
                        if (engine.connected) onDisconnect()
                        else if (activeProfile == null) page = SpeacPage.Profiles
                        else onConnect(activeProfile.id)
                    },
                    onLocations = { page = SpeacPage.Locations },
                    onProfiles = { page = SpeacPage.Profiles },
                )
                SpeacPage.Locations -> LocationsPage(
                    profile = activeProfile,
                    nodes = nodes,
                    selectedNode = activeProfile?.id?.let { MihomoProfileStore.selectedNode(it) },
                    favorites = activeProfile?.id?.let { MihomoProfileStore.favorites(it) }.orEmpty(),
                    recent = activeProfile?.id?.let { MihomoProfileStore.recentNodes(it) }.orEmpty(),
                    latencies = latencies,
                    testingNodes = testingNodes,
                    latencyAvailable = activeProfile != null && !engine.connecting,
                    onSelect = { node -> scope.launch { chooseNode(node) } },
                    onToggleFavorite = { node -> activeProfile?.let { MihomoProfileStore.toggleFavorite(it.id, node.name); reload() } },
                    onTestNode = { node ->
                        val profileForTest = activeProfile
                        if (profileForTest != null && !engine.connecting && node.name !in testingNodes) {
                            testingNodes = testingNodes + node.name
                            scope.launch {
                                val ready = ensureLatencyController(profileForTest)
                                if (!ready) {
                                    testingNodes = testingNodes - node.name
                                    return@launch
                                }
                                val result = MihomoController.testDelay(node.name)
                                testingNodes = testingNodes - node.name
                                result.onSuccess { delay -> latencies = latencies + (node.name to delay) }
                                    .onFailure { error -> inform(error.message ?: activity.getString(R.string.locations_test_failed)) }
                            }
                        }
                    },
                    onTestAllNodes = {
                        val pending = nodes.filterNot { it.name in testingNodes }
                        val profileForTest = activeProfile
                        if (profileForTest != null && !engine.connecting && pending.isNotEmpty()) {
                            testingNodes = testingNodes + pending.map { it.name }
                            scope.launch {
                                if (!ensureLatencyController(profileForTest)) {
                                    testingNodes = testingNodes - pending.map { it.name }.toSet()
                                    return@launch
                                }
                                val semaphore = Semaphore(4)
                                var succeeded = 0
                                var failed = 0
                                coroutineScope {
                                    pending.map { node ->
                                        async {
                                            semaphore.withPermit {
                                                val result = MihomoController.testDelay(node.name)
                                                result.fold(
                                                    onSuccess = { delay ->
                                                        latencies = latencies + (node.name to delay)
                                                        succeeded++
                                                    },
                                                    onFailure = { failed++ },
                                                )
                                                testingNodes = testingNodes - node.name
                                            }
                                        }
                                    }.awaitAll()
                                }
                                inform(activity.getString(R.string.locations_test_summary, succeeded, failed))
                            }
                        }
                    },
                    onAddProfile = { page = SpeacPage.Profiles },
                )
                SpeacPage.Profiles -> ProfilesPage(
                    profiles = profiles,
                    activeProfile = activeProfile,
                    connected = engine.connected,
                    onImportFile = { importFile.launch(arrayOf("*/*")) },
                    onAddSubscription = { name, url ->
                        scope.launch {
                            runCatching { withContext(Dispatchers.IO) { MihomoProfileStore.addSubscription(name, url) } }
                                .onSuccess { reload(); inform(activity.getString(R.string.profile_imported)) }
                                .onFailure { error -> inform(error.message ?: activity.getString(R.string.error_profile_import)) }
                        }
                    },
                    onRefresh = { profile ->
                        scope.launch {
                            runCatching { withContext(Dispatchers.IO) { MihomoProfileStore.refresh(profile.id) } }
                                .onSuccess { reload(); inform(activity.getString(R.string.profile_updated)) }
                                .onFailure { error -> inform(error.message ?: activity.getString(R.string.profile_update_failed)) }
                        }
                    },
                    onSelect = { profile ->
                        if (engine.connected) inform(activity.getString(R.string.profile_disconnect_before_switch))
                        else { MihomoProfileStore.selectProfile(profile.id); reload(); page = SpeacPage.Home }
                    },
                    onDelete = { profile -> MihomoProfileStore.delete(profile.id); reload() },
                )
                SpeacPage.Settings -> SettingsPage(
                    profile = activeProfile,
                    nodes = nodes,
                    darkMode = darkMode,
                    onDarkModeChange = onDarkModeChange,
                    onLanguageChange = onLanguageChange,
                    onSettingsChanged = { reload() },
                    onOpenVpnSettings = { activity.startActivity(Intent(Settings.ACTION_VPN_SETTINGS)) },
                )
            }
        }
    }
}
