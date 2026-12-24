package pl.custom.miboxlauncher

import android.graphics.Color

object AppConfig {
    const val CITY_NAME = "Brzeg"
    const val LAT = 50.8608
    const val LON = 17.4674

    private val brzegUrl = "https://" + "streaming.airmax.pl" + "/brzegk1/tracks-v1/mono.m3u8"
    private val wroclawUrl = "https://" + "hoktastream1.webcamera.pl" + "/wroclaw_przed_cam_16c68e/wroclaw_przed_cam_16c68e.stream/chunks.m3u8"

    val liveCameras = listOf(
        "📷 Brzeg – Rynek (Na żywo)" to brzegUrl,
        "📷 Wrocław – Rynek (Na żywo)" to wroclawUrl
    )

    @Volatile var isNightMode: Boolean = false
    @Volatile var currentCondition: String = "CLEAR"
    private var lastUrl: String = ""

    val textPrimary: Int get() = if (isNightMode) Color.parseColor("#F8FAFC") else Color.parseColor("#0F172A")
    val textSecondary: Int get() = if (isNightMode) Color.parseColor("#CBD5E1") else Color.parseColor("#1E293B")
    val accentBlue: Int get() = if (isNightMode) Color.parseColor("#38BDF8") else Color.parseColor("#0284C7")
    val cardGlassBg: Int get() = if (isNightMode) Color.parseColor("#CC0F172A") else Color.parseColor("#CCFFFFFF")
    val cardBorder: Int get() = if (isNightMode) Color.parseColor("#6638BDF8") else Color.parseColor("#FFFFFFFF")
    val textShadowColor: Int get() = if (isNightMode) Color.parseColor("#CC000000") else Color.parseColor("#CCFFFFFF")

    private val p = "https://" + "picsum.photos" + "/id/"
    private val snowDay = listOf(p+"1036/1280/720.jpg", p+"1018/1280/720.jpg", p+"866/1280/720.jpg", p+"974/1280/720.jpg")
    private val snowNight = listOf(p+"1002/1280/720.jpg", p+"903/1280/720.jpg", p+"724/1280/720.jpg", p+"548/1280/720.jpg")
    private val rainDay = listOf(p+"1015/1280/720.jpg", p+"1043/1280/720.jpg", p+"103/1280/720.jpg", p+"171/1280/720.jpg")
    private val rainNight = listOf(p+"1021/1280/720.jpg", p+"1039/1280/720.jpg", p+"299/1280/720.jpg", p+"411/1280/720.jpg")
    private val clearDay = listOf(p+"1011/1280/720.jpg", p+"10/1280/720.jpg", p+"11/1280/720.jpg", p+"28/1280/720.jpg")
    private val clearNight = listOf(p+"1042/1280/720.jpg", p+"120/1280/720.jpg", p+"257/1280/720.jpg", p+"535/1280/720.jpg")

    fun getMatchingWallpaperUrl(): String {
        val list = when (currentCondition) {
            "SNOW" -> if (isNightMode) snowNight else snowDay
            "RAIN" -> if (isNightMode) rainNight else rainDay
            else -> if (isNightMode) clearNight else clearDay
        }
        val candidates = list.filter { it != lastUrl }
        val chosen = (candidates.ifEmpty { list }).random()
        lastUrl = chosen
        return chosen
    }
}
