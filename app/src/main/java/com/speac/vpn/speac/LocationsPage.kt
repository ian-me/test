package com.speac.vpn.speac

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.speac.vpn.R

private enum class LocationFilter { All, Favorites, Recent }
private enum class LocationSort { Recommended, Name, Protocol, Latency }

@Composable
fun LocationsPage(
    profile: MihomoProfile?,
    nodes: List<MihomoNode>,
    selectedNode: String?,
    favorites: Set<String>,
    recent: List<String>,
    latencies: Map<String, Int>,
    testingNodes: Set<String>,
    latencyAvailable: Boolean,
    onSelect: (MihomoNode) -> Unit,
    onToggleFavorite: (MihomoNode) -> Unit,
    onTestNode: (MihomoNode) -> Unit,
    onTestAllNodes: () -> Unit,
    onAddProfile: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(LocationFilter.All) }
    var sort by rememberSaveable { mutableStateOf(LocationSort.Recommended) }
    var sortMenu by remember { mutableStateOf(false) }
    val searchSurface = MaterialTheme.colorScheme.surfaceVariant
    val searchText = MaterialTheme.colorScheme.onSurface
    val visible = remember(nodes, query, filter, sort, favorites, recent, latencies) {
        val searched = nodes.filter { node ->
            (query.isBlank() || node.name.contains(query, ignoreCase = true) || node.type.contains(query, ignoreCase = true) || node.country.contains(query, ignoreCase = true)) &&
                when (filter) {
                    LocationFilter.All -> true
                    LocationFilter.Favorites -> favorites.contains(node.name)
                    LocationFilter.Recent -> recent.contains(node.name)
                }
        }
        when (sort) {
            LocationSort.Recommended -> searched.sortedWith(compareByDescending<MihomoNode> { favorites.contains(it.name) }.thenBy { recent.indexOf(it.name).let { i -> if (i < 0) Int.MAX_VALUE else i } }.thenBy { it.name.lowercase() })
            LocationSort.Name -> searched.sortedBy { it.name.lowercase() }
            LocationSort.Protocol -> searched.sortedWith(compareBy<MihomoNode> { it.type.lowercase() }.thenBy { it.name.lowercase() })
            LocationSort.Latency -> searched.sortedWith(compareBy<MihomoNode> { latencies[it.name] ?: Int.MAX_VALUE }.thenBy { it.name.lowercase() })
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 10.dp, bottom = 9.dp)) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.locations_eyebrow), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, letterSpacing = 1.4.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.title_locations), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = profile?.name?.let { stringResource(R.string.locations_profile_count, it, nodes.size) } ?: stringResource(R.string.locations_import_first),
                modifier = Modifier.padding(top = 3.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(46.dp),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.locations_search_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = stringResource(R.string.locations_search_hint), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp)) },
            shape = RoundedCornerShape(14.dp),
            textStyle = MaterialTheme.typography.bodySmall.copy(color = searchText),
            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(unfocusedContainerColor = searchSurface, focusedContainerColor = searchSurface, unfocusedBorderColor = MaterialTheme.colorScheme.outline, focusedBorderColor = MaterialTheme.colorScheme.primary, unfocusedTextColor = searchText, focusedTextColor = searchText),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            FilterChip(selected = filter == LocationFilter.All, onClick = { filter = LocationFilter.All }, shape = RoundedCornerShape(6.dp), label = { Text(stringResource(R.string.locations_filter_all)) })
            FilterChip(selected = filter == LocationFilter.Favorites, onClick = { filter = LocationFilter.Favorites }, shape = RoundedCornerShape(6.dp), label = { Text(stringResource(R.string.locations_filter_favorites)) })
            FilterChip(selected = filter == LocationFilter.Recent, onClick = { filter = LocationFilter.Recent }, shape = RoundedCornerShape(6.dp), label = { Text(stringResource(R.string.locations_filter_recent)) })
            Spacer(Modifier.weight(1f))
            Box {
                IconButton(onClick = { sortMenu = true }) { Icon(Icons.Default.SwapVert, contentDescription = stringResource(R.string.locations_sort)) }
                DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.locations_sort_recommended)) }, onClick = { sort = LocationSort.Recommended; sortMenu = false })
                    DropdownMenuItem(text = { Text(stringResource(R.string.locations_sort_name)) }, onClick = { sort = LocationSort.Name; sortMenu = false })
                    DropdownMenuItem(text = { Text(stringResource(R.string.locations_sort_protocol)) }, onClick = { sort = LocationSort.Protocol; sortMenu = false })
                    DropdownMenuItem(text = { Text(stringResource(R.string.locations_sort_latency)) }, onClick = { sort = LocationSort.Latency; sortMenu = false })
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(if (latencyAvailable) R.string.locations_latency_http_hint else R.string.locations_latency_requires_connection),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            androidx.compose.material3.Button(
                onClick = onTestAllNodes,
                enabled = latencyAvailable && testingNodes.isEmpty() && nodes.isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(stringResource(R.string.locations_test_all), style = MaterialTheme.typography.labelMedium)
            }
        }

        when {
            profile == null -> EmptyLocations(text = stringResource(R.string.locations_no_profile), action = stringResource(R.string.profile_add), onClick = onAddProfile)
            nodes.isEmpty() -> EmptyLocations(text = stringResource(R.string.locations_no_nodes), action = stringResource(R.string.profile_manage), onClick = onAddProfile)
            visible.isEmpty() -> EmptyLocations(text = stringResource(R.string.locations_no_matches), action = stringResource(R.string.locations_filter_all), onClick = { query = ""; filter = LocationFilter.All })
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(1.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 14.dp),
            ) {
                        items(visible, key = { it.name }) { node ->
                            val selected = selectedNode == node.name
                            val testing = node.name in testingNodes
                            Surface(
                        onClick = { if (node.groupName != null) onSelect(node) },
                        enabled = node.groupName != null,
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary.copy(alpha = .55f) else MaterialTheme.colorScheme.outline.copy(alpha = .35f)),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 7.dp, end = 3.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(shape = CircleShape, color = Color.Transparent, modifier = Modifier.size(25.dp)) {
                                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                    Text(countryEmoji(node.country), fontSize = 18.sp)
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(node.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = listOfNotNull(node.country.ifBlank { null }, node.type.ifBlank { null }).joinToString(" · ").ifBlank { stringResource(R.string.locations_node) },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (node.groupName == null) Text(stringResource(R.string.location_not_selectable_short), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                }
                                if (selected) Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            TextButton(
                                onClick = { onTestNode(node) },
                                enabled = latencyAvailable && !testing,
                                contentPadding = PaddingValues(horizontal = 5.dp, vertical = 3.dp),
                            ) {
                                if (testing) {
                                    CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 2.dp)
                                } else {
                                    val latency = latencies[node.name]
                                    Text(
                                        text = if (latency == null) stringResource(R.string.locations_test_latency) else stringResource(R.string.locations_latency_ms, latency),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = if (latency != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                            TextButton(onClick = { onToggleFavorite(node) }, contentPadding = PaddingValues(horizontal = 5.dp, vertical = 3.dp)) {
                                Text(if (favorites.contains(node.name)) "★" else "☆", color = if (favorites.contains(node.name)) SpeacPalette.amber else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 17.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyLocations(text: String, action: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 30.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("◎", color = MaterialTheme.colorScheme.primary, fontSize = 38.sp)
        Spacer(Modifier.height(12.dp))
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))
        androidx.compose.material3.Button(onClick = onClick, shape = RoundedCornerShape(14.dp)) { Text(action) }
    }
}
