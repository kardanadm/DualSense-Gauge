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
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.Icon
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
import android.os.SystemClock
import android.view.InputDevice
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt

object LedState {
    private const val PREFS_NAME = "ds_led_prefs"
    private const val KEY_SIMPLE_MODE = "simple_five_tier"

    var useSimpleFiveTier: Boolean = false
    var manualTestMode: Boolean = false
    var manualChargingTest: Boolean = false
    var manualPercent: Int = 100

    var isServiceRunning: Boolean = false
    var batteryPercent: Int = -1
    var isCharging: Boolean = false
    var batteryStatusText: String = "Bilinmiyor"
    var activeColor: Int = 0
    var activeColorName: String = "-"
    var lastError: String = ""
    var deviceLog: String = "Taranıyor..."

    var onStateChanged: (() -> Unit)? = null

    fun loadPrefs(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        useSimpleFiveTier = prefs.getBoolean(KEY_SIMPLE_MODE, false)
    }

    fun saveSimpleMode(context: Context, value: Boolean) {
        useSimpleFiveTier = value
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SIMPLE_MODE, value)
            .apply()
        triggerUpdate()
    }

    fun triggerUpdate() {
        onStateChanged?.invoke()
    }

    fun colorInfoForPercent(percent: Int, simpleFiveTier: Boolean): Pair<Int, String> {
        val (hex, name) = if (simpleFiveTier) {
            when {
                percent >= 75 -> "#00FF00" to "Yeşil (Dolu)"
                percent >= 45 -> "#FFE600" to "Sarı (Orta)"
                percent >= 25 -> "#FF3B00" to "Turuncu (Azalıyor)"
                percent >= 15 -> "#FF0000" to "Kırmızı (Düşük)"
                else -> "#FF0000" to "Kritik Kırmızı"
            }
        } else {
            when {
                percent >= 95 -> "#0000FF" to "Koyu Mavi"
                percent >= 85 -> "#0099FF" to "Buz Mavisi"
                percent >= 75 -> "#00FFFF" to "Turkuaz"
                percent >= 65 -> "#00FF00" to "Saf Yeşil"
                percent >= 55 -> "#FFE600" to "Net Sarı"
                percent >= 45 -> "#FF3B00" to "Turuncu"
                percent >= 35 -> "#7700FF" to "Mor"
                percent >= 25 -> "#FF0099" to "Fuşya"
                percent >= 15 -> "#FF0000" to "Sabit Kırmızı"
                else -> "#FF0000" to "Kritik Kırmızı"
            }
        }
        return Color.parseColor(hex) to name
    }

    fun scaleColor(color: Int, factor: Float): Int {
        val f = factor.coerceIn(0f, 1f)
        val r = (Color.red(color) * f).roundToInt().coerceIn(0, 255)
        val g = (Color.green(color) * f).roundToInt().coerceIn(0, 255)
        val b = (Color.blue(color) * f).roundToInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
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

    private var cachedLightDev: InputDevice? = null
    private var activeLightDeviceId = -1
    private var lightsSession: LightsManager.LightsSession? = null
    private var activeRgbLight: Light? = null

    private var lastScanTime = 0L
    private var blinkOn = true
    private var lastBlinkToggle = 0L
    private var breathStartTime = 0L
    private var lastAppliedColor = Int.MIN_VALUE
    private var lastNotifKey = ""

    private val channelId = "dualsense_led_channel"

    private val tickRunnable = object : Runnable {
        override fun run() {
            val nextDelay = updateLoop(forceScan = false)
            handler.postDelayed(this, nextDelay)
        }
    }

    override fun onCreate() {
        super.onCreate()
        LedState.loadPrefs(this)
        inputManager = getSystemService(Context.INPUT_SERVICE) as InputManager
        notifManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channel = NotificationChannel(
            channelId,
            "DS Gauge Pil Takibi",
            NotificationManager.IMPORTANCE_LOW
        )
        notifManager.createNotificationChannel(channel)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        LedState.isServiceRunning = true
        breathStartTime = SystemClock.elapsedRealtime()
        lastScanTime = 0L
        lastNotifKey = ""

        LedState.onStateChanged = {
            handler.removeCallbacks(tickRunnable)
            val nextDelay = updateLoop(forceScan = false)
            handler.postDelayed(tickRunnable, nextDelay)
        }

        val notif = buildNotification("DualSense aranıyor...", -1, false)
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, notif)
        }

        handler.removeCallbacks(tickRunnable)
        handler.post {
            val nextDelay = updateLoop(forceScan = true)
            handler.postDelayed(tickRunnable, nextDelay)
        }
        return START_STICKY
    }

    private fun createPercentIcon(percent: Int, charging: Boolean): Icon {
        val size = 96
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val text = percent.coerceIn(0, 100).toString()

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            textSize = when {
                text.length >= 3 -> 52f
                text.length == 2 -> 68f
                else -> 74f
            }
        }

        val fm = paint.fontMetrics
        val centerY = (if (charging) 41f else 48f) - (fm.ascent + fm.descent) / 2f
        canvas.drawText(text, size / 2f, centerY, paint)

        if (charging) {
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            canvas.drawRoundRect(16f, 80f, 80f, 90f, 4f, 4f, barPaint)
        }
        return Icon.createWithBitmap(bmp)
    }

    private fun buildNotification(text: String, percent: Int, charging: Boolean): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val builder = Notification.Builder(this, channelId)
            .setContentTitle("DS Gauge")
            .setContentText(text)
            .setContentIntent(openIntent)
            .setOngoing(true)

        if (percent >= 0) {
            builder.setSmallIcon(createPercentIcon(percent, charging))
        } else {
            builder.setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
        }
        return builder.build()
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

    private fun updateLoop(forceScan: Boolean): Long {
        val now = SystemClock.elapsedRealtime()
        if (forceScan || now - lastScanTime >= 2000L || cachedLightDev == null) {
            lastScanTime = now
            val (battDev, lightDev, log) = LedState.scanDevices(inputManager)
            LedState.deviceLog = log
            cachedLightDev = lightDev

            if (battDev != null) {
                val bs = battDev.batteryState
                LedState.batteryPercent = (bs.capacity * 100f).toInt().coerceIn(0, 100)
                LedState.isCharging = bs.status == BatteryState.STATUS_CHARGING
                LedState.batteryStatusText = when (bs.status) {
                    BatteryState.STATUS_CHARGING -> "Şarj Oluyor (Nefes)"
                    BatteryState.STATUS_FULL -> "Tam Dolu"
                    BatteryState.STATUS_DISCHARGING -> "Pilde"
                    else -> "Bağlı"
                }
            } else {
                LedState.batteryPercent = -1
                LedState.isCharging = false
                LedState.batteryStatusText = "Kol bağlı değil"
            }
        }

        val effectivePercent = if (LedState.manualTestMode) {
            LedState.manualPercent
        } else {
            LedState.batteryPercent
        }

        val effectiveCharging = if (LedState.manualTestMode) {
            LedState.manualChargingTest
        } else {
            LedState.isCharging
        }

        val notifText = when {
            LedState.manualTestMode && effectiveCharging -> "Test: %$effectivePercent (Şarj Nefesi)"
            LedState.manualTestMode -> "Test Modu: %$effectivePercent"
            LedState.batteryPercent >= 0 -> "Pil: %${LedState.batteryPercent} • ${LedState.batteryStatusText}"
            else -> "DualSense bekleniyor..."
        }
        val notifKey = "$effectivePercent|$effectiveCharging|$notifText"
        if (notifKey != lastNotifKey) {
            lastNotifKey = notifKey
            notifManager.notify(1, buildNotification(notifText, effectivePercent, effectiveCharging))
        }

        val lightDev = cachedLightDev
        if (lightDev == null || effectivePercent < 0) {
            closeSession()
            LedState.activeColor = 0
            LedState.activeColorName = "-"
            return 2000L
        }

        val (baseColor, colorName) = LedState.colorInfoForPercent(effectivePercent, LedState.useSimpleFiveTier)
        LedState.activeColorName = colorName

        val nextDelay: Long
        val targetColor: Int

        if (effectiveCharging) {
            // 3.6 saniyelik yumuşak sinüs-kare nefes alma döngüsü (tepe parlaklık %72)
            val cycleMs = 3600.0
            val elapsed = (now - breathStartTime) % cycleMs.toLong()
            val phase = (elapsed / cycleMs) * 2.0 * PI
            val wave = (1.0 - cos(phase)) / 2.0
            val curved = wave * wave
            val factor = (0.04 + 0.68 * curved).toFloat()
            targetColor = LedState.scaleColor(baseColor, factor)
            nextDelay = 140L
        } else if (effectivePercent <= 14) {
            if (now - lastBlinkToggle >= 650L) {
                blinkOn = !blinkOn
                lastBlinkToggle = now
            }
            targetColor = if (blinkOn) baseColor else 0x00000000
            nextDelay = 650L
        } else {
            blinkOn = true
            targetColor = baseColor
            nextDelay = 2000L
        }

        LedState.activeColor = targetColor

        try {
            if (lightDev.id != activeLightDeviceId || lightsSession == null) {
                closeSession()
                activeRgbLight = lightDev.lightsManager.lights.firstOrNull { it.hasRgbControl() }
                if (activeRgbLight != null) {
                    lightsSession = lightDev.lightsManager.openSession()
                    activeLightDeviceId = lightDev.id
                }
            }

            val light = activeRgbLight
            val session = lightsSession
            if (light != null && session != null && targetColor != lastAppliedColor) {
                val state = LightState.Builder().setColor(targetColor).build()
                val req = LightsRequest.Builder().addLight(light, state).build()
                session.requestLights(req)
                lastAppliedColor = targetColor
                LedState.lastError = ""
            }
        } catch (e: Exception) {
            LedState.lastError = "LED Hatası: ${e.message}"
            closeSession()
            cachedLightDev = null
        }

        return nextDelay
    }

    override fun onDestroy() {
        LedState.onStateChanged = null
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
    private lateinit var tvColorName: TextView
    private lateinit var colorBar: View
    private lateinit var btnToggle: Button
    private lateinit var tvManualLabel: TextView
    private lateinit var tvLog: TextView

    private val uiTicker = object : Runnable {
        override fun run() {
            refreshUi()
            val delay = if (LedState.isCharging || (LedState.manualTestMode && LedState.manualChargingTest)) {
                160L
            } else {
                600L
            }
            uiHandler.postDelayed(this, delay)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LedState.loadPrefs(this)
        inputManager = getSystemService(Context.INPUT_SERVICE) as InputManager

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            setPadding(48, 56, 48, 56)
        }

        val tvTitle = TextView(this).apply {
            text = "DualSense Battery Gauge v0.3"
            textSize = 22f
            setTextColor(Color.WHITE)
        }

        tvBattery = TextView(this).apply {
            text = "--%"
            textSize = 52f
            setTextColor(Color.WHITE)
            setPadding(0, 20, 0, 4)
        }

        tvStatus = TextView(this).apply {
            text = "Hazır"
            textSize = 15f
            setTextColor(Color.parseColor("#B0B8C8"))
        }

        tvColorName = TextView(this).apply {
            text = "Renk: -"
            textSize = 14f
            setTextColor(Color.parseColor("#7D889C"))
            setPadding(0, 4, 0, 20)
        }

        colorBar = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                40
            ).apply { bottomMargin = 24 }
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
                uiHandler.postDelayed({ refreshUi() }, 250L)
            }
        }

        val swPalette = Switch(this).apply {
            text = "4 Renkli Sade Mod (DSX Tarzı)"
            setTextColor(Color.WHITE)
            isChecked = LedState.useSimpleFiveTier
            setPadding(0, 32, 0, 12)
            setOnCheckedChangeListener { _, isChecked ->
                LedState.saveSimpleMode(this@MainActivity, isChecked)
                refreshUi()
            }
        }

        val swTest = Switch(this).apply {
            text = "Manuel Renk Testi (Pili Taklit Et)"
            setTextColor(Color.WHITE)
            isChecked = LedState.manualTestMode
            setPadding(0, 12, 0, 12)
            setOnCheckedChangeListener { _, isChecked ->
                LedState.manualTestMode = isChecked
                LedState.triggerUpdate()
                refreshUi()
            }
        }

        val swChargeTest = Switch(this).apply {
            text = "Şarj Nefesini Test Et (Manuel Modda)"
            setTextColor(Color.WHITE)
            isChecked = LedState.manualChargingTest
            setPadding(0, 8, 0, 12)
            setOnCheckedChangeListener { _, isChecked ->
                LedState.manualChargingTest = isChecked
                LedState.triggerUpdate()
                refreshUi()
            }
        }

        tvManualLabel = TextView(this).apply {
            text = "Test Değeri: %100"
            textSize = 15f
            setTextColor(Color.parseColor("#B0B8C8"))
            setPadding(0, 8, 0, 8)
        }

        val seekBar = SeekBar(this).apply {
            max = 9
            progress = 9
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    val pct = (p + 1) * 10
                    LedState.manualPercent = pct
                    val (_, name) = LedState.colorInfoForPercent(pct, LedState.useSimpleFiveTier)
                    val suffix = if (pct <= 10 && !LedState.manualChargingTest) " • Yanıp Söner" else ""
                    tvManualLabel.text = "Test Değeri: %$pct ($name$suffix)"
                    LedState.triggerUpdate()
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }

                val tvLogTitle = TextView(this).apply {
            text = "Cihaz Teşhis Bilgisi:"
            setTextColor(Color.parseColor("#8A94A6"))
            setPadding(0, 32, 0, 8)
        }

        tvLog = TextView(this).apply {
            text = ""
            textSize = 13f
            setTextColor(Color.parseColor("#9EF0B5"))
        }

        root.addView(tvTitle)
        root.addView(tvBattery)
        root.addView(tvStatus)
        root.addView(tvColorName)
        root.addView(colorBar)
        root.addView(btnToggle)
        root.addView(swPalette)
        root.addView(swTest)
        root.addView(swChargeTest)
        root.addView(tvManualLabel)
        root.addView(seekBar)
        root.addView(tvLogTitle)
        root.addView(tvLog)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.BLACK)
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
                val bs = battDev.batteryState
                LedState.batteryPercent = (bs.capacity * 100f).toInt().coerceIn(0, 100)
                LedState.isCharging = bs.status == BatteryState.STATUS_CHARGING
                LedState.batteryStatusText = "Servis kapalı (Kol bağlı)"
            } else {
                LedState.batteryPercent = -1
                LedState.isCharging = false
                LedState.batteryStatusText = "Servis kapalı"
            }
        }

        tvBattery.text = if (LedState.batteryPercent >= 0) "%${LedState.batteryPercent}" else "--%"
        tvStatus.text = LedState.batteryStatusText
        tvColorName.text = "Aktif Renk: ${LedState.activeColorName}"
        colorBar.setBackgroundColor(
            if (LedState.activeColor == 0) Color.DKGRAY else LedState.activeColor
        )
        btnToggle.text = if (LedState.isServiceRunning) "Servisi Durdur" else "Servisi Başlat"

        val errLine = if (LedState.lastError.isNotEmpty()) "\n${LedState.lastError}" else ""
        tvLog.text = LedState.deviceLog + errLine
    }
}

