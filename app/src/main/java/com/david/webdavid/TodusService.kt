package com.david.webdavid
import android.app.*
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
class TodusService : Service() {
  override fun onBind(intent: Intent?): IBinder? = null
  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    val ch = NotificationChannel("webdavid", "webdavid", NotificationManager.IMPORTANCE_LOW)
    (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
    val n = NotificationCompat.Builder(this, "webdavid")
      .setContentTitle("webdavid conectado 🟢")
      .setContentText("Hablando con servidor 5353014198 por ToDus - En segundo plano")
      .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
      .setOngoing(true).build()
    startForeground(1, n)
    return START_STICKY
  }
}
