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
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt

data class LangPack(
    val percentPrefix: Boolean,
    val unknown: String,
    val scanning: String,
    val ready: String,
    val none: String,
    val batShort: String,
    val noControllerFound: String,
    val channelName: String,
    val searchingDualSense: String,
    val waitingDualSense: String,
    val chargingBreathing: String,
    val full: String,
    val onBattery: String,
    val connected: String,
    val controllerDisconnected: String,
    val serviceStoppedConnected: String,
    val serviceStopped: String,
    val testPrefix: String,
    val testModePrefix: String,
    val chargeBreathShort: String,
    val batteryLabel: String,
    val ledError: String,
    val activeColor: String,
    val startService: String,
    val stopService: String,
    val simpleModeSwitch: String,
    val manualTestSwitch: String,
    val chargeBreathSwitch: String,
    val testValueLabel: String,
    val blinking: String,
    val diagnosticsTitle: String,
    val cGreenFull: String,
    val cYellowMed: String,
    val cOrangeLow: String,
    val cRedLow: String,
    val cCriticalRed: String,
    val cDarkBlue: String,
    val cIceBlue: String,
    val cTurquoise: String,
    val cPureGreen: String,
    val cBrightYellow: String,
    val cOrange: String,
    val cPurple: String,
    val cFuchsia: String,
    val cSolidRed: String
)

object L10n {
    private val en = LangPack(
        percentPrefix = false,
        unknown = "Unknown",
        scanning = "Scanning...",
        ready = "Ready",
        none = "N/A",
        batShort = "Bat",
        noControllerFound = "No Bluetooth controller found.",
        channelName = "DS Gauge Battery Monitor",
        searchingDualSense = "Searching for DualSense...",
        waitingDualSense = "Waiting for DualSense...",
        chargingBreathing = "Charging (Breathing)",
        full = "Fully Charged",
        onBattery = "On Battery",
        connected = "Connected",
        controllerDisconnected = "Controller not connected",
        serviceStoppedConnected = "Service stopped (Controller connected)",
        serviceStopped = "Service stopped",
        testPrefix = "Test",
        testModePrefix = "Test Mode",
        chargeBreathShort = "Charging Breath",
        batteryLabel = "Battery",
        ledError = "LED Error",
        activeColor = "Active Color",
        startService = "Start Service",
        stopService = "Stop Service",
        simpleModeSwitch = "4-Color Simple Mode (DSX Style)",
        manualTestSwitch = "Manual Color Test (Simulate Battery)",
        chargeBreathSwitch = "Test Charging Breath (Manual Mode)",
        testValueLabel = "Test Value",
        blinking = "Blinking",
        diagnosticsTitle = "Device Diagnostics:",
        cGreenFull = "Green (Full)",
        cYellowMed = "Yellow (Medium)",
        cOrangeLow = "Orange (Getting Low)",
        cRedLow = "Red (Low)",
        cCriticalRed = "Critical Red",
        cDarkBlue = "Dark Blue",
        cIceBlue = "Ice Blue",
        cTurquoise = "Turquoise",
        cPureGreen = "Pure Green",
        cBrightYellow = "Bright Yellow",
        cOrange = "Orange",
        cPurple = "Purple",
        cFuchsia = "Fuchsia",
        cSolidRed = "Solid Red"
    )

    private val tr = LangPack(
        percentPrefix = true,
        unknown = "Bilinmiyor",
        scanning = "Taranıyor...",
        ready = "Hazır",
        none = "yok",
        batShort = "Pil",
        noControllerFound = "Bluetooth oyun kolu bulunamadı.",
        channelName = "DS Gauge Pil Takibi",
        searchingDualSense = "DualSense aranıyor...",
        waitingDualSense = "DualSense bekleniyor...",
        chargingBreathing = "Şarj Oluyor (Nefes)",
        full = "Tam Dolu",
        onBattery = "Pilde",
        connected = "Bağlı",
        controllerDisconnected = "Kol bağlı değil",
        serviceStoppedConnected = "Servis kapalı (Kol bağlı)",
        serviceStopped = "Servis kapalı",
        testPrefix = "Test",
        testModePrefix = "Test Modu",
        chargeBreathShort = "Şarj Nefesi",
        batteryLabel = "Pil",
        ledError = "LED Hatası",
        activeColor = "Aktif Renk",
        startService = "Servisi Başlat",
        stopService = "Servisi Durdur",
        simpleModeSwitch = "4 Renkli Sade Mod (DSX Tarzı)",
        manualTestSwitch = "Manuel Renk Testi (Pili Taklit Et)",
        chargeBreathSwitch = "Şarj Nefesini Test Et (Manuel Modda)",
        testValueLabel = "Test Değeri",
        blinking = "Yanıp Söner",
        diagnosticsTitle = "Cihaz Teşhis Bilgisi:",
        cGreenFull = "Yeşil (Dolu)",
        cYellowMed = "Sarı (Orta)",
        cOrangeLow = "Turuncu (Azalıyor)",
        cRedLow = "Kırmızı (Düşük)",
        cCriticalRed = "Kritik Kırmızı",
        cDarkBlue = "Koyu Mavi",
        cIceBlue = "Buz Mavisi",
        cTurquoise = "Turkuaz",
        cPureGreen = "Saf Yeşil",
        cBrightYellow = "Net Sarı",
        cOrange = "Turuncu",
        cPurple = "Mor",
        cFuchsia = "Fuşya",
        cSolidRed = "Sabit Kırmızı"
    )

    private val de = LangPack(
        percentPrefix = false,
        unknown = "Unbekannt",
        scanning = "Suche läuft...",
        ready = "Bereit",
        none = "k. A.",
        batShort = "Akku",
        noControllerFound = "Kein Bluetooth-Controller gefunden.",
        channelName = "DS Gauge Akku-Überwachung",
        searchingDualSense = "Suche nach DualSense...",
        waitingDualSense = "Warte auf DualSense...",
        chargingBreathing = "Lädt (Atmend)",
        full = "Voll geladen",
        onBattery = "Akkubetrieb",
        connected = "Verbunden",
        controllerDisconnected = "Controller nicht verbunden",
        serviceStoppedConnected = "Dienst gestoppt (Controller verbunden)",
        serviceStopped = "Dienst gestoppt",
        testPrefix = "Test",
        testModePrefix = "Testmodus",
        chargeBreathShort = "Lade-Atmen",
        batteryLabel = "Akku",
        ledError = "LED-Fehler",
        activeColor = "Aktive Farbe",
        startService = "Dienst starten",
        stopService = "Dienst stoppen",
        simpleModeSwitch = "4-Farben-Modus (DSX-Stil)",
        manualTestSwitch = "Manueller Farbtest (Akku simulieren)",
        chargeBreathSwitch = "Lade-Atmen testen (Manueller Modus)",
        testValueLabel = "Testwert",
        blinking = "Blinkt",
        diagnosticsTitle = "Gerätediagnose:",
        cGreenFull = "Grün (Voll)",
        cYellowMed = "Gelb (Mittel)",
        cOrangeLow = "Orange (Wird schwach)",
        cRedLow = "Rot (Niedrig)",
        cCriticalRed = "Kritisch Rot",
        cDarkBlue = "Dunkelblau",
        cIceBlue = "Eisblau",
        cTurquoise = "Türkis",
        cPureGreen = "Reines Grün",
        cBrightYellow = "Klares Gelb",
        cOrange = "Orange",
        cPurple = "Lila",
        cFuchsia = "Fuchsia",
        cSolidRed = "Dauerrot"
    )

    private val fr = LangPack(
        percentPrefix = false,
        unknown = "Inconnu",
        scanning = "Recherche...",
        ready = "Prêt",
        none = "N/D",
        batShort = "Bat",
        noControllerFound = "Aucune manette Bluetooth trouvée.",
        channelName = "Suivi batterie DS Gauge",
        searchingDualSense = "Recherche de DualSense...",
        waitingDualSense = "En attente de DualSense...",
        chargingBreathing = "En charge (Respiration)",
        full = "Chargée",
        onBattery = "Sur batterie",
        connected = "Connectée",
        controllerDisconnected = "Manette non connectée",
        serviceStoppedConnected = "Service arrêté (Manette connectée)",
        serviceStopped = "Service arrêté",
        testPrefix = "Test",
        testModePrefix = "Mode test",
        chargeBreathShort = "Respiration charge",
        batteryLabel = "Batterie",
        ledError = "Erreur LED",
        activeColor = "Couleur active",
        startService = "Démarrer le service",
        stopService = "Arrêter le service",
        simpleModeSwitch = "Mode simple 4 couleurs (Style DSX)",
        manualTestSwitch = "Test manuel (Simuler la batterie)",
        chargeBreathSwitch = "Tester la respiration (Mode manuel)",
        testValueLabel = "Valeur de test",
        blinking = "Clignotant",
        diagnosticsTitle = "Diagnostic de l'appareil :",
        cGreenFull = "Vert (Plein)",
        cYellowMed = "Jaune (Moyen)",
        cOrangeLow = "Orange (Baisse)",
        cRedLow = "Rouge (Faible)",
        cCriticalRed = "Rouge critique",
        cDarkBlue = "Bleu foncé",
        cIceBlue = "Bleu glacier",
        cTurquoise = "Turquoise",
        cPureGreen = "Vert pur",
        cBrightYellow = "Jaune vif",
        cOrange = "Orange",
        cPurple = "Violet",
        cFuchsia = "Fuchsia",
        cSolidRed = "Rouge fixe"
    )

    private val it = LangPack(
        percentPrefix = false,
        unknown = "Sconosciuto",
        scanning = "Scansione...",
        ready = "Pronto",
        none = "N/D",
        batShort = "Bat",
        noControllerFound = "Nessun controller Bluetooth trovato.",
        channelName = "Monitor batteria DS Gauge",
        searchingDualSense = "Ricerca DualSense...",
        waitingDualSense = "In attesa di DualSense...",
        chargingBreathing = "In carica (Respiro)",
        full = "Carica completa",
        onBattery = "A batteria",
        connected = "Connesso",
        controllerDisconnected = "Controller non connesso",
        serviceStoppedConnected = "Servizio fermo (Controller connesso)",
        serviceStopped = "Servizio fermo",
        testPrefix = "Test",
        testModePrefix = "Modalità test",
        chargeBreathShort = "Respiro carica",
        batteryLabel = "Batteria",
        ledError = "Errore LED",
        activeColor = "Colore attivo",
        startService = "Avvia servizio",
        stopService = "Ferma servizio",
        simpleModeSwitch = "Modalità semplice 4 colori (Stile DSX)",
        manualTestSwitch = "Test manuale colori (Simula batteria)",
        chargeBreathSwitch = "Testa respiro ricarica (Modalità manuale)",
        testValueLabel = "Valore test",
        blinking = "Lampeggiante",
        diagnosticsTitle = "Diagnostica dispositivo:",
        cGreenFull = "Verde (Pieno)",
        cYellowMed = "Giallo (Medio)",
        cOrangeLow = "Arancione (In calo)",
        cRedLow = "Rosso (Basso)",
        cCriticalRed = "Rosso critico",
        cDarkBlue = "Blu scuro",
        cIceBlue = "Blu ghiaccio",
        cTurquoise = "Turchese",
        cPureGreen = "Verde puro",
        cBrightYellow = "Giallo vivo",
        cOrange = "Arancione",
        cPurple = "Viola",
        cFuchsia = "Fucsia",
        cSolidRed = "Rosso fisso"
    )

    private val es = LangPack(
        percentPrefix = false,
        unknown = "Desconocido",
        scanning = "Escaneando...",
        ready = "Listo",
        none = "N/D",
        batShort = "Bat",
        noControllerFound = "No se encontró mando Bluetooth.",
        channelName = "Monitor de batería DS Gauge",
        searchingDualSense = "Buscando DualSense...",
        waitingDualSense = "Esperando DualSense...",
        chargingBreathing = "Cargando (Respiración)",
        full = "Carga completa",
        onBattery = "Con batería",
        connected = "Conectado",
        controllerDisconnected = "Mando no conectado",
        serviceStoppedConnected = "Servicio detenido (Mando conectado)",
        serviceStopped = "Servicio detenido",
        testPrefix = "Prueba",
        testModePrefix = "Modo prueba",
        chargeBreathShort = "Respiración carga",
        batteryLabel = "Batería",
        ledError = "Error de LED",
        activeColor = "Color activo",
        startService = "Iniciar servicio",
        stopService = "Detener servicio",
        simpleModeSwitch = "Modo simple de 4 colores (Estilo DSX)",
        manualTestSwitch = "Prueba manual de color (Simular batería)",
        chargeBreathSwitch = "Probar respiración de carga (Modo manual)",
        testValueLabel = "Valor de prueba",
        blinking = "Parpadeando",
        diagnosticsTitle = "Diagnóstico del dispositivo:",
        cGreenFull = "Verde (Lleno)",
        cYellowMed = "Amarillo (Medio)",
        cOrangeLow = "Naranja (Bajando)",
        cRedLow = "Rojo (Bajo)",
        cCriticalRed = "Rojo crítico",
        cDarkBlue = "Azul oscuro",
        cIceBlue = "Azul hielo",
        cTurquoise = "Turquesa",
        cPureGreen = "Verde puro",
        cBrightYellow = "Amarillo vivo",
        cOrange = "Naranja",
        cPurple = "Morado",
        cFuchsia = "Fucsia",
        cSolidRed = "Rojo fijo"
    )

    private val pt = LangPack(
        percentPrefix = false,
        unknown = "Desconhecido",
        scanning = "Procurando...",
        ready = "Pronto",
        none = "N/D",
        batShort = "Bat",
        noControllerFound = "Nenhum controle Bluetooth encontrado.",
        channelName = "Monitor de bateria DS Gauge",
        searchingDualSense = "Procurando DualSense...",
        waitingDualSense = "Aguardando DualSense...",
        chargingBreathing = "Carregando (Respiração)",
        full = "Carga completa",
        onBattery = "Na bateria",
        connected = "Conectado",
        controllerDisconnected = "Controle desconectado",
        serviceStoppedConnected = "Serviço parado (Controle conectado)",
        serviceStopped = "Serviço parado",
        testPrefix = "Teste",
        testModePrefix = "Modo teste",
        chargeBreathShort = "Respiração carga",
        batteryLabel = "Bateria",
        ledError = "Erro de LED",
        activeColor = "Cor ativa",
        startService = "Iniciar serviço",
        stopService = "Parar serviço",
        simpleModeSwitch = "Modo simples 4 cores (Estilo DSX)",
        manualTestSwitch = "Teste manual de cor (Simular bateria)",
        chargeBreathSwitch = "Testar respiração de carga (Modo manual)",
        testValueLabel = "Valor de teste",
        blinking = "Piscando",
        diagnosticsTitle = "Diagnóstico do dispositivo:",
        cGreenFull = "Verde (Cheio)",
        cYellowMed = "Amarelo (Médio)",
        cOrangeLow = "Laranja (Baixando)",
        cRedLow = "Vermelho (Baixo)",
        cCriticalRed = "Vermelho crítico",
        cDarkBlue = "Azul escuro",
        cIceBlue = "Azul gelo",
        cTurquoise = "Turquesa",
        cPureGreen = "Verde puro",
        cBrightYellow = "Amarelo vivo",
        cOrange = "Laranja",
        cPurple = "Roxo",
        cFuchsia = "Fúcsia",
        cSolidRed = "Vermelho fixo"
    )

    private val ru = LangPack(
        percentPrefix = false,
        unknown = "Неизвестно",
        scanning = "Поиск...",
        ready = "Готово",
        none = "нет",
        batShort = "Зар",
        noControllerFound = "Bluetooth-геймпад не найден.",
        channelName = "Мониторинг заряда DS Gauge",
        searchingDualSense = "Поиск DualSense...",
        waitingDualSense = "Ожидание DualSense...",
        chargingBreathing = "Зарядка (Дыхание)",
        full = "Полный заряд",
        onBattery = "От батареи",
        connected = "Подключён",
        controllerDisconnected = "Геймпад не подключён",
        serviceStoppedConnected = "Служба остановлена (Геймпад подключён)",
        serviceStopped = "Служба остановлена",
        testPrefix = "Тест",
        testModePrefix = "Режим теста",
        chargeBreathShort = "Дыхание зарядки",
        batteryLabel = "Заряд",
        ledError = "Ошибка LED",
        activeColor = "Активный цвет",
        startService = "Запустить службу",
        stopService = "Остановить службу",
        simpleModeSwitch = "Простой 4-цветный режим (стиль DSX)",
        manualTestSwitch = "Ручной тест цвета (имитация заряда)",
        chargeBreathSwitch = "Тест дыхания зарядки (в ручном режиме)",
        testValueLabel = "Тестовое значение",
        blinking = "Мигает",
        diagnosticsTitle = "Диагностика устройства:",
        cGreenFull = "Зелёный (Полный)",
        cYellowMed = "Жёлтый (Средний)",
        cOrangeLow = "Оранжевый (Снижается)",
        cRedLow = "Красный (Низкий)",
        cCriticalRed = "Критический красный",
        cDarkBlue = "Тёмно-синий",
        cIceBlue = "Ледяной синий",
        cTurquoise = "Бирюзовый",
        cPureGreen = "Чистый зелёный",
        cBrightYellow = "Ярко-жёлтый",
        cOrange = "Оранжевый",
        cPurple = "Фиолетовый",
        cFuchsia = "Фуксия",
        cSolidRed = "Постоянный красный"
    )

    private val zh = LangPack(
        percentPrefix = false,
        unknown = "未知",
        scanning = "正在扫描...",
        ready = "就绪",
        none = "无",
        batShort = "电量",
        noControllerFound = "未找到蓝牙手柄。",
        channelName = "DS Gauge 电量监控",
        searchingDualSense = "正在搜索 DualSense...",
        waitingDualSense = "等待连接 DualSense...",
        chargingBreathing = "充电中（呼吸灯）",
        full = "已充满",
        onBattery = "使用电池",
        connected = "已连接",
        controllerDisconnected = "手柄未连接",
        serviceStoppedConnected = "服务已停止（手柄已连接）",
        serviceStopped = "服务已停止",
        testPrefix = "测试",
        testModePrefix = "测试模式",
        chargeBreathShort = "充电呼吸",
        batteryLabel = "电量",
        ledError = "LED 错误",
        activeColor = "当前颜色",
        startService = "启动服务",
        stopService = "停止服务",
        simpleModeSwitch = "4色简洁模式（DSX 风格）",
        manualTestSwitch = "手动颜色测试（模拟电量）",
        chargeBreathSwitch = "测试充电呼吸效果（手动模式）",
        testValueLabel = "测试数值",
        blinking = "闪烁",
        diagnosticsTitle = "设备诊断信息：",
        cGreenFull = "绿色（满电）",
        cYellowMed = "黄色（中等）",
        cOrangeLow = "橙色（偏低）",
        cRedLow = "红色（低电量）",
        cCriticalRed = "危急红色",
        cDarkBlue = "深蓝色",
        cIceBlue = "冰蓝色",
        cTurquoise = "青绿色",
        cPureGreen = "纯绿色",
        cBrightYellow = "亮黄色",
        cOrange = "橙色",
        cPurple = "紫色",
        cFuchsia = "洋红色",
        cSolidRed = "常亮红色"
    )

    private val ko = LangPack(
        percentPrefix = false,
        unknown = "알 수 없음",
        scanning = "검색 중...",
        ready = "준비됨",
        none = "없음",
        batShort = "배터리",
        noControllerFound = "블루투스 컨트롤러를 찾을 수 없습니다.",
        channelName = "DS Gauge 배터리 모니터",
        searchingDualSense = "DualSense 검색 중...",
        waitingDualSense = "DualSense 대기 중...",
        chargingBreathing = "충전 중 (숨쉬기)",
        full = "완충됨",
        onBattery = "배터리 사용 중",
        connected = "연결됨",
        controllerDisconnected = "컨트롤러 미연결",
        serviceStoppedConnected = "서비스 중지됨 (컨트롤러 연결됨)",
        serviceStopped = "서비스 중지됨",
        testPrefix = "테스트",
        testModePrefix = "테스트 모드",
        chargeBreathShort = "충전 숨쉬기",
        batteryLabel = "배터리",
        ledError = "LED 오류",
        activeColor = "활성 색상",
        startService = "서비스 시작",
        stopService = "서비스 중지",
        simpleModeSwitch = "4색 간편 모드 (DSX 스타일)",
        manualTestSwitch = "수동 색상 테스트 (배터리 시뮬레이션)",
        chargeBreathSwitch = "충전 숨쉬기 테스트 (수동 모드)",
        testValueLabel = "테스트 값",
        blinking = "깜박임",
        diagnosticsTitle = "장치 진단 정보:",
        cGreenFull = "초록 (완충)",
        cYellowMed = "노랑 (보통)",
        cOrangeLow = "주황 (부족)",
        cRedLow = "빨강 (낮음)",
        cCriticalRed = "위험 빨강",
        cDarkBlue = "진한 파랑",
        cIceBlue = "아이스 블루",
        cTurquoise = "청록",
        cPureGreen = "순수 초록",
        cBrightYellow = "선명한 노랑",
        cOrange = "주황",
        cPurple = "보라",
        cFuchsia = "푸시아",
        cSolidRed = "고정 빨강"
    )

    private val ja = LangPack(
        percentPrefix = false,
        unknown = "不明",
        scanning = "スキャン中...",
        ready = "準備完了",
        none = "なし",
        batShort = "電池",
        noControllerFound = "Bluetoothコントローラーが見つかりません。",
        channelName = "DS Gauge バッテリー監視",
        searchingDualSense = "DualSense を検索中...",
        waitingDualSense = "DualSense を待機中...",
        chargingBreathing = "充電中（ブリージング）",
        full = "充電完了",
        onBattery = "バッテリー駆動",
        connected = "接続済み",
        controllerDisconnected = "コントローラー未接続",
        serviceStoppedConnected = "サービス停止中（接続済み）",
        serviceStopped = "サービス停止中",
        testPrefix = "テスト",
        testModePrefix = "テストモード",
        chargeBreathShort = "充電ブリージング",
        batteryLabel = "バッテリー",
        ledError = "LEDエラー",
        activeColor = "現在の色",
        startService = "サービスを開始",
        stopService = "サービスを停止",
        simpleModeSwitch = "4色シンプルモード (DSX風)",
        manualTestSwitch = "手動カラーテスト (バッテリー模擬)",
        chargeBreathSwitch = "充電ブリージングテスト (手動時)",
        testValueLabel = "テスト値",
        blinking = "点滅",
        diagnosticsTitle = "デバイス診断情報:",
        cGreenFull = "緑 (満充電)",
        cYellowMed = "黄 (中)",
        cOrangeLow = "オレンジ (低下)",
        cRedLow = "赤 (低)",
        cCriticalRed = "危険レッド",
        cDarkBlue = "ダークブルー",
        cIceBlue = "アイスブルー",
        cTurquoise = "ターコイズ",
        cPureGreen = "ピュアグリーン",
        cBrightYellow = "ブライトイエロー",
        cOrange = "オレンジ",
        cPurple = "パープル",
        cFuchsia = "フクシア",
        cSolidRed = "点灯レッド"
    )

    private val packs: Map<String, LangPack> = mapOf(
        "en" to en,
        "tr" to tr,
        "de" to de,
        "fr" to fr,
        "it" to it,
        "es" to es,
        "pt" to pt,
        "ru" to ru,
        "zh" to zh,
        "ko" to ko,
        "ja" to ja
    )

    val current: LangPack
        get() = packs[Locale.getDefault().language.lowercase(Locale.ROOT)] ?: en

    fun fmtPercent(percent: Int): String {
        return if (current.percentPrefix) "%$percent" else "$percent%"
    }
}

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
    var batteryStatusText: String = L10n.current.unknown
    var activeColor: Int = 0
    var activeColorName: String = "-"
    var lastError: String = ""
    var deviceLog: String = L10n.current.scanning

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
        val s = L10n.current
        val (hex, name) = if (simpleFiveTier) {
            when {
                percent >= 75 -> "#00FF00" to s.cGreenFull
                percent >= 45 -> "#FFE600" to s.cYellowMed
                percent >= 25 -> "#FF3B00" to s.cOrangeLow
                percent >= 15 -> "#FF0000" to s.cRedLow
                else -> "#FF0000" to s.cCriticalRed
            }
        } else {
            when {
                percent >= 95 -> "#0000FF" to s.cDarkBlue
                percent >= 85 -> "#0099FF" to s.cIceBlue
                percent >= 75 -> "#00FFFF" to s.cTurquoise
                percent >= 65 -> "#00FF00" to s.cPureGreen
                percent >= 55 -> "#FFE600" to s.cBrightYellow
                percent >= 45 -> "#FF3B00" to s.cOrange
                percent >= 35 -> "#7700FF" to s.cPurple
                percent >= 25 -> "#FF0099" to s.cFuchsia
                percent >= 15 -> "#FF0000" to s.cSolidRed
                else -> "#FF0000" to s.cCriticalRed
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
        val s = L10n.current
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
                    L10n.fmtPercent((bs.capacity * 100f).toInt())
                } else {
                    s.none
                }
                sb.append("• ${d.name} [V:${d.vendorId.toString(16)} P:${d.productId.toString(16)}] ${s.batShort}:$capStr RGB:${rgbLights.size}\n")
            }
            if (bs.isPresent && !bs.capacity.isNaN() && (battDev == null || isSony)) {
                battDev = d
            }
            if (rgbLights.isNotEmpty() && (lightDev == null || isSony)) {
                lightDev = d
            }
        }
        if (sb.isEmpty()) sb.append(s.noControllerFound)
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
            L10n.current.channelName,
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

        val notif = buildNotification(L10n.current.searchingDualSense, -1, false)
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
        val s = L10n.current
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
                    BatteryState.STATUS_CHARGING -> s.chargingBreathing
                    BatteryState.STATUS_FULL -> s.full
                    BatteryState.STATUS_DISCHARGING -> s.onBattery
                    else -> s.connected
                }
            } else {
                LedState.batteryPercent = -1
                LedState.isCharging = false
                LedState.batteryStatusText = s.controllerDisconnected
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
            LedState.manualTestMode && effectiveCharging -> "${s.testPrefix}: ${L10n.fmtPercent(effectivePercent)} (${s.chargeBreathShort})"
            LedState.manualTestMode -> "${s.testModePrefix}: ${L10n.fmtPercent(effectivePercent)}"
            LedState.batteryPercent >= 0 -> "${s.batteryLabel}: ${L10n.fmtPercent(LedState.batteryPercent)} • ${LedState.batteryStatusText}"
            else -> s.waitingDualSense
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
            LedState.lastError = "${s.ledError}: ${e.message}"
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
        val s = L10n.current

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
            text = s.ready
            textSize = 15f
            setTextColor(Color.parseColor("#B0B8C8"))
        }

        tvColorName = TextView(this).apply {
            text = "${s.activeColor}: -"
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
            text = s.startService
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
            text = s.simpleModeSwitch
            setTextColor(Color.WHITE)
            isChecked = LedState.useSimpleFiveTier
            setPadding(0, 32, 0, 12)
            setOnCheckedChangeListener { _, isChecked ->
                LedState.saveSimpleMode(this@MainActivity, isChecked)
                refreshUi()
            }
        }

        val swTest = Switch(this).apply {
            text = s.manualTestSwitch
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
            text = s.chargeBreathSwitch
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
            text = "${s.testValueLabel}: ${L10n.fmtPercent(100)}"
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
                    val cur = L10n.current
                    val (_, name) = LedState.colorInfoForPercent(pct, LedState.useSimpleFiveTier)
                    val suffix = if (pct <= 10 && !LedState.manualChargingTest) " • ${cur.blinking}" else ""
                    tvManualLabel.text = "${cur.testValueLabel}: ${L10n.fmtPercent(pct)} ($name$suffix)"
                    LedState.triggerUpdate()
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }

        val tvLogTitle = TextView(this).apply {
            text = s.diagnosticsTitle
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
        val s = L10n.current
        if (!LedState.isServiceRunning) {
            val (battDev, _, log) = LedState.scanDevices(inputManager)
            LedState.deviceLog = log
            if (battDev != null) {
                val bs = battDev.batteryState
                LedState.batteryPercent = (bs.capacity * 100f).toInt().coerceIn(0, 100)
                LedState.isCharging = bs.status == BatteryState.STATUS_CHARGING
                LedState.batteryStatusText = s.serviceStoppedConnected
            } else {
                LedState.batteryPercent = -1
                LedState.isCharging = false
                LedState.batteryStatusText = s.serviceStopped
            }
        }

        tvBattery.text = if (LedState.batteryPercent >= 0) L10n.fmtPercent(LedState.batteryPercent) else "--%"
        tvStatus.text = LedState.batteryStatusText
        tvColorName.text = "${s.activeColor}: ${LedState.activeColorName}"
        colorBar.setBackgroundColor(
            if (LedState.activeColor == 0) Color.DKGRAY else LedState.activeColor
        )
        btnToggle.text = if (LedState.isServiceRunning) s.stopService else s.startService

        val errLine = if (LedState.lastError.isNotEmpty()) "\n${LedState.lastError}" else ""
        tvLog.text = LedState.deviceLog + errLine
    }
}
