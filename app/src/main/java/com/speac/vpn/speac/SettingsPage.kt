package com.speac.vpn.speac

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.speac.vpn.BuildConfig
import com.speac.vpn.R
import java.util.Locale

private data class RouteableApp(val packageName: String, val label: String)

@Composable
fun SettingsPage(
    profile: MihomoProfile?,
    nodes: List<MihomoNode>,
    darkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    onLanguageChange: (String) -> Unit,
    onSettingsChanged: () -> Unit,
    onOpenVpnSettings: () -> Unit,
) {
    val context = LocalContext.current
    val pageBackground = if (darkMode) SpeacPalette.dark else SpeacPalette.light
    var languageMenu by remember { mutableStateOf(false) }
    var dnsMenu by remember { mutableStateOf(false) }
    var showAppRoutes by remember { mutableStateOf(false) }
    var dnsMode by remember { mutableStateOf(MihomoProfileStore.dnsMode()) }
    var autoConnect by remember { mutableStateOf(MihomoProfileStore.autoConnect()) }
    var appRoutes by remember(profile?.id) {
        mutableStateOf(profile?.id?.let { MihomoProfileStore.appNodeRoutes(it) }.orEmpty())
    }
    val activeTag = AppCompatDelegate.getApplicationLocales().toLanguageTags().ifBlank { "ko" }.substringBefore('-')
    val languages = listOf("ko" to "한국어", "en" to "English", "zh" to "简体中文", "ar" to "العربية")
    val dnsOptions = listOf(
        "profile" to stringResource(R.string.settings_dns_profile),
        "cloudflare" to stringResource(R.string.settings_dns_cloudflare),
        "quad9" to stringResource(R.string.settings_dns_quad9),
        "google" to stringResource(R.string.settings_dns_google),
    )
    val routeableApps = remember(context) {
        runCatching {
            val packageManager = context.packageManager
            packageManager.getInstalledApplications(0)
                .asSequence()
                .filter { it.packageName != context.packageName }
                .filter { packageManager.getLaunchIntentForPackage(it.packageName) != null }
                .filter { MihomoProfileStore.hasUniqueUid(it.packageName) }
                .map { app ->
                    RouteableApp(app.packageName, packageManager.getApplicationLabel(app).toString())
                }
                .sortedBy { it.label.lowercase(Locale.getDefault()) }
                .toList()
        }.getOrDefault(emptyList())
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).background(pageBackground).padding(horizontal = 18.dp, vertical = 15.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.settings_eyebrow), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, letterSpacing = 1.6.sp, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.nav_settings), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)

        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.theme_dark_mode), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.theme_dark_mode_summary), modifier = Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = darkMode, onCheckedChange = onDarkModeChange)
            }
        }

        Surface(
            onClick = { languageMenu = !languageMenu },
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp)) {
                Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(languages.firstOrNull { it.first == activeTag }?.second ?: "한국어", modifier = Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
        if (languageMenu) {
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Column(Modifier.fillMaxWidth().padding(8.dp)) {
                    languages.forEach { (tag, label) ->
                        TextButton(onClick = { languageMenu = false; onLanguageChange(tag) }, modifier = Modifier.fillMaxWidth()) {
                            Text(label, modifier = Modifier.weight(1f), color = if (tag == activeTag) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                            if (tag == activeTag) Text("✓", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        Box {
            Surface(
                onClick = { dnsMenu = !dnsMenu },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp)) {
                    Text(stringResource(R.string.settings_dns), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(dnsOptions.firstOrNull { it.first == dnsMode }?.second ?: dnsOptions[1].second, modifier = Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.settings_dns_reconnect), modifier = Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            DropdownMenu(expanded = dnsMenu, onDismissRequest = { dnsMenu = false }) {
                dnsOptions.forEach { (mode, label) ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        onClick = {
                            dnsMode = mode
                            MihomoProfileStore.setDnsMode(mode)
                            dnsMenu = false
                            onSettingsChanged()
                        },
                    )
                }
            }
        }

        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_auto_connect), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.settings_auto_connect_summary), modifier = Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = autoConnect, onCheckedChange = {
                    autoConnect = it
                    MihomoProfileStore.setAutoConnect(it)
                })
            }
        }

        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp)) {
                Text(stringResource(R.string.settings_app_routes), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    if (profile == null) stringResource(R.string.settings_app_routes_no_profile)
                    else stringResource(R.string.settings_app_routes_count, appRoutes.size),
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(stringResource(R.string.settings_app_routes_summary), modifier = Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(
                    onClick = { showAppRoutes = true },
                    enabled = profile != null && nodes.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    shape = RoundedCornerShape(14.dp),
                ) { Text(stringResource(R.string.settings_configure_apps)) }
            }
        }

        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp)) {
                Text(stringResource(R.string.settings_kill_switch), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(stringResource(R.string.settings_kill_switch_summary), modifier = Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = onOpenVpnSettings, modifier = Modifier.fillMaxWidth().padding(top = 10.dp), shape = RoundedCornerShape(14.dp)) {
                    Text(stringResource(R.string.settings_open_vpn_settings))
                }
            }
        }

        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp)) {
                Text(stringResource(R.string.settings_engine), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.sp)
                Spacer(Modifier.height(7.dp))
                Text("Mihomo · 1.19.35", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.settings_engine_description), modifier = Modifier.padding(top = 5.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp)) {
                Text(stringResource(R.string.settings_about), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.sp)
                Spacer(Modifier.height(7.dp))
                Text("SPEAC ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("com.speac.vpn · Android ARM64", modifier = Modifier.padding(top = 3.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(R.string.settings_profile_note), modifier = Modifier.padding(top = 10.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (showAppRoutes && profile != null) {
        AppNodeRoutingDialog(
            apps = routeableApps,
            nodes = nodes.map { it.name }.distinct().sorted(),
            initialRoutes = appRoutes,
            onDismiss = { showAppRoutes = false },
            onSave = { updated ->
                MihomoProfileStore.replaceAppNodeRoutes(profile.id, updated)
                appRoutes = updated
                showAppRoutes = false
                onSettingsChanged()
            },
        )
    }
}

@Composable
private fun AppNodeRoutingDialog(
    apps: List<RouteableApp>,
    nodes: List<String>,
    initialRoutes: Map<String, String>,
    onDismiss: () -> Unit,
    onSave: (Map<String, String>) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var routes by remember(initialRoutes) { mutableStateOf(initialRoutes) }
    val visibleApps = remember(apps, query) {
        apps.filter { query.isBlank() || it.label.contains(query, true) || it.packageName.contains(query, true) }
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().heightIn(max = 650.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                Text(stringResource(R.string.settings_app_routes), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.settings_app_routes_dialog_summary), modifier = Modifier.padding(top = 5.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    singleLine = true,
                    label = { Text(stringResource(R.string.settings_app_search)) },
                    shape = RoundedCornerShape(14.dp),
                )
                if (apps.isEmpty()) {
                    Text(stringResource(R.string.settings_no_routeable_apps), modifier = Modifier.padding(vertical = 18.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn(Modifier.weight(1f).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        items(visibleApps, key = { it.packageName }) { app ->
                            AppNodeRouteRow(
                                app = app,
                                nodes = nodes,
                                selectedNode = routes[app.packageName],
                                onSelect = { node ->
                                    routes = routes.toMutableMap().apply {
                                        if (node == null) remove(app.packageName) else put(app.packageName, node)
                                    }
                                },
                            )
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 9.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.action_cancel)) }
                    Button(onClick = { onSave(routes) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text(stringResource(R.string.settings_save_routes)) }
                }
            }
        }
    }
}

@Composable
private fun AppNodeRouteRow(
    app: RouteableApp,
    nodes: List<String>,
    selectedNode: String?,
    onSelect: (String?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .52f)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = .14f)) {
                Text(app.label.take(1).uppercase(), modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.weight(1f)) {
                Text(app.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box {
                OutlinedButton(onClick = { expanded = true }, modifier = Modifier.widthIn(max = 150.dp), shape = RoundedCornerShape(14.dp)) {
                    Text(selectedNode ?: stringResource(R.string.settings_route_default), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.settings_route_default)) }, onClick = { onSelect(null); expanded = false })
                    nodes.forEach { node ->
                        DropdownMenuItem(text = { Text(node, maxLines = 1, overflow = TextOverflow.Ellipsis) }, onClick = { onSelect(node); expanded = false })
                    }
                }
            }
        }
    }
}
