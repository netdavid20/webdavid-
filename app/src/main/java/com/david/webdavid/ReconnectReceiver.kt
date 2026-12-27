package com.david.webdavid
import android.content.*
class ReconnectReceiver : BroadcastReceiver() {
  override fun onReceive(c: Context, i: Intent) {
    if (i.action == Intent.ACTION_AIRPLANE_MODE_CHANGED) {
      val avion = i.getBooleanExtra("state", false)
      if (!avion) { // Se quitó modo avión, volvió cobertura
        c.startService(Intent(c, TodusService::class.java))
        MainActivity.reconectarSolo?.invoke()
      }
    }
    if (i.action == "android.net.conn.CONNECTIVITY_CHANGE") {
      MainActivity.reconectarSolo?.invoke()
    }
  }
}
