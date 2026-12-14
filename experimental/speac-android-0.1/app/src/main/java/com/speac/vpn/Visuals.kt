package com.speac.vpn
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.*
import org.json.JSONObject
import kotlin.math.*

private val HILL = listOf("0000000001000000000", "0000000111110000000", "0000001111111000000", "0000011000000110000")
private val SEA = listOf("0100000000111110000", "1111111111111111111", "1111111111111111111", "0001111110000000110")

@Composable fun Blocks(st: Int) {
  val p by animateFloatAsState(if (st == 2) 1f else 0f, tween(700), label = "p")
  val t by rememberInfiniteTransition(label = "b").animateFloat(0f, (2 * PI).toFloat(),
    infiniteRepeatable(tween(if (st == 1) 900 else 3600, easing = LinearEasing)), label = "t")
  Canvas(Modifier.fillMaxWidth().height(130.dp).padding(vertical = 16.dp)) {
    val s = size.width / 19
    fun layer(rows: List<String>, color: Color, a: Float, wave: Float) = rows.forEachIndexed { y, r -> r.forEachIndexed { x, c ->
      if (c == '1') {
        val edge = x == 0 || x == 18 || r.getOrNull(x - 1) == '0' || r.getOrNull(x + 1) == '0'
        val glow = (if (edge) .72f else .95f) + .05f * sin(t + x * .5f)
        drawRoundRect(color.copy(alpha = a * glow), Offset(x * s, y * s + sin(t + x * .45f) * wave), Size(s * .88f, s * .88f), CornerRadius(s * .22f))
      } } }
    if (p < 1f) layer(HILL, Coral, 1f - p, 0f)
    if (p > 0f) layer(SEA, Green, p, 3.dp.toPx())
  }
}

private val PLACES = listOf("KR,한국,Korea", "JP,日本,일본,Japan", "HK,香港,홍콩,Hong", "TW,台,대만,Taiwan", "SG,新加坡,싱가,Singapore", "US,美,미국,States", "DE,德,독일,Germany", "NL,네덜,Netherlands", "GB,UK,英,영국")

fun flag(node: String): String {
  val code = PLACES.firstOrNull { k -> k.split(",").any {
    if (it.length == 2 && it[0] in 'A'..'Z') Regex("(?<![A-Za-z])$it(?![A-Za-z])").containsMatchIn(node) else node.contains(it, true) } }?.take(2) ?: return "🌐"
  return code.map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }.joinToString("")
}

@Composable fun IpPanel(j: JSONObject?, refresh: () -> Unit) {
  val clip = LocalClipboardManager.current
  val risk = j?.takeIf { it.has("fraudScore") && !it.isNull("fraudScore") }?.optInt("fraudScore")?.coerceIn(0, 100)
  val color = if (risk == null) Color.Gray else if (risk < 40) Green else Warn
  val kind = if (j == null || !j.has("isResidential") || j.isNull("isResidential")) "미확인" else if (j.optBoolean("isResidential")) "가정용" else "데이터센터"
  Column(Modifier.fillMaxWidth().background(Card, RoundedCornerShape(24.dp)).padding(20.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(Modifier.size(96.dp), Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(5.dp)) {
          val s = Stroke(8.dp.toPx(), cap = StrokeCap.Round)
          drawArc(Color.White.copy(.08f), 0f, 360f, false, style = s)
          if (risk != null) drawArc(color, -90f, (100 - risk) * 3.6f, false, style = s)
        }
        Text(risk?.let { "${100 - it}" } ?: "—", fontSize = 28.sp, color = color)
      }
      Column(Modifier.padding(start = 16.dp)) {
        Text("IP 순도", color = Color.White)
        Text(j?.optString("ip") ?: "미확인", color = Color.Gray)
        Text(kind, color = color)
      }
    }
    LinearProgressIndicator({ (risk ?: 0) / 100f }, Modifier.fillMaxWidth().padding(vertical = 12.dp), color = color)
    Text("위험도 ${risk ?: "미확인"}", color = Color.Gray)
    j?.let { Text("${it.optString("country")} ${it.optString("city")}  ${it.optString("asOrganization")}", color = Color.Gray) }
    Row {
      TextButton({ clip.setText(AnnotatedString(j?.optString("ip") ?: "")) }, enabled = j != null) { Text("IP 복사") }
      TextButton(refresh) { Text("다시 검사") }
    }
  }
}
