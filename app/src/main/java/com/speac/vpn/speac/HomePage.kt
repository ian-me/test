package com.speac.vpn.speac

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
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
    val context = LocalContext.current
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
    val pageBg = MaterialTheme.colorScheme.background
    val cardBg = MaterialTheme.colorScheme.surface
    val softText = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier.fillMaxSize().background(pageBg).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp),
        verticalArrangement = Arrangement.spacedBy(17.dp),
    ) {
        Spacer(Modifier.height(5.dp))
        Text("SPEAC", color = MaterialTheme.colorScheme.primary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
        Text(stringResource(R.string.home_connection_title), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            val pulse by rememberInfiniteTransition(label = "speac-vpn-pulse").animateFloat(
                initialValue = .98f, targetValue = 1.02f,
                animationSpec = infiniteRepeatable(tween(1900), repeatMode = RepeatMode.Reverse),
                label = "speac-vpn-pulse-scale",
            )
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(132.dp)) {
                Box(Modifier.size(126.dp).graphicsLayer {
                    scaleX = if (state.connected) pulse else 1f
                    scaleY = if (state.connected) pulse else 1f
                    alpha = if (state.connected) .35f else .12f
                }.border(1.dp, MaterialTheme.colorScheme.primary, CircleShape))
                Surface(onClick = onConnect, enabled = !state.connecting, shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.size(108.dp)) {
                    Box(contentAlignment = Alignment.Center) { Text(countryEmoji(selectedCountry), fontSize = 58.sp) }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(selectedNode ?: stringResource(R.string.location_choose_hint), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(profile?.name ?: stringResource(R.string.speac_no_profile), color = softText, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(7.dp).background(if (state.connected) MaterialTheme.colorScheme.primary else if (state.connecting) Color(0xFFFFC857) else MaterialTheme.colorScheme.onSurfaceVariant, CircleShape))
                Text(if (state.connected) stringResource(R.string.speac_status_connected) else if (state.connecting) stringResource(R.string.speac_status_connecting) else stringResource(R.string.speac_status_ready), color = if (state.connected) MaterialTheme.colorScheme.primary else softText, style = MaterialTheme.typography.labelSmall)
            }
        }

        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = cardBg), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
            Column(Modifier.padding(horizontal = 15.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricLine(stringResource(R.string.home_public_ip), currentIp ?: if (ipLoading) stringResource(R.string.home_checking) else stringResource(R.string.home_ip_unavailable), stringResource(R.string.home_ip_source)) {
                    androidx.compose.material3.IconButton(onClick = { refreshCounter++ }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.home_refresh_ip), modifier = Modifier.size(17.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                }
                androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                MetricLine(stringResource(R.string.home_live_traffic), "↓ ${formatTrafficRate(state.downloadBytesPerSecond)}", "↑ ${formatTrafficRate(state.uploadBytesPerSecond)}")
            }
        }
        if (!state.error.isNullOrBlank()) {
            Surface(shape = RoundedCornerShape(8.dp), color = SpeacPalette.danger.copy(alpha = .12f), border = BorderStroke(1.dp, SpeacPalette.danger.copy(alpha = .35f))) {
                Text(state.error, modifier = Modifier.fillMaxWidth().padding(12.dp), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(onClick = onConnect, enabled = !state.connecting, modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp), color = if (state.connected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary, contentColor = if (state.connected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary) {
                Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    if (state.connecting) CircularProgressIndicator(Modifier.size(16.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                    else Icon(if (state.connected) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(if (state.connected) stringResource(R.string.speac_disconnect) else if (state.connecting) stringResource(R.string.speac_status_connecting) else stringResource(R.string.speac_connect), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
            Surface(onClick = onLocations, modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.primary, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.home_quick_location), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(5.dp)); Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(15.dp))
                }
            }
        }
        Surface(onClick = onProfiles, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
            Row(Modifier.padding(horizontal = 13.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("◉", color = MaterialTheme.colorScheme.primary, fontSize = 17.sp)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.home_location_label), color = softText, style = MaterialTheme.typography.labelSmall)
                    Text(profile?.name ?: stringResource(R.string.home_no_profile_hint), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text("›", color = softText, fontSize = 22.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun MetricCard(
    modifier: Modifier,
    eyebrow: String,
    value: String,
    detail: String,
    accent: Color,
    trailing: (@Composable () -> Unit)? = null,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = .34f)),
    ) {
        Column(Modifier.padding(15.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(eyebrow, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = .7.sp)
                trailing?.invoke()
            }
            Spacer(Modifier.height(7.dp))
            Text(value, color = accent, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text(detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MetricLine(label: String, value: String, detail: String, trailing: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.height(3.dp))
            Text(value, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing?.invoke()
    }
}

fun countryEmoji(code: String?): String {
    if (code.isNullOrBlank() || code.length != 2 || !code.all { it in 'A'..'Z' || it in 'a'..'z' }) return "◎"
    val points = code.uppercase().map { 0x1F1E6 + (it.code - 'A'.code) }.toIntArray()
    return String(points, 0, points.size)
}
