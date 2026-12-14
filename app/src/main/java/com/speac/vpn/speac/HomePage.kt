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

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(listOf(SpeacPalette.violet, Color(0xFF087A59)))),
                contentAlignment = Alignment.Center,
            ) {
                Text("S", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("SPEAC", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                Text(stringResource(R.string.home_brand_line), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.5.sp)
            }
            Surface(shape = RoundedCornerShape(99.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = .35f))) {
                Text("MIHOMO", modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(30.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = .38f)),
        ) {
            Box(
                modifier = Modifier.fillMaxWidth()
                    .background(Brush.linearGradient(listOf(Color(0xFF0A2118), MaterialTheme.colorScheme.surface, Color(0xFF111D18))))
                    .padding(horizontal = 22.dp, vertical = 22.dp),
            ) {
                val pulse by rememberInfiniteTransition(label = "speac-vpn-pulse").animateFloat(
                    initialValue = .94f,
                    targetValue = 1.06f,
                    animationSpec = infiniteRepeatable(tween(1900), repeatMode = RepeatMode.Reverse),
                    label = "speac-vpn-pulse-scale",
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.home_connection_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (state.connected) stringResource(R.string.speac_status_connected) else if (state.connecting) stringResource(R.string.speac_status_connecting) else stringResource(R.string.speac_status_ready),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (state.connected) SpeacPalette.mint else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Box(Modifier.size(9.dp).background(if (state.connected) SpeacPalette.mint else SpeacPalette.muted.copy(alpha = .55f), CircleShape))
                    }
                    Spacer(Modifier.height(18.dp))
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(190.dp)) {
                        Box(
                            modifier = Modifier.size(174.dp).graphicsLayer {
                                scaleX = if (state.connected) pulse else 1f
                                scaleY = if (state.connected) pulse else 1f
                                alpha = if (state.connected) .32f else .17f
                            }.border(1.dp, SpeacPalette.violet.copy(alpha = .72f), CircleShape),
                        )
                        Box(Modifier.size(145.dp).border(1.dp, SpeacPalette.violet.copy(alpha = .16f), CircleShape))
                        Surface(
                            onClick = onConnect,
                            enabled = !state.connecting,
                            shape = CircleShape,
                            color = if (state.connected) Color(0xFF18352B) else SpeacPalette.violet,
                            contentColor = if (state.connected) SpeacPalette.danger else Color(0xFF032519),
                            shadowElevation = 18.dp,
                            modifier = Modifier.size(116.dp),
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                if (state.connecting) {
                                    CircularProgressIndicator(Modifier.size(31.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.5.dp)
                                } else {
                                    Icon(if (state.connected) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(34.dp))
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    if (state.connected) stringResource(R.string.speac_disconnect) else if (state.connecting) stringResource(R.string.speac_status_connecting) else stringResource(R.string.speac_connect),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(13.dp))
                    Text(
                        text = profile?.name ?: stringResource(R.string.speac_no_profile),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = selectedNode ?: stringResource(R.string.location_choose_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(12.dp))
                    Surface(onClick = onLocations, shape = RoundedCornerShape(99.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .9f)) {
                        Row(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text(stringResource(R.string.home_quick_location), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                            Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        if (!state.error.isNullOrBlank()) {
            Surface(shape = RoundedCornerShape(16.dp), color = SpeacPalette.danger.copy(alpha = .12f), border = BorderStroke(1.dp, SpeacPalette.danger.copy(alpha = .35f))) {
                Text(state.error, modifier = Modifier.fillMaxWidth().padding(14.dp), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            MetricCard(
                modifier = Modifier.weight(1f),
                eyebrow = stringResource(R.string.home_public_ip),
                value = currentIp ?: if (ipLoading) stringResource(R.string.home_checking) else stringResource(R.string.home_ip_unavailable),
                detail = stringResource(R.string.home_ip_source),
                accent = SpeacPalette.violet,
                trailing = {
                    androidx.compose.material3.IconButton(onClick = { refreshCounter++ }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.home_refresh_ip), modifier = Modifier.size(18.dp))
                    }
                },
            )
            MetricCard(
                modifier = Modifier.weight(1f),
                eyebrow = stringResource(R.string.home_live_traffic),
                value = "↓ ${formatTrafficRate(state.downloadBytesPerSecond)}",
                detail = "↑ ${formatTrafficRate(state.uploadBytesPerSecond)}",
                accent = SpeacPalette.mint,
            )
        }

        Surface(
            onClick = if (profile == null) onProfiles else onLocations,
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = .38f)),
        ) {
            Row(Modifier.fillMaxWidth().padding(17.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(SpeacPalette.violet.copy(alpha = .14f)), contentAlignment = Alignment.Center) {
                    Text(if (selectedNode.isNullOrBlank()) "＋" else countryEmoji(MihomoProfileStore.nodes(profile).firstOrNull { it.name == selectedNode }?.country), color = SpeacPalette.violet, fontSize = 20.sp)
                }
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.home_location_label), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(selectedNode ?: stringResource(R.string.location_choose_hint), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(profile?.name ?: stringResource(R.string.home_no_profile_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 25.sp)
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
        shape = RoundedCornerShape(21.dp),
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

fun countryEmoji(code: String?): String {
    if (code.isNullOrBlank() || code.length != 2) return "◎"
    val points = code.uppercase().map { 0x1F1E6 + (it.code - 'A'.code) }
    return String(points.map(Int::toChar).toCharArray())
}
