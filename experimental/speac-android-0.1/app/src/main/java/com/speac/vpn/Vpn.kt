package com.speac.vpn
import android.app.*
import android.content.Intent
import android.net.*
import org.json.*
import java.net.InetSocketAddress

class Vpn : VpnService(), core.Resolver {
  companion object { @Volatile var state = 0; /* 0 해제, 1 연결 중, 2 연결됨 */ @Volatile var since = 0L; @Volatile var base = 0L; @Volatile var error = ""; const val SECRET_KEY = "secret" }
  override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
    if (i?.action == "stop") { stop(); return START_NOT_STICKY }
    if (state != 0) return START_STICKY
    error = ""
    getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("v", "VPN", NotificationManager.IMPORTANCE_LOW))
    startForeground(1, Notification.Builder(this, "v").setSmallIcon(android.R.drawable.ic_lock_lock).setContentTitle("SPEAC 연결 중").build())
    val tun = Builder().setSession("SPEAC").setMtu(9000).addAddress("172.19.0.1", 30)
      .addRoute("0.0.0.0", 0).addRoute("::", 0).addAddress("fdfe:dcba:9876::1", 126)
      .addDnsServer("172.19.0.2").addDisallowedApplication(packageName).establish()
    if (tun == null) { stop(); return START_NOT_STICKY }
    state = 1
    val fd = tun.detachFd()
    Thread {
      var e = core.Core.start(filesDir.path, config(fd), this)
      if (e.isNotEmpty()) runCatching { android.os.ParcelFileDescriptor.adoptFd(fd).close() } else e = verify()
      if (state != 1) return@Thread
      if (e.isEmpty()) { since = System.currentTimeMillis(); base = runCatching { JSONObject(Api.call(this, "/connections")).getLong("downloadTotal") }.getOrDefault(0L); state = 2 } else { error = e; stop() }
    }.start()
    return START_STICKY
  }
  private fun stop() { core.Core.stop(); state = 0; stopForeground(STOP_FOREGROUND_REMOVE); stopSelf() }
  override fun onRevoke() = stop()
  override fun owner(proto: Int, src: String, sport: Int, dst: String, dport: Int): String = runCatching {
    val uid = getSystemService(ConnectivityManager::class.java)
      .getConnectionOwnerUid(proto, InetSocketAddress(src, sport), InetSocketAddress(dst, dport))
    packageManager.getPackagesForUid(uid)?.firstOrNull() ?: ""
  }.getOrDefault("")

  // 노드 로딩과 실제 통신이 확인돼야 '연결됨'
  private fun verify(): String {
    repeat(10) {
      if (state != 1) return ""
      val ok = runCatching {
        val g = JSONObject(Api.call(this, "/proxies/SPEAC"))
        g.getString("now") != "COMPATIBLE" && JSONObject(Api.call(this, "/proxies/" + Api.enc(g.getString("now")) + "/delay?" + Api.TEST)).getInt("delay") > 0
      }.getOrDefault(false)
      if (ok) return ""
      Thread.sleep(1500)
    }
    return "연결 실패: 구독에서 노드를 못 읽었거나 선택한 노드가 응답하지 않습니다. Clash YAML 또는 URI(Base64) 구독인지 확인하세요."
  }

  private fun config(fd: Int): String {
    val p = getSharedPreferences("s", 0)
    fun arr(vararg a: Any) = JSONArray(a.toList())
    fun obj(vararg a: Pair<String, Any>) = JSONObject(a.toMap())
    val groups = arr(obj("name" to "SPEAC", "type" to "select", "use" to arr("sub")))
    val rules = JSONArray()
    // 한 줄 = 종류,대상,노드이름
    p.getString("rules", "")!!.lines().filter { it.isNotBlank() }.forEachIndexed { n, line ->
      val (type, target, node) = line.split(",", limit = 3)
      val safe = node.replace(Regex("""[\\.^$|?*+()\[\]{}]""")) { "\\" + it.value }
      groups.put(obj("name" to "R$n", "type" to "select", "use" to arr("sub"), "filter" to "^$safe$"))
      rules.put("$type,$target,R$n")
    }
    rules.put("MATCH,SPEAC")
    return obj("mixed-port" to 7890, "mode" to "rule", "ipv6" to true, "find-process-mode" to "always",
      "external-controller" to "127.0.0.1:9090", "secret" to p.getString(SECRET_KEY, "")!!,
      "profile" to obj("store-selected" to true),
      "tun" to obj("enable" to true, "stack" to "gvisor", "file-descriptor" to fd, "inet4-address" to arr("172.19.0.1/30"), "auto-route" to false,
        "auto-detect-interface" to false, "dns-hijack" to arr("any:53")),
      "dns" to obj("enable" to true, "enhanced-mode" to "redir-host", "nameserver" to arr("https://1.1.1.1/dns-query", "https://8.8.8.8/dns-query")),
      "sniffer" to obj("enable" to true, "sniff" to obj("TLS" to obj("ports" to arr(443)), "HTTP" to obj("ports" to arr(80)))),
      "proxy-providers" to obj("sub" to obj("type" to "http", "url" to p.getString("url", "")!!, "path" to "./sub.yaml", "interval" to 3600)),
      "proxy-groups" to groups, "rules" to rules).toString()
  }
}
