package com.nr.wifisensing

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.net.wifi.WifiManager
import android.content.Context
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import java.net.ServerSocket
import java.net.InetAddress
import java.net.NetworkInterface
import kotlin.concurrent.thread
import org.json.JSONObject

class MainActivity : Activity() {
    @Volatile private var running = true
    @Volatile private var latestRssi = -100
    @Volatile private var latestLevel = "No Wi-Fi"
    private var server: ServerSocket? = null
    private lateinit var info: TextView
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 40, 28, 40)
            setBackgroundColor(0xFF101827.toInt())
        }
        info = TextView(this).apply {
            textSize = 19f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
        }
        layout.addView(info)
        setContentView(layout)
        startServer()
        handler.post(object : Runnable {
            override fun run() {
                sampleWifi()
                val ip = localIp()
                info.text = "NR WiFi Sensing V1\n\nPhone IP: $ip\nDashboard: http://$ip:8765\n\nWi-Fi RSSI: $latestRssi dBm\nSignal class: $latestLevel\n\nConnect your TV to the same router, then open the Dashboard URL.\n\nKeep this app open while sensing."
                handler.postDelayed(this, 1500)
            }
        })
    }

    private fun sampleWifi() {
        try {
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val rssi = wm.connectionInfo.rssi
            if (rssi in -100..0) {
                latestRssi = rssi
                latestLevel = when {
                    rssi >= -45 -> "Strong"
                    rssi >= -60 -> "Good"
                    rssi >= -70 -> "Fair"
                    else -> "Weak"
                }
            } else {
                latestRssi = -100
                latestLevel = "Unavailable"
            }
        } catch (_: Exception) {
            latestRssi = -100
            latestLevel = "Unavailable"
        }
    }

    private fun localIp(): String {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val intf = interfaces.nextElement()
                val addresses = intf.inetAddresses
                while (addresses.hasMoreElements()) {
                    val address = addresses.nextElement()
                    if (!address.isLoopbackAddress && address is InetAddress && address.hostAddress?.contains(':') == false) {
                        val ip = address.hostAddress ?: continue
                        if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) return ip
                    }
                }
            }
        } catch (_: Exception) {}
        return "Find phone IP in Wi-Fi settings"
    }

    private fun startServer() {
        thread(name = "nr-http-server") {
            try {
                server = ServerSocket(8765)
                while (running) {
                    val socket = server!!.accept()
                    thread {
                        socket.use { s ->
                            try {
                                s.soTimeout = 2500
                                val input = s.getInputStream().bufferedReader()
                                val request = input.readLine() ?: return@use
                                while (true) { val line = input.readLine() ?: break; if (line.isEmpty()) break }
                                val path = request.split(" ").getOrNull(1) ?: "/"
                                val body: String
                                val type: String
                                if (path == "/api/status") {
                                    body = JSONObject()
                                        .put("rssi", latestRssi)
                                        .put("signal", latestLevel)
                                        .put("timestamp", System.currentTimeMillis())
                                        .put("note", "RSSI signal variation only; not object size or exact position")
                                        .toString()
                                    type = "application/json; charset=utf-8"
                                } else {
                                    body = assets.open("dashboard.html").bufferedReader().use { it.readText() }
                                    type = "text/html; charset=utf-8"
                                }
                                val bytes = body.toByteArray(Charsets.UTF_8)
                                val out = s.getOutputStream()
                                out.write(("HTTP/1.1 200 OK\r\nContent-Type: $type\r\nContent-Length: ${bytes.size}\r\nAccess-Control-Allow-Origin: *\r\nConnection: close\r\n\r\n").toByteArray())
                                out.write(bytes); out.flush()
                            } catch (_: Exception) {}
                        }
                    }
                }
            } catch (_: Exception) {}
        }
    }

    override fun onDestroy() {
        running = false
        try { server?.close() } catch (_: Exception) {}
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
