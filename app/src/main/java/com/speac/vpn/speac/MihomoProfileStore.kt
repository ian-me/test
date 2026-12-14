package com.speac.vpn.speac

import android.content.Context
import android.net.Uri
import com.speac.vpn.R
import org.json.JSONArray
import org.json.JSONObject
import org.yaml.snakeyaml.LoaderOptions
import org.yaml.snakeyaml.Yaml
import org.yaml.snakeyaml.constructor.SafeConstructor
import org.yaml.snakeyaml.representer.Representer
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** Profile storage and config helpers for the Mihomo-powered SPEAC client. */
data class MihomoProfile(
    val id: String,
    val name: String,
    val path: String,
    val subscriptionUrl: String = "",
    val updatedAt: Long = 0L,
)

data class MihomoNode(
    val name: String,
    val type: String,
    val groupName: String?,
    val country: String,
)

object MihomoProfileStore {
    private const val PREFS = "speac_mihomo"
    private const val PROFILES_KEY = "mihomo_profiles_v1"
    private const val ACTIVE_KEY = "active_profile_v1"
    private const val CONTROLLER_PORT = 29512
    private lateinit var appContext: Context
    private val uidPackageCache = ConcurrentHashMap<Int, String>()

    fun initialize(context: Context) {
        appContext = context.applicationContext
        File(appContext.filesDir, "mihomo/profiles").mkdirs()
    }

    private fun prefs() = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun profiles(): List<MihomoProfile> {
        val json = prefs().getString(PROFILES_KEY, "[]") ?: "[]"
        return runCatching {
            val array = JSONArray(json)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                MihomoProfile(
                    id = item.optString("id"),
                    name = item.optString("name"),
                    path = item.optString("path"),
                    subscriptionUrl = item.optString("url"),
                    updatedAt = item.optLong("updatedAt"),
                ).takeIf { it.id.isNotBlank() && it.path.isNotBlank() }
            }.filter { File(it.path).isFile }
        }.getOrDefault(emptyList())
    }

    fun profile(id: String?): MihomoProfile? = profiles().firstOrNull { it.id == id }

    fun activeProfile(): MihomoProfile? {
        val current = profile(prefs().getString(ACTIVE_KEY, null))
        return current ?: profiles().firstOrNull()
    }

    fun selectProfile(id: String) {
        if (profile(id) != null) prefs().edit().putString(ACTIVE_KEY, id).apply()
    }

    fun addLocalProfile(fileName: String, content: String): MihomoProfile {
        validateConfig(content)
        val cleanName = fileName.substringAfterLast('/').substringBeforeLast('.', fileName)
            .ifBlank { "SPEAC profile" }.take(80)
        return saveProfile(cleanName, content, "")
    }

    suspend fun addSubscription(name: String, subscriptionUrl: String): MihomoProfile {
        val normalized = normalizeSubscriptionUrl(subscriptionUrl.trim())
        require(normalized.startsWith("https://") || normalized.startsWith("http://")) {
            "Enter an http:// or https:// subscription URL."
        }
        val content = download(normalized)
        validateConfig(content)
        return saveProfile(name.trim().ifBlank { hostLabel(normalized) }, content, normalized)
    }

    suspend fun refresh(id: String): MihomoProfile {
        val existing = profile(id) ?: error("Profile not found")
        require(existing.subscriptionUrl.isNotBlank()) { "This is a local profile." }
        val subscriptionUrl = normalizeSubscriptionUrl(existing.subscriptionUrl)
        val content = download(subscriptionUrl)
        validateConfig(content)
        val file = File(existing.path)
        file.writeText(content)
        val updated = existing.copy(subscriptionUrl = subscriptionUrl, updatedAt = System.currentTimeMillis())
        replaceProfile(updated)
        return updated
    }

    fun delete(id: String) {
        val current = profiles()
        val removed = current.firstOrNull { it.id == id }
        removed?.let { File(it.path).delete() }
        saveProfiles(current.filterNot { it.id == id })
        if (prefs().getString(ACTIVE_KEY, null) == id) {
            prefs().edit().putString(ACTIVE_KEY, current.firstOrNull { it.id != id }?.id).apply()
        }
        prefs().edit().remove("selected_node_$id").remove("selected_group_$id")
            .remove("favorite_nodes_$id").remove("recent_nodes_$id")
            .remove("app_node_routes_$id").apply()
    }

    fun nodes(profile: MihomoProfile?): List<MihomoNode> {
        if (profile == null) return emptyList()
        val root = runCatching { loadRoot(File(profile.path).readText()) }.getOrNull() ?: return emptyList()
        val proxies = (root["proxies"] as? List<*>)?.mapNotNull { it as? Map<*, *> }.orEmpty()
        val selectGroups = (root["proxy-groups"] as? List<*>)
            ?.mapNotNull { it as? Map<*, *> }
            ?.filter { (it["type"] as? String).equals("select", ignoreCase = true) }
            .orEmpty()
        val reserved = setOf("DIRECT", "REJECT", "REJECT-DROP", "PASS", "GLOBAL", "COMPATIBLE", "BLOCK")
        return proxies.mapNotNull { proxy ->
            val name = proxy["name"] as? String ?: return@mapNotNull null
            if (name.uppercase() in reserved) return@mapNotNull null
            val group = selectGroups.firstOrNull { group ->
                (group["proxies"] as? List<*>)?.any { it == name } == true
            }?.get("name") as? String
            MihomoNode(
                name = name,
                type = (proxy["type"] as? String).orEmpty(),
                groupName = group,
                country = countryFor(name),
            )
        }.distinctBy { it.name }
    }

    fun selectedNode(profileId: String): String? = prefs().getString("selected_node_$profileId", null)
    fun selectedGroup(profileId: String): String? = prefs().getString("selected_group_$profileId", null)

    fun chooseNode(profileId: String, groupName: String?, nodeName: String) {
        prefs().edit().putString("selected_node_$profileId", nodeName)
            .putString("selected_group_$profileId", groupName).apply()
        val recent = recentNodes(profileId).filterNot { it == nodeName }.toMutableList()
        recent.add(0, nodeName)
        prefs().edit().putString("recent_nodes_$profileId", JSONArray(recent.take(12)).toString()).apply()
    }

    fun isFavorite(profileId: String, nodeName: String): Boolean = favorites(profileId).contains(nodeName)

    fun toggleFavorite(profileId: String, nodeName: String) {
        val favorites = favorites(profileId).toMutableSet()
        if (!favorites.add(nodeName)) favorites.remove(nodeName)
        prefs().edit().putString("favorite_nodes_$profileId", JSONArray(favorites.toList()).toString()).apply()
    }

    fun favorites(profileId: String): Set<String> = readStringList("favorite_nodes_$profileId").toSet()
    fun recentNodes(profileId: String): List<String> = readStringList("recent_nodes_$profileId")

    fun dnsMode(): String = prefs().getString("dns_mode_v1", "cloudflare") ?: "cloudflare"

    fun setDnsMode(mode: String) {
        require(mode in setOf("profile", "cloudflare", "quad9", "google"))
        prefs().edit().putString("dns_mode_v1", mode).apply()
    }

    fun autoConnect(): Boolean = prefs().getBoolean("auto_connect_v1", false)

    fun setAutoConnect(enabled: Boolean) {
        prefs().edit().putBoolean("auto_connect_v1", enabled).apply()
    }

    fun appNodeRoutes(profileId: String): Map<String, String> = runCatching {
        val json = JSONObject(prefs().getString("app_node_routes_$profileId", "{}") ?: "{}")
        buildMap {
            val keys = json.keys()
            while (keys.hasNext()) {
                val packageName = keys.next()
                val nodeName = json.optString(packageName)
                if (packageName.isNotBlank() && nodeName.isNotBlank()) put(packageName, nodeName)
            }
        }
    }.getOrDefault(emptyMap())

    fun setAppNodeRoute(profileId: String, packageName: String, nodeName: String?) {
        val routes = appNodeRoutes(profileId).toMutableMap()
        if (nodeName.isNullOrBlank()) routes.remove(packageName) else routes[packageName] = nodeName
        replaceAppNodeRoutes(profileId, routes)
    }

    fun replaceAppNodeRoutes(profileId: String, routes: Map<String, String>) {
        val json = JSONObject()
        routes.filter { (app, node) -> app.isNotBlank() && node.isNotBlank() }
            .forEach { (app, node) -> json.put(app, node) }
        prefs().edit().putString("app_node_routes_$profileId", json.toString()).apply()
    }

    fun packageNameForUid(uid: Int): String {
        if (uid <= 0) return ""
        return uidPackageCache.computeIfAbsent(uid) { candidate ->
            runCatching {
                appContext.packageManager.getPackagesForUid(candidate)
                    ?.distinct()
                    ?.singleOrNull()
                    .orEmpty()
            }.getOrDefault("")
        }
    }

    fun hasUniqueUid(packageName: String): Boolean = runCatching {
        val uid = appContext.packageManager.getApplicationInfo(packageName, 0).uid
        appContext.packageManager.getPackagesForUid(uid)?.distinct()?.size == 1
    }.getOrDefault(false)

    fun prepareProcessResolver() {
        runCatching {
            appContext.packageManager.getInstalledApplications(0)
                .groupBy { it.uid }
                .forEach { (uid, applications) ->
                    uidPackageCache[uid] = applications.map { it.packageName }.distinct().singleOrNull().orEmpty()
                }
        }
    }

    fun controllerSecret(): String {
        prefs().getString("controller_secret", null)?.let { return it }
        val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val secret = bytes.joinToString("") { "%02x".format(it) }
        prefs().edit().putString("controller_secret", secret).apply()
        return secret
    }

    fun controllerPort(): Int = CONTROLLER_PORT

    fun makeRuntimeConfig(profile: MihomoProfile, selectedGroup: String?, selectedNode: String?): File {
        val root = loadRoot(File(profile.path).readText())
        val tun = (root["tun"] as? Map<*, *>)?.entries
            ?.associate { it.key.toString() to it.value }?.toMutableMap() ?: linkedMapOf()
        tun["enable"] = true
        tun["stack"] = "system"
        tun["auto-route"] = false
        tun["auto-detect-interface"] = true
        tun["strict-route"] = true
        tun["mtu"] = 1400
        tun["dns-hijack"] = listOf("any:53", "tcp://any:53")
        root["tun"] = tun
        val dnsMode = dnsMode()
        if (dnsMode != "profile") {
            val dns = (root["dns"] as? Map<*, *>)?.entries
                ?.associate { it.key.toString() to it.value }?.toMutableMap() ?: linkedMapOf()
            dns["enable"] = true
            val (resolver, bootstrap) = when (dnsMode) {
                "quad9" -> "https://dns.quad9.net/dns-query" to "9.9.9.9"
                "google" -> "https://dns.google/dns-query" to "8.8.8.8"
                else -> "https://dns.cloudflare.com/dns-query" to "1.1.1.1"
            }
            dns["nameserver"] = listOf(resolver)
            dns["default-nameserver"] = listOf(bootstrap)
            root["dns"] = dns
        }
        val knownNodes = nodes(profile).map { it.name }.toSet()
        val appRules = appNodeRoutes(profile.id)
            .filter { (packageName, nodeName) -> packageName.isNotBlank() && nodeName in knownNodes }
            .map { (packageName, nodeName) -> "PROCESS-NAME,$packageName,$nodeName" }
        if (appRules.isNotEmpty()) {
            root["find-process-mode"] = "strict"
            val rules = (root["rules"] as? List<*>)?.toMutableList() ?: mutableListOf()
            root["rules"] = appRules + rules
        }
        root["external-controller"] = "127.0.0.1:$CONTROLLER_PORT"
        root["secret"] = controllerSecret()
        val store = (root["profile"] as? Map<*, *>)?.entries
            ?.associate { it.key.toString() to it.value }?.toMutableMap() ?: linkedMapOf()
        store["store-selected"] = true
        root["profile"] = store
        val selection = JSONObject()
        if (!selectedGroup.isNullOrBlank() && !selectedNode.isNullOrBlank()) {
            selection.put(selectedGroup, selectedNode)
        }
        prefs().edit().putString("last_selected_map", selection.toString()).apply()
        val out = File(appContext.filesDir, "mihomo")
        out.mkdirs()
        val config = File(out, "config.yaml")
        config.writeText(Yaml(DumperOptionsFactory.options()).dump(root))
        return config
    }

    fun lastSelectedMapJson(): String = prefs().getString("last_selected_map", "{}") ?: "{}"

    fun validateConfig(content: String) {
        require(content.isNotBlank()) { "The profile is empty." }
        val root = try {
            loadRoot(content)
        } catch (error: Exception) {
            throw IllegalArgumentException(appContext.getString(R.string.profile_not_mihomo_yaml), error)
        }
        require(root.containsKey("proxies") || root.containsKey("proxy-groups") || root.containsKey("proxy-providers")) {
            appContext.getString(R.string.profile_not_mihomo_yaml)
        }
    }

    private fun loadRoot(content: String): MutableMap<String, Any?> {
        val options = LoaderOptions().apply { codePointLimit = 5_000_000 }
        val loaded = Yaml(SafeConstructor(options)).load<Any?>(content)
        val map = loaded as? Map<*, *> ?: error("The profile is not a YAML mapping.")
        return map.entries.associate { it.key.toString() to it.value }.toMutableMap()
    }

    private fun download(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.setRequestProperty("User-Agent", "ClashMeta/1.19.35")
        connection.setRequestProperty("Accept", "application/yaml, text/yaml, text/plain, */*")
        return connection.useConnection {
            val status = it.responseCode
            if (status !in 200..299) error("Subscription request returned HTTP $status")
            val bytes = it.inputStream.use { stream -> stream.readBytes() }
            require(bytes.size <= 10 * 1024 * 1024) { "Subscription file is larger than 10 MB." }
            String(bytes, Charsets.UTF_8)
        }
    }

    private fun normalizeSubscriptionUrl(url: String): String {
        val uri = Uri.parse(url)
        if (!uri.path.orEmpty().trimEnd('/').endsWith("/api/v1/client/subscribe", ignoreCase = true)) return url

        val parameterNames = uri.queryParameterNames
        val builder = uri.buildUpon().clearQuery()
        parameterNames.filterNot { it == "flag" }.forEach { name ->
            uri.getQueryParameters(name).forEach { value -> builder.appendQueryParameter(name, value) }
        }
        builder.appendQueryParameter("flag", "meta")
        if ("types" !in parameterNames) builder.appendQueryParameter("types", "all")
        return builder.build().toString()
    }

    private inline fun <T> HttpURLConnection.useConnection(block: (HttpURLConnection) -> T): T = try {
        block(this)
    } finally {
        disconnect()
    }

    private fun saveProfile(name: String, content: String, url: String): MihomoProfile {
        val id = UUID.randomUUID().toString()
        val dir = File(appContext.filesDir, "mihomo/profiles").also { it.mkdirs() }
        val file = File(dir, "$id.yaml")
        file.writeText(content)
        val profile = MihomoProfile(id, name, file.absolutePath, url, System.currentTimeMillis())
        saveProfiles(profiles() + profile)
        if (prefs().getString(ACTIVE_KEY, null).isNullOrBlank()) selectProfile(id)
        return profile
    }

    private fun replaceProfile(profile: MihomoProfile) {
        saveProfiles(profiles().map { if (it.id == profile.id) profile else it })
    }

    private fun saveProfiles(profiles: List<MihomoProfile>) {
        val array = JSONArray()
        profiles.forEach { profile ->
            array.put(JSONObject().apply {
                put("id", profile.id)
                put("name", profile.name)
                put("path", profile.path)
                put("url", profile.subscriptionUrl)
                put("updatedAt", profile.updatedAt)
            })
        }
        prefs().edit().putString(PROFILES_KEY, array.toString()).apply()
    }

    private fun readStringList(key: String): List<String> {
        return runCatching {
            val array = JSONArray(prefs().getString(key, "[]") ?: "[]")
            (0 until array.length()).mapNotNull { array.optString(it).takeIf(String::isNotBlank) }
        }.getOrDefault(emptyList())
    }

    private fun hostLabel(url: String): String = runCatching { Uri.parse(url).host ?: "Subscription" }
        .getOrDefault("Subscription")

    private fun countryFor(name: String): String {
        val normalized = name.lowercase()
        return when {
            listOf("jp", "japan", "日本", "東京", "大阪", "日本国").any(normalized::contains) -> "JP"
            listOf("kr", "korea", "한국", "서울", "대한민국").any(normalized::contains) -> "KR"
            listOf("us", "usa", "united states", "美国", "미국").any(normalized::contains) -> "US"
            listOf("hk", "hong kong", "香港", "홍콩").any(normalized::contains) -> "HK"
            listOf("sg", "singapore", "新加坡", "싱가포르").any(normalized::contains) -> "SG"
            listOf("tw", "taiwan", "台湾", "대만").any(normalized::contains) -> "TW"
            listOf("nl", "netherlands", "荷兰", "네덜란드").any(normalized::contains) -> "NL"
            listOf("de", "germany", "德国", "독일").any(normalized::contains) -> "DE"
            else -> ""
        }
    }

    private object DumperOptionsFactory {
        fun options(): org.yaml.snakeyaml.DumperOptions = org.yaml.snakeyaml.DumperOptions().apply {
            defaultFlowStyle = org.yaml.snakeyaml.DumperOptions.FlowStyle.BLOCK
            isPrettyFlow = true
            isAllowUnicode = true
            indent = 2
            width = 120
        }
    }
}
