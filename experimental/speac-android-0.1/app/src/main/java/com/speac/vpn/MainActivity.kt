package com.speac.vpn
import android.content.Intent
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import android.net.VpnService
import android.os.Bundle
import androidx.activity.*
import androidx.activity.compose.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import org.json.JSONObject
import java.net.*

val Bg = Color(0xFF151515); val Card = Color(0xFF1F1E21); val Coral = Color(0xFFEE6352); val Green = Color(0xFF3DF58A); val Warn = Color(0xFFFFB454)

class MainActivity : ComponentActivity() {
  private val prefs by lazy { getSharedPreferences("s", 0) }
  private val ask = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { if (it.resultCode == RESULT_OK) start() }
  private fun start() { startForegroundService(Intent(this, Vpn::class.java)) }
  private fun toggle() {
    if (Vpn.state == 0 && prefs.getString("url", "")!!.isBlank()) { Vpn.error = "Settings에서 구독 URL을 먼저 등록하세요."; return }
    if (Vpn.state != 0) startService(Intent(this, Vpn::class.java).setAction("stop"))
    else VpnService.prepare(this)?.let { ask.launch(it) } ?: start()
  }
  private fun http(url: String, method: String = "GET", body: String? = null, proxy: Proxy = Proxy.NO_PROXY): String {
    val c = URL(url).openConnection(proxy) as HttpURLConnection
    c.requestMethod = method; c.connectTimeout = 8000; c.readTimeout = 8000
    if (url.startsWith("http://127.")) c.setRequestProperty("Authorization", "Bearer " + prefs.getString("secret", ""))
    else c.setRequestProperty("User-Agent", "curl/8.0")
    body?.let { c.doOutput = true; c.outputStream.write(it.toByteArray()) }
    return if (c.responseCode == 204) "" else c.inputStream.bufferedReader().readText()
  }
  override fun onCreate(b: Bundle?) {
    super.onCreate(b)
    if (!prefs.contains("secret")) prefs.edit().putString("secret", java.util.UUID.randomUUID().toString()).apply()
    setContent { MaterialTheme(darkColorScheme(primary = Green, onPrimary = Bg, background = Bg, surface = Card)) { App() } }
  }

  @Composable fun App() {
    var tab by remember { mutableIntStateOf(0) }  // 0 홈, 1 노드, 2 분할, 3 설정, 4 지원
    var st by remember { mutableIntStateOf(Vpn.state) }
    var now by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { while (true) { st = Vpn.state; now = System.currentTimeMillis(); delay(500) } }
    BackHandler(tab != 0) { tab = 0 }
    Box(Modifier.fillMaxSize().background(Bg).drawBehind {
      val c = 18.dp.toPx()
      for (x in 0..(size.width / c).toInt()) for (y in 0..(size.height / c * .6f).toInt())
        drawRoundRect(Color.White.copy(.018f), Offset(x * c, y * c), Size(c - 3, c - 3), CornerRadius(4f))
    }.systemBarsPadding()) {
      Column(Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 88.dp)) {
        when (tab) { 0 -> Home(st, now) { tab = it }; 1 -> Nodes(st == 2); 2 -> Rules()
          3 -> { Item("앱·사이트별 노드 지정", "분할 규칙 관리") { tab = 2 }; Settings() }
          else -> Support(st) { tab = it } }
      }
      Row(Modifier.align(Alignment.BottomCenter).padding(16.dp).fillMaxWidth().background(Card, CircleShape).padding(5.dp)) {
        listOf(Triple(0, "Main", Icons.Rounded.Home), Triple(4, "Support", Icons.Rounded.Chat), Triple(3, "Settings", Icons.Rounded.Settings)).forEach { (i, label, icon) ->
          val on = tab == i || (i == 0 && tab == 1) || (i == 3 && tab == 2)
          val tint = if (on) Coral else Color.Gray
          Column(Modifier.weight(1f).clip(CircleShape).background(if (on) Color.White.copy(.07f) else Color.Transparent).clickable { tab = i }.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally) { Icon(icon, label, tint = tint); Text(label, color = tint, fontSize = 11.sp) }
        }
      }
    }
  }

  @Composable fun Home(st: Int, now: Long, go: (Int) -> Unit) {
    var info by remember { mutableStateOf<JSONObject?>(null) }
    var node by remember { mutableStateOf("") }
    var ping by remember { mutableIntStateOf(0) }
    var rx by remember { mutableLongStateOf(0L) }
    var again by remember { mutableIntStateOf(0) }
    LaunchedEffect(st, again) {
      info = null; ping = 0; rx = 0
      if (st != 2) return@LaunchedEffect
      launch(Dispatchers.IO) { runCatching { info = JSONObject(http("https://my.ippure.com/v1/info", proxy = Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", 7890)))) } }
      var n = 0
      while (true) {
        withContext(Dispatchers.IO) {
          runCatching { rx = (JSONObject(Api.call(this@MainActivity, "/connections")).getLong("downloadTotal") - Vpn.base).coerceAtLeast(0) }
          if (n % 15 == 0) ping = runCatching { node = nodes().second
            JSONObject(Api.call(this@MainActivity, "/proxies/${Api.enc(node)}/delay?${Api.TEST}")).getInt("delay") }.getOrDefault(0)
        }
        n++; delay(2000)
      }
    }
    Column(Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
      val on = st == 2
      Text(if (on) "Protected" else "Unprotected", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
      val tint = if (on) Green else Coral
      Text(if (st == 1) "Connecting…" else if (on) info?.optString("ip") ?: "IP 확인 중" else "IP exposed",
        Modifier.padding(8.dp).background(tint.copy(.2f), CircleShape).padding(horizontal = 14.dp, vertical = 4.dp), color = tint, fontSize = 13.sp)
      Blocks(st)
      val s = if (on) (now - Vpn.since) / 1000 else 0
      Text(if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%02d:%02d".format(s / 60, s % 60),
        color = Color.LightGray, style = TextStyle(fontSize = 40.sp, fontFeatureSettings = "tnum"))
      Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(40.dp)) {
        Stat("Reception", Icons.Rounded.ArrowCircleDown, Green, if (rx < 1048576) "%.1f KB".format(rx / 1024.0) else "%.1f MB".format(rx / 1048576.0))
        Stat("Speed", Icons.Rounded.Schedule, Color.White, if (ping > 0) "$ping ms" else "— ms")
      }
      Box(Modifier.fillMaxWidth().clip(CircleShape).background(if (st == 0) Brush.horizontalGradient(listOf(Color(0xFFCBD6F4), Color(0xFFD2FFE9), Color.White)) else SolidColor(Card))
        .clickable { toggle() }.padding(18.dp), Alignment.Center) {
        Text(listOf("CONNECT", "CANCEL", "DISABLE")[st], fontWeight = FontWeight.Bold, color = if (st == 0) Bg else Coral) }
      if (Vpn.error.isNotEmpty()) Text(Vpn.error, color = Coral, fontSize = 13.sp)
      TextButton({ go(4) }) { Text("VPN not working?", color = Color.Gray, fontSize = 13.sp) }
      val name = node.ifEmpty { "서버 선택" }
      Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Card).clickable { go(1) }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(.08f)), Alignment.Center) { Text(flag(node), fontSize = 24.sp) }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(name, color = Color.White, fontWeight = FontWeight.Bold); Text("Advanced settings", color = Color.Gray, fontSize = 12.sp) }
        Icon(Icons.Rounded.ChevronRight, null, tint = Color.Gray)
      }
      Spacer(Modifier.height(16.dp))
      IpPanel(info) { again++ }
    }
  }

  @Composable fun Stat(label: String, icon: ImageVector, tint: Color, value: String) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(label, color = Color.Gray, fontSize = 11.sp)
    Row(verticalAlignment = Alignment.CenterVertically) { Icon(icon, null, Modifier.size(14.dp), tint); Text(" $value", color = Color.White, fontSize = 13.sp) }
  }

  @Composable fun Support(st: Int, go: (Int) -> Unit) {
    val clip = LocalClipboardManager.current
    val state = listOf("해제", "연결 중", "연결됨")[st]
    Text("연결 진단", color = Color.White, fontSize = 22.sp)
    Item("VPN 상태: $state", Vpn.error.ifEmpty { "기록된 오류 없음" }) {}
    Item("구독 확인", if (prefs.getString("url", "")!!.isBlank()) "URL 미등록" else "URL 등록됨") { go(3) }
    Item("노드 핑 측정", "연결된 상태에서 응답 없는 노드 확인") { go(1) }
    Item(if (st == 0) "다시 연결" else "연결 해제", if (st == 0) "" else "해제 후 다시 누르면 재연결") { toggle(); go(0) }
    Item("진단 정보 복사", "구독 URL은 포함되지 않습니다") { clip.setText(AnnotatedString("SPEAC state=$state error=${Vpn.error} sdk=${android.os.Build.VERSION.SDK_INT}")) }
  }

  @Composable fun Item(title: String, sub: String, click: () -> Unit) =
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(16.dp)).background(Card).clickable(onClick = click).padding(16.dp)) {
      Text(title, color = Color.White); if (sub.isNotEmpty()) Text(sub, color = Color.Gray, fontSize = 13.sp) }

  private fun nodes(): Pair<List<String>, String> {
    val j = JSONObject(http("http://127.0.0.1:9090/proxies/SPEAC")); val a = j.getJSONArray("all")
    return List(a.length()) { a.getString(it) } to j.getString("now")
  }

  @Composable fun Nodes(on: Boolean) {
    var data by remember { mutableStateOf(emptyList<String>() to "") }
    var pings by remember { mutableStateOf(JSONObject()) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun test() { busy = true; scope.launch(Dispatchers.IO) {
      runCatching { data = nodes(); pings = JSONObject(Api.call(this@MainActivity, "/group/SPEAC/delay?${Api.TEST}")) }; busy = false } }
    LaunchedEffect(on) { if (on) test() }
    if (!on) { Text("연결하면 노드와 핑이 표시됩니다.", color = Color.Gray); return }
    TextButton({ test() }, enabled = !busy) { Text(if (busy) "핑 측정 중…" else "핑 다시 측정") }
    LazyColumn { items(data.first) { n ->
      val d = pings.optInt(n)
      Item((if (n == data.second) "● " else "") + n, if (d > 0) "$d ms" else if (busy) "…" else "응답 없음") {
        scope.launch(Dispatchers.IO) { runCatching { http("http://127.0.0.1:9090/proxies/SPEAC", "PUT", JSONObject().put("name", n).toString()); data = nodes() } } } } }
  }

  @Composable fun Rules() {
    var rules by remember { mutableStateOf(prefs.getString("rules", "")!!.lines().filter { it.isNotBlank() }) }
    var site by remember { mutableStateOf(true) }
    var target by remember { mutableStateOf("") }
    var node by remember { mutableStateOf("") }
    var pick by remember { mutableStateOf(emptyList<Pair<String, String>>()) }
    val scope = rememberCoroutineScope()
    fun save(l: List<String>) { rules = l; prefs.edit().putString("rules", l.joinToString("\n")).apply() }
    Row { FilterChip(site, { site = true; target = "" }, { Text("사이트") }); Spacer(Modifier.width(8.dp)); FilterChip(!site, { site = false; target = "" }, { Text("앱") }) }
    if (site) OutlinedTextField(target, { target = it.trim() }, Modifier.fillMaxWidth(), label = { Text("도메인 (예: netflix.com)") })
    else Item("앱 선택", target) { pick = packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
      .map { it.loadLabel(packageManager).toString() to it.activityInfo.packageName }.sortedBy { it.first } }
    Item("노드 선택", node.ifEmpty { "연결 상태에서 선택할 수 있습니다" }) {
      scope.launch { runCatching { pick = withContext(Dispatchers.IO) { nodes() }.first.map { it to "node:$it" } } } }
    Button({ save(rules + "${if (site) "DOMAIN-SUFFIX" else "PROCESS-NAME"},$target,$node"); target = "" },
      enabled = target.isNotEmpty() && ',' !in target && node.isNotEmpty()) { Text("규칙 추가") }
    Text("다시 연결하면 적용됩니다. 규칙을 누르면 삭제됩니다.", color = Color.Gray, fontSize = 12.sp)
    LazyColumn { items(rules) { r -> val x = r.split(",", limit = 3); Item(x[1], "→ ${x[2]}") { save(rules - r) } } }
    if (pick.isNotEmpty()) AlertDialog({ pick = emptyList() }, {}, text = { LazyColumn { items(pick) { (label, v) ->
      Item(label, "") { if (v.startsWith("node:")) node = v.drop(5) else target = v; pick = emptyList() } } } })
  }

  @Composable fun Settings() {
    var url by remember { mutableStateOf(prefs.getString("url", "")!!) }
    var usage by remember { mutableStateOf("연결하면 만료일과 사용량이 표시됩니다.") }
    fun save(u: String) { url = u.trim(); prefs.edit().putString("url", url).apply() }
    LaunchedEffect(Unit) { if (Vpn.state == 2) usage = withContext(Dispatchers.IO) { runCatching {
      val i = JSONObject(Api.call(this@MainActivity, "/providers/proxies/sub")).getJSONObject("subscriptionInfo")
      val gb = { k: String -> i.optLong(k) / 1073741824.0 }
      val exp = i.optLong("Expire")
      "사용 %.1f / %.1f GB\n만료 %s".format(gb("Upload") + gb("Download"), gb("Total"),
        if (exp > 0) java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.KOREA).format(java.util.Date(exp * 1000)) else "정보 없음")
    }.getOrDefault("구독 서버가 사용량 정보를 제공하지 않습니다.") } }
    OutlinedTextField(url, { save(it) }, Modifier.fillMaxWidth(), label = { Text("구독 URL") })
    Button({ GmsBarcodeScanning.getClient(this).startScan().addOnSuccessListener { c ->
      c.rawValue?.let { if (it.startsWith("http")) save(it) else usage = "구독 URL(http) QR만 지원합니다." } } }) { Text("QR 스캔") }
    Text(usage, color = Color.Gray)
  }
}
