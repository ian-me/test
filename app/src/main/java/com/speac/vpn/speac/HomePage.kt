package com.speac.vpn.speac

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.speac.vpn.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.URL

@Composable
fun HomePage(
    profile: MihomoProfile?,
    selectedNode: String?,
    state: EngineUiState,
    onConnect: () -> Unit,
    onLocations: () -> Unit,
    onProfiles: () -> Unit,
) {
    var currentIp by remember { mutableStateOf<String?>(null) }
    var ipLoading by remember { mutableStateOf(false) }
    var refreshCounter by remember { mutableIntStateOf(0) }

    suspend fun updateIp() {
        ipLoading = true
        currentIp = withContext(Dispatchers.IO) {
            runCatching {
                URL("https://api.ipify.org").openConnection().apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                    setRequestProperty("Accept", "text/plain")
                }.getInputStream().bufferedReader().use { it.readText().trim() }
                    .takeIf { value -> value.matches(Regex("[0-9a-fA-F:.]{3,64}")) }
            }.getOrNull()
        }
        ipLoading = false
    }

    LaunchedEffect(refreshCounter, state.connected) {
        updateIp()
        if (state.connected) {
            delay(60_000)
            refreshCounter++
        }
    }

    val nodes = remember(profile?.id, profile?.updatedAt) { MihomoProfileStore.nodes(profile) }
    val selectedCountry = nodes.firstOrNull { it.name == selectedNode }?.country
    val surface = MaterialTheme.colorScheme.surface
    val outline = MaterialTheme.colorScheme.outline
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val statusText = when {
        state.connected -> stringResource(R.string.speac_status_connected)
        state.connecting -> stringResource(R.string.speac_status_connecting)
        else -> stringResource(R.string.speac_status_ready)
    }
    val statusColor = when {
        state.connected -> MaterialTheme.colorScheme.primary
        state.connecting -> SpeacPalette.amber
        else -> muted
    }
    val pulse by rememberInfiniteTransition(label = "speac-connected-pulse").animateFloat(
        initialValue = 1f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(tween(1500), repeatMode = RepeatMode.Reverse),
        label = "speac-connected-pulse-scale",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "SPEAC",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.8.sp,
                )
                Text(
                    stringResource(R.string.home_connection_title),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, outline),
            ) {
                Text(
                    "MIHOMO",
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    color = muted,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = surface,
            border = BorderStroke(1.dp, outline),
        ) {
            Column(
                modifier = Modifier.padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                    Surface(
                        modifier = Modifier.size(54.dp).graphicsLayer {
                            val scale = if (state.connected) pulse else 1f
                            scaleX = scale
                            scaleY = scale
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(countryEmoji(selectedCountry), fontSize = 27.sp)
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            statusText,
                            color = statusColor,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            selectedNode ?: stringResource(R.string.location_choose_hint),
                            modifier = Modifier.padding(top = 3.dp),
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            profile?.name ?: stringResource(R.string.speac_no_profile),
                            modifier = Modifier.padding(top = 2.dp),
                            color = muted,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(statusColor),
                    )
                }

                Surface(
                    onClick = onConnect,
                    enabled = !state.connecting,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = if (state.connected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                    contentColor = if (state.connected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (state.connecting) {
                            CircularProgressIndicator(Modifier.size(17.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                        } else {
                            Icon(
                                if (state.connected) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Spacer(Modifier.width(7.dp))
                        Text(
                            if (state.connected) stringResource(R.string.speac_disconnect)
                            else if (state.connecting) statusText
                            else stringResource(R.string.speac_connect),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = surface,
            border = BorderStroke(1.dp, outline),
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.home_live_traffic),
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text("MIHOMO", color = muted, style = MaterialTheme.typography.labelSmall, letterSpacing = .8.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    TrafficMetric(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.home_download),
                        arrow = "↓",
                        value = formatTrafficRate(state.downloadBytesPerSecond),
                        accent = Color(0xFF63D597),
                    )
                    TrafficMetric(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.home_upload),
                        arrow = "↑",
                        value = formatTrafficRate(state.uploadBytesPerSecond),
                        accent = Color(0xFF83AFFF),
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = surface,
            border = BorderStroke(1.dp, outline),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp, top = 9.dp, bottom = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.home_public_ip), color = muted, style = MaterialTheme.typography.labelSmall)
                    Text(
                        currentIp ?: if (ipLoading) stringResource(R.string.home_checking) else stringResource(R.string.home_ip_unavailable),
                        modifier = Modifier.padding(top = 3.dp),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(stringResource(R.string.home_ip_source), color = muted, style = MaterialTheme.typography.labelSmall)
                }
                androidx.compose.material3.IconButton(onClick = { refreshCounter++ }) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.home_refresh_ip),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }

        if (!state.error.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SpeacPalette.danger.copy(alpha = .12f),
                border = BorderStroke(1.dp, SpeacPalette.danger.copy(alpha = .35f)),
            ) {
                Text(
                    state.error,
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickActionCard(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.home_quick_location),
                detail = selectedNode ?: stringResource(R.string.location_choose_hint),
                onClick = onLocations,
            )
            QuickActionCard(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.nav_profiles),
                detail = profile?.name ?: stringResource(R.string.home_no_profile_hint),
                onClick = onProfiles,
            )
        }
        Spacer(Modifier.height(5.dp))
    }
}

@Composable
private fun TrafficMetric(
    modifier: Modifier,
    label: String,
    arrow: String,
    value: String,
    accent: Color,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 11.dp)) {
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
            Row(
                modifier = Modifier.padding(top = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(arrow, color = accent, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    value,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    modifier: Modifier,
    title: String,
    detail: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(detail, modifier = Modifier.padding(top = 3.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
        }
    }
}

fun countryEmoji(code: String?): String {
    if (code.isNullOrBlank() || code.length != 2 || !code.all { it in 'A'..'Z' || it in 'a'..'z' }) return "◎"
    val points = code.uppercase().map { 0x1F1E6 + (it.code - 'A'.code) }.toIntArray()
    return String(points, 0, points.size)
}
