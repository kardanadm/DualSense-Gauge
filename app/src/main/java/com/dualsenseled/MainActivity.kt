package com.dualsenseled

import android.Manifest
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.hardware.BatteryState
import android.hardware.input.InputManager
import android.hardware.lights.Light
import android.hardware.lights.LightState
import android.hardware.lights.LightsManager
import android.hardware.lights.LightsRequest
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.InputDevice
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

object LedState {
    var useYellowNavy: Boolean = false
    var manualTestMode: Boolean = false
    var manualPercent: Int = 100
    var isServiceRunning: Boolean = false
    var batteryPercent: Int = -1
    var batteryStatusText: String = "Bilinmiyor"
    var activeColor: Int = 0x00000000
    var lastError: String = ""
    var deviceLog: String = "Taranıyor..."

    fun colorForPercent(percent: Int, yellowNavy: Boolean): Int {
        val hex = if (yellowNavy) {
            when {
                percent >= 95 -> "#0010AA"
                percent >= 85 -> "#0033FF"
                percent >= 75 -> "#00AAFF"
                percent >= 65 -> "#FFFF66"
                percent >= 55 -> "#FFEE00"
                percent >= 45 -> "#FFBB00"
                percent >= 35 -> "#FF7700"
                percent >= 25 -> "#FF3300"
                percent >= 15 -> "#FF0000"
                else -> "#FF0000"
            }
        } else {
            when {
                percent >= 95 -> "#0022FF"
                percent >= 85 -> "#0099FF"
                percent >= 75 -> "#00FFFF"
                percent >= 65 -> "#00FF22"
                percent >= 55 -> "#88FF00"
                percent >= 45 -> "#FFEE00"
                percent >= 35 -> "#FF9900"
                percent >= 25 -> "#FF3B00"
                percent >= 15 -> "#FF0000"
                else -> "#FF0000"
            }
        }
        return Color.parseColor(hex)
    }

    fun scanDevices(im: InputManager): Triple<InputDevice?, InputDevice?, String> {
        val devices = im.inputDeviceIds.toList().mapNotNull { InputDevice.getDevice(it) }
        val sb = StringBuilder()
        var battDev: InputDevice? = null
        var lightDev: InputDevice? = null

        for (d in devices) {
            val isSony = d.vendorId == 0x054C
            val isPad = (d.sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                (d.sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
            val bs = d.batteryState
            val rgbLights = d.lightsManager.lights.filter { it.hasRgbControl() }

            if (isSony || isPad || rgbLights.isNotEmpty() || bs.isPresent) {
                val capStr = if (bs.isPresent && !bs.capacity.isNaN()) {
                    "${(bs.capacity * 100f).toInt()}%"
                } else {
                    "yok"
                }
                sb.append("• ${d.name} [V:${d.vendorId.toString(16)} P:${d.productId.toString(16)}] Pil:$capStr RGB:${rgbLights.size}\n")
            }
            if (bs.isPresent && !bs.capacity.isNaN() && (battDev == null || isSony)) {
                battDev = d
            }
            if (rgbLights.isNotEmpty() && (lightDev == null || isSony)) {
                lightDev = d
            }
        }
        if (sb.isEmpty()) sb.append("Bluetooth oyun kolu bulunamadı.")
        return Triple(battDev, lightDev, sb.toString())
    }
}

class LedService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var inputManager: InputManager
    private lateinit var notifManager: NotificationManager

    private var activeLightDeviceId = -1
    private var lightsSession: LightsManager.LightsSession? = null
    private var activeRgbLight: Light? = null
    private var blinkOn = true
    private var lastAppliedColor = Int.MIN_VALUE
    private var refreshTicks = 0
    private var lastNotifText = ""

    private val channelId = "dualsense_led_channel"

    private val tickRunnable = object : Runnable {
        override fun run() {
            updateLoop()
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        inputManager = getSystemService(Context.INPUT_SERVICE) as InputManager
        notifManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channel = NotificationChannel(
            channelId,
            "DualSense LED Takibi",
            NotificationManager.IMPORTANCE_LOW
        )
        notifManager.createNotificationChannel(channel)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        LedState.isServiceRunning = true
        val notif = buildNotification("DualSense aranıyor...")
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, notif)
        }
        handler.removeCallbacks(tickRunnable)
        handler.post(tickRunnable)
        return START_STICKY
    }

    private fun buildNotification(text: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, channelId)
            .setContentTitle("DualSense LED")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .build()
    }

    private fun closeSession() {
        try {
            lightsSession?.close()
        } catch (_: Exception) {
        }
        lightsSession = null
        activeRgbLight = null
        activeLightDeviceId = -1
        lastAppliedColor = Int.MIN_VALUE
    }

    private fun updateLoop() {
        val (battDev, lightDev, log) = LedState.scanDevices(inputManager)
        LedState.deviceLog = log

        if (battDev != null) {
            val bs = battDev.batteryState
            LedState.batteryPercent = (bs.capacity * 100f).toInt().coerceIn(0, 100)
            LedState.batteryStatusText = when (bs.status) {
                BatteryState.STATUS_CHARGING -> "Şarj Oluyor"
                BatteryState.STATUS_FULL -> "Tam Dolu"
                BatteryState.STATUS_DISCHARGING -> "Pilde"
                else -> "Bağlı"
            }
        } else {
            LedState.batteryPercent = -1
            LedState.batteryStatusText = "Kol bağlı değil"
        }

        val effectivePercent = if (LedState.manualTestMode) {
            LedState.manualPercent
        } else {
            LedState.batteryPercent
        }

        val notifText = if (LedState.manualTestMode) {
            "Test Modu: %$effectivePercent"
        } else if (LedState.batteryPercent >= 0) {
            "Pil: %${LedState.batteryPercent} (${LedState.batteryStatusText})"
        } else {
            "DualSense bekleniyor..."
        }
        if (notifText != lastNotifText) {
            lastNotifText = notifText
            notifManager.notify(1, buildNotification(notifText))
        }

        if (lightDev == null || effectivePercent < 0) {
            closeSession()
            LedState.activeColor = 0x00000000
            return
        }

        try {
            if (lightDev.id != activeLightDeviceId || lightsSession == null) {
                closeSession()
                activeRgbLight = lightDev.lightsManager.lights.firstOrNull { it.hasRgbControl() }
                if (activeRgbLight != null) {
                    lightsSession = lightDev.lightsManager.openSession()
                    activeLightDeviceId = lightDev.id
                }
            }

            val baseColor = LedState.colorForPercent(effectivePercent, LedState.useYellowNavy)
            val shouldBlink = effectivePercent <= 14
            val targetColor = if (shouldBlink) {
                blinkOn = !blinkOn
                if (blinkOn) baseColor else 0x00000000
            } else {
                blinkOn = true
                baseColor
            }

            LedState.activeColor = targetColor
            refreshTicks++

            val light = activeRgbLight
            val session = lightsSession
            if (light != null && session != null && (targetColor != lastAppliedColor || refreshTicks >= 5)) {
                val state = LightState.Builder().setColor(targetColor).build()
                val req = LightsRequest.Builder().addLight(light, state).build()
                session.requestLights(req)
                lastAppliedColor = targetColor
                refreshTicks = 0
                LedState.lastError = ""
            }
        } catch (e: Exception) {
            LedState.lastError = "LED Hatası: ${e.message}"
            closeSession()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(tickRunnable)
        closeSession()
        LedState.isServiceRunning = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

class MainActivity : Activity() {
    private val uiHandler = Handler(Looper.getMainLooper())
    private lateinit var inputManager: InputManager

    private lateinit var tvBattery: TextView
    private lateinit var tvStatus: TextView
    private lateinit var colorBar: View
    private lateinit var btnToggle: Button
    private lateinit var tvManualLabel: TextView
    private lateinit var tvLog: TextView

    private val uiTicker = object : Runnable {
        override fun run() {
            refreshUi()
            uiHandler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        inputManager = getSystemService(Context.INPUT_SERVICE) as InputManager

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#12141A"))
            setPadding(48, 64, 48, 64)
        }

        val tvTitle = TextView(this).apply {
            text = "DualSense LED Test"
            textSize = 24f
            setTextColor(Color.WHITE)
        }

        tvBattery = TextView(this).apply {
            text = "--%"
            textSize = 48f
            setTextColor(Color.WHITE)
            setPadding(0, 24, 0, 8)
        }

        tvStatus = TextView(this).apply {
            text = "Hazır"
            textSize = 16f
            setTextColor(Color.parseColor("#B0B8C8"))
            setPadding(0, 0, 0, 24)
        }

        colorBar = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                36
            )
            setBackgroundColor(Color.DKGRAY)
        }

        btnToggle = Button(this).apply {
            text = "Servisi Başlat"
            textSize = 16f
            setOnClickListener {
                val svc = Intent(this@MainActivity, LedService::class.java)
                if (LedState.isServiceRunning) {
                    stopService(svc)
                } else {
                    startForegroundService(svc)
                }
                uiHandler.postDelayed({ refreshUi() }, 300L)
            }
        }

        val swPalette = Switch(this).apply {
            text = "Sarı-Lacivert / Yüksek Kontrast Modu"
            setTextColor(Color.WHITE)
            isChecked = LedState.useYellowNavy
            setPadding(0, 32, 0, 16)
            setOnCheckedChangeListener { _, isChecked ->
                LedState.useYellowNavy = isChecked
            }
        }

        val swTest = Switch(this).apply {
            text = "Manuel Renk Testi (Pili Taklit Et)"
            setTextColor(Color.WHITE)
            isChecked = LedState.manualTestMode
            setPadding(0, 16, 0, 8)
            setOnCheckedChangeListener { _, isChecked ->
                LedState.manualTestMode = isChecked
            }
        }

        tvManualLabel = TextView(this).apply {
            text = "Test Değeri: %100"
            setTextColor(Color.parseColor("#B0B8C8"))
            setPadding(0, 8, 0, 8)
        }

        val seekBar = SeekBar(this).apply {
            max = 10
            progress = 10
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    val pct = (p * 10).coerceAtLeast(10)
                    LedState.manualPercent = pct
                    tvManualLabel.text = "Test Değeri: %$pct" + if (pct <= 10) " (Yanıp Söner)" else ""
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }

        val tvLogTitle = TextView(this).apply {
            text = "Cihaz Teşhis Bilgisi:"
            setTextColor(Color.parseColor("#8A94A6"))
            setPadding(0, 36, 0, 8)
        }

        tvLog = TextView(this).apply {
            text = ""
            textSize = 13f
            setTextColor(Color.parseColor("#9EF0B5"))
        }

        root.addView(tvTitle)
        root.addView(tvBattery)
        root.addView(tvStatus)
        root.addView(colorBar)
        root.addView(btnToggle)
        root.addView(swPalette)
        root.addView(swTest)
        root.addView(tvManualLabel)
        root.addView(seekBar)
        root.addView(tvLogTitle)
        root.addView(tvLog)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#12141A"))
            addView(root)
        }
        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        uiHandler.post(uiTicker)
    }

    override fun onPause() {
        uiHandler.removeCallbacks(uiTicker)
        super.onPause()
    }

    private fun refreshUi() {
        if (!LedState.isServiceRunning) {
            val (battDev, _, log) = LedState.scanDevices(inputManager)
            LedState.deviceLog = log
            if (battDev != null) {
                LedState.batteryPercent = (battDev.batteryState.capacity * 100f).toInt().coerceIn(0, 100)
                LedState.batteryStatusText = "Servis kapalı (Kol bağlı)"
            } else {
                LedState.batteryPercent = -1
                LedState.batteryStatusText = "Servis kapalı"
            }
        }

        tvBattery.text = if (LedState.batteryPercent >= 0) "%${LedState.batteryPercent}" else "--%"
        tvStatus.text = LedState.batteryStatusText
        colorBar.setBackgroundColor(
            if (LedState.activeColor == 0x00000000) Color.DKGRAY else LedState.activeColor
        )
        btnToggle.text = if (LedState.isServiceRunning) "Servisi Durdur" else "Servisi Başlat"

        val errLine = if (LedState.lastError.isNotEmpty()) "\n${LedState.lastError}" else ""
        tvLog.text = LedState.deviceLog + errLine
    }
}

