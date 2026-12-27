package com.david.webdavid
import android.net.VpnService
import android.content.Intent
// Como VPN: todo lo que pidas dentro de webdavid pasa por ToDus
// No es VPN de todo el teléfono, es VPN de la apk, para que no se trabe
class WebVpnService : VpnService() {
  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    return START_STICKY
  }
}
