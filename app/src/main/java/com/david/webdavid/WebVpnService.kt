package com.david.webdavid
import android.net.VpnService
import android.content.Intent
class WebVpnService : VpnService() {
  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int { return START_STICKY }
}
