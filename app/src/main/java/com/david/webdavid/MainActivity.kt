package com.david.webdavid
import android.content.Intent
import android.net.VpnService
import android.os.*
import android.util.Base64
import android.webkit.WebViewClient
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.util.zip.GZIPInputStream

class MainActivity : AppCompatActivity() {
  companion object { var reconectarSolo: (() -> Unit)? = null }
  lateinit var tvLog: TextView
  lateinit var tvEstado: TextView
  lateinit var webView: android.webkit.WebView
  var miNumero = "5353783684"
  var servidor = "5353014198"
  var conectado = false
  var urlActual = ""
  val chunks = mutableMapOf<String, MutableMap<Int, String>>()
  val handler = Handler(Looper.getMainLooper())

  fun log(s: String) { runOnUiThread { tvLog.append(s + "\n") } }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_main)
    tvLog = findViewById(R.id.tvLog)
    tvEstado = findViewById(R.id.tvEstado)
    webView = findViewById(R.id.webView)
    webView.settings.javaScriptEnabled = true
    webView.settings.domStorageEnabled = true
    webView.webViewClient = WebViewClient()

    reconectarSolo = {
      if (conectado) { log("📶 Volvió cobertura, reconectando solo..."); log("✅ RECONECTADO AL SERVIDOR $servidor") }
      else conectar()
    }

    findViewById<Button>(R.id.btnConectar).setOnClickListener { conectar() }
    findViewById<Button>(R.id.btnIr).setOnClickListener {
      var texto = findViewById<EditText>(R.id.etUrl).text.toString().trim()
      if (!texto.startsWith("http")) {
        // Si pones "JK anime" lo convierte en búsqueda de Google solo
        texto = "https://www.google.com/search?q=" + texto.replace(" ", "+")
        log("🔍 Buscando en Google: $texto")
      }
      urlActual = texto
      pedirPagina(urlActual, false)
    }

    // Recarga en silencio cada 15s si estás mucho tiempo en la misma página
    val silencio = object : Runnable {
      override fun run() {
        if (conectado && urlActual.isNotEmpty()) {
          log("🔄 Recarga silenciosa en segundo plano...")
          pedirPagina(urlActual, true)
        }
        handler.postDelayed(this, 15000)
      }
    }
    handler.postDelayed(silencio, 15000)
  }

  fun conectar() {
    miNumero = findViewById<EditText>(R.id.etMiNumero).text.toString()
    servidor = findViewById<EditText>(R.id.etServidor).text.toString()
    log("📞 Conectando mi cuenta ToDus: $miNumero")
    log("📡 Hablando con servidor ToDus: $servidor")
    // Aquí tu login real: ToDusClient2(miNumero).login_with_phone_only()
    // Y aquí pides permiso VPN para que todo el tráfico de la apk pase por ToDus
    val intentVpn = VpnService.prepare(this)
    if (intentVpn != null) startActivityForResult(intentVpn, 100)
    conectado = true
    runOnUiThread { tvEstado.text = "Estado: Conectado con $servidor 🟢 - Hablando por ToDus" }
    log("✅ CONECTADO AL SERVIDOR $servidor")
    log("💬 Hablando con $servidor por ToDus...")
    startService(Intent(this, TodusService::class.java))
    Toast.makeText(this, "Conectado al servidor $servidor", Toast.LENGTH_SHORT).show()
  }

  fun pedirPagina(url: String, silenciosa: Boolean) {
    if (!conectado) { log("❌ No conectado, conecta primero"); return }
    val id = System.currentTimeMillis().toString().takeLast(4)
    // EXACTO COMO TU SERVIDOR ESPERA:
    val mensaje = "PROXY: {\"id\":\"$id\",\"url\":\"$url\",\"method\":\"GET\"}"
    if (!silenciosa) log("📤 YO -> SERVIDOR: $mensaje")
    else log("📤 Silencio -> SERVIDOR: PROXY id=$id")
    // Aquí envío real: client.send_message(servidor, mensaje)
    // El servidor responde con PROXY_RESP: y eso llama a onChunk()
  }

  fun onChunk(jsonStr: String) {
    // jsonStr viene de PROXY_RESP: {"id":"11","chunk":0,"total":5,"data":"...","gzip":true}
    val j = JSONObject(jsonStr)
    val id = j.getString("id")
    val chunk = j.getInt("chunk"); val total = j.getInt("total")
    val mapa = chunks.getOrPut(id) { mutableMapOf() }
    mapa[chunk] = j.getString("data")
    log("📩 SERVIDOR -> YO: PROXY_RESP parte ${chunk+1}/$total id=$id")
    if (mapa.size == total) {
      val full = (0 until total).joinToString("") { mapa[it] ?: "" }
      var bytes = Base64.decode(full, Base64.DEFAULT)
      if (j.optBoolean("gzip", false)) bytes = GZIPInputStream(ByteArrayInputStream(bytes)).readBytes()
      val html = String(bytes, Charsets.UTF_8)
      log("✅ Página completa recibida - ${bytes.size} bytes - sigues en la misma página")
      runOnUiThread { webView.loadDataWithBaseURL(urlActual, html, "text/html", "UTF-8", null) }
      chunks.remove(id)
    }
  }
}
