package com.example.stablewifi

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.wifi.WifiManager
import android.os.IBinder
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.concurrent.thread

class WifiService : Service() {

    companion object {
        @Volatile var status: String = "Arrêté"
    }

    private var lock: WifiManager.WifiLock? = null
    @Volatile private var running = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel("wifi", "Wifi", NotificationManager.IMPORTANCE_LOW)
        )
        startForeground(1, notif("Démarrage..."))

        val wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        if (lock == null) {
            lock = wifi.createWifiLock(WifiManager.WIFI_MODE_FULL_LOW_LATENCY, "StableWifi")
            lock?.acquire()
        }

        if (!running) {
            running = true
            thread { loop(wifi, nm) }
        }
        return START_STICKY
    }

    private fun loop(wifi: WifiManager, nm: NotificationManager) {
        var fails = 0
        while (running) {
            val start = System.currentTimeMillis()
            val ok = try {
                Socket().use { it.connect(InetSocketAddress("1.1.1.1", 53), 2000) }
                true
            } catch (e: Exception) {
                false
            }
            val ms = System.currentTimeMillis() - start
            if (ok) fails = 0 else fails++

            @Suppress("DEPRECATION")
            val rssi = wifi.connectionInfo?.rssi ?: -100

            val etat = when {
                fails >= 2 -> "Instable"
                ms > 300 -> "Lent"
                else -> "Stable"
            }
            val texte = if (ok) "$etat | $ms ms | signal $rssi dBm"
                        else "$etat | pas de réponse | signal $rssi dBm"
            status = texte
            nm.notify(1, notif(texte))
            try { Thread.sleep(5000) } catch (e: InterruptedException) { }
        }
    }

    private fun notif(texte: String): Notification =
        Notification.Builder(this, "wifi")
            .setContentTitle("StableWifi")
            .setContentText(texte)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()

    override fun onDestroy() {
        running = false
        lock?.let { if (it.isHeld) it.release() }
        lock = null
        status = "Arrêté"
        super.onDestroy()
    }
}
