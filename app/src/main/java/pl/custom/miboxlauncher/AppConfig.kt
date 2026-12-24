package pl.custom.miboxlauncher

import android.graphics.Color

object AppConfig {
    const val CITY_NAME = "Brzeg"
    const val LAT = 50.8608
    const val LON = 17.4674

    // Lista 2 kamer na żywo (Brzeg Rynek + Wrocław Rynek)
    private val brzegUrl = "https://" + "streaming.airmax.pl" + "/brzegk1/tracks-v1/mono.m3u8"
    private val wroclawUrl = "https://" + "hoktastream1.webcamera.pl" + "/wroclaw_przed_cam_16c68e/wroclaw_przed_cam_16c68e.stream/chunks.m3u8"

    val liveCameras = listOf(
        "📷 Brzeg – Rynek (Na żywo)" to brzegUrl,
        "📷 Wrocław – Rynek (Na żywo)" to wroclawUrl
    )

    @Volatile var isNightMode: Boolean = false
    @Volatile var currentCondition: String = "CLEAR"

    val textPrimary: Int get() = if (isNightMode) Color.parseColor("#F8FAFC") else Color.parseColor("#0F172A")
    val textSecondary: Int get() = if (isNightMode) Color.parseColor("#CBD5E1") else Color.parseColor("#1E293B")
    val accentBlue: Int get() = if (isNightMode) Color.parseColor("#38BDF8") else Color.parseColor("#0284C7")
    val cardGlassBg: Int get() = if (isNightMode) Color.parseColor("#CC0F172A") else Color.parseColor("#CCFFFFFF")
    val cardBorder: Int get() = if (isNightMode) Color.parseColor("#6638BDF8") else Color.parseColor("#FFFFFFFF")
    val textShadowColor: Int get() = if (isNightMode) Color.parseColor("#CC000000") else Color.parseColor("#CCFFFFFF")

    private val wikiBase = "https://" + "upload.wikimedia.org" + "/wikipedia/commons/thumb/"
    private val snowDay = listOf(wikiBase + "6/62/Morskie_Oko%2C_Tatry.jpg/1280px-Morskie_Oko%2C_Tatry.jpg")
    private val snowNight = listOf(wikiBase + "a/aa/Polarlicht_2.jpg/1280px-Polarlicht_2.jpg")
    private val rainDay = listOf(wikiBase + "3/36/Hopetoun_falls.jpg/1280px-Hopetoun_falls.jpg")
    private val rainNight = listOf(wikiBase + "c/c5/Night_rain_in_Tokyo.jpg/1280px-Night_rain_in_Tokyo.jpg")
    private val clearDay = listOf(wikiBase + "c/c8/Altja_j%C3%B5gi_Lahemaal.jpg/1280px-Altja_j%C3%B5gi_Lahemaal.jpg")
    private val clearNight = listOf(wikiBase + "6/60/Milky_Way_Night_Sky_Black_Rock_Desert_Nevada.jpg/1280px-Milky_Way_Night_Sky_Black_Rock_Desert_Nevada.jpg")

    fun getMatchingWallpaperUrl(): String = when (currentCondition) {
        "SNOW" -> if (isNightMode) snowNight else snowDay
        "RAIN" -> if (isNightMode) rainNight else rainDay
        else -> if (isNightMode) clearNight else clearDay
    }.random()
}
