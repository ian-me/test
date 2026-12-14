package com.speac.vpn
import android.content.Context
import java.net.*
object Api {
  const val TEST = "timeout=5000&url=https%3A%2F%2Fwww.gstatic.com%2Fgenerate_204"
  fun enc(s: String) = URLEncoder.encode(s, "UTF-8").replace("+", "%20")
  fun call(c: Context, path: String): String {
    val h = URL("http://127.0.0.1:9090$path").openConnection(Proxy.NO_PROXY) as HttpURLConnection
    h.connectTimeout = 3000; h.readTimeout = 12000
    h.setRequestProperty("Authorization", "Bearer " + c.getSharedPreferences("s", 0).getString("secret", ""))
    return h.inputStream.bufferedReader().readText()
  }
}
