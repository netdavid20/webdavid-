package com.david.webdavid
import android.content.Intent
import android.net.VpnService
import android.os.*
import android.util.Base64
import android.webkit.WebViewClient
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.chaquo.python.Python
import com.chaquo.python.PyObject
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
  var pyMod: PyObject? = null
  val chunks = mutableMapOf<String, MutableMap<Int, String>>()
  val handler = Handler(Looper.getMainLooper())

  fun log(s: String) { runOnUiThread { tvLog.append(s + "\n") } }

  // Callback que llama Python cuando llega algo de ToDus
  fun onPythonCallback(msg: String) {
    if (msg.startsWith("PROXY_RESP_DATA:")) {
      onChunk(msg.removePrefix("PROXY_RESP_DATA:"))
    } else {
      log(msg)
      if (msg.contains("CONECTADO AL SERVIDOR")) {
        runOnUiThread { tvEstado.text = "Estado: Conectado con $servidor 🟢 - Hablando por ToDus" }
      }
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_main)
    tvLog = findViewById(R.id.tvLog)
    tvEstado = findViewById(R.id.tvEstado)
    webView = findViewById(R.id.webView)
    webView.settings.javaScriptEnabled = true
    webView.settings.domStorageEnabled = true
    webView.webViewClient = WebViewClient()
    if (!Python.isStarted()) Python.start(AndroidPlatform(this))
    pyMod = Python.getInstance().getModule("todus_client")

    reconectarSolo = {
      if (conectado) { log("📶 Volvió cobertura, reconectando solo..."); conectar() }
      else conectar()
    }

    findViewById<Button>(R.id.btnConectar).setOnClickListener { conectar() }
    findViewById<Button>(R.id.btnIr).setOnClickListener {
      var texto = findViewById<EditText>(R.id.etUrl).text.toString().trim()
      if (!texto.startsWith("http")) {
        texto = "https://www.google.com/search?q=" + texto.replace(" ", "+")
        log("🔍 Buscando en Google: $texto")
      }
      urlActual = texto
      pedirPagina(urlActual, false)
    }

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
    val intentVpn = VpnService.prepare(this)
    if (intentVpn != null) startActivityForResult(intentVpn, 100)
    Thread {
      try {
        // Llama al Python real con todus-sdk
        pyMod?.callAttr("conectar", miNumero, servidor, PyObject.fromJava(object : PyObject() {
          fun call(s: String) { onPythonCallback(s) }
        }))
        conectado = true
      } catch (e: Exception) { log("❌ Error: ${e.message}") }
    }.start()
    startService(Intent(this, TodusService::class.java))
  }

  fun pedirPagina(url: String, silenciosa: Boolean) {
    if (!conectado) { log("❌ No conectado, conecta primero"); return }
    val id = System.currentTimeMillis().toString().takeLast(4)
    val mensaje = "PROXY: {\"id\":\"$id\",\"url\":\"$url\",\"method\":\"GET\"}"
    if (!silenciosa) log("📤 YO -> SERVIDOR: $mensaje")
    Thread { pyMod?.callAttr("enviar_proxy", id, url) }.start()
  }

  fun onChunk(jsonStr: String) {
    try {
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
        log("✅ Página completa - ${bytes.size} bytes - sigues en la misma página")
        runOnUiThread { webView.loadDataWithBaseURL(urlActual, html, "text/html", "UTF-8", null) }
        chunks.remove(id)
      }
    } catch (e: Exception) { log("❌ Error armando: ${e.message}") }
  }
}
