package pl.custom.miboxlauncher

import android.graphics.Color

object AppConfig {
    // Lokalizacja: Brzeg
    const val CITY_NAME = "Brzeg"
    const val LAT = 50.8608
    const val LON = 17.4674

    // Stały strumień na żywo: Rynek w Brzegu
    val brzegStreamUrl = "https://" + "streaming.airmax.pl" + "/brzegk1/tracks-v1/mono.m3u8"

    // Tryb dnia i nocy (aktualizowany automatycznie według wschodu i zachodu słońca)
    @Volatile var isNightMode: Boolean = false
    @Volatile var currentCondition: String = "CLEAR" // CLEAR, RAIN, SNOW

    val textPrimary: Int
        get() = if (isNightMode) Color.parseColor("#F8FAFC") else Color.parseColor("#0F172A")

    val textSecondary: Int
        get() = if (isNightMode) Color.parseColor("#CBD5E1") else Color.parseColor("#1E293B")

    val accentBlue: Int
        get() = if (isNightMode) Color.parseColor("#38BDF8") else Color.parseColor("#0284C7")

    val cardGlassBg: Int
        get() = if (isNightMode) Color.parseColor("#CC0F172A") else Color.parseColor("#CCFFFFFF")

    val cardBorder: Int
        get() = if (isNightMode) Color.parseColor("#6638BDF8") else Color.parseColor("#FFFFFFFF")

    val textShadowColor: Int
        get() = if (isNightMode) Color.parseColor("#CC000000") else Color.parseColor("#CCFFFFFF")

    private val wikiBase = "https://" + "upload.wikimedia.org" + "/wikipedia/commons/thumb/"

    // Tapety dopasowane do pogody i pory dnia (zmiana co 30 min)
    private val snowDayWallpapers = listOf(
        wikiBase + "6/62/Morskie_Oko%2C_Tatry.jpg/1280px-Morskie_Oko%2C_Tatry.jpg",
        wikiBase + "e/e7/Everest_North_Face_toward_Base_Camp_Tibet_Luca_Galuzzi_2006.jpg/1280px-Everest_North_Face_toward_Base_Camp_Tibet_Luca_Galuzzi_2006.jpg"
    )

    private val snowNightWallpapers = listOf(
        wikiBase + "a/aa/Polarlicht_2.jpg/1280px-Polarlicht_2.jpg",
        wikiBase + "d/d3/Aurora_borealis_above_Abisko_2012.jpg/1280px-Aurora_borealis_above_Abisko_2012.jpg"
    )

    private val rainDayWallpapers = listOf(
        wikiBase + "3/36/Hopetoun_falls.jpg/1280px-Hopetoun_falls.jpg",
        wikiBase + "4/42/Shaqi_jrvej.jpg/1280px-Shaqi_jrvej.jpg"
    )

    private val rainNightWallpapers = listOf(
        wikiBase + "c/c5/Night_rain_in_Tokyo.jpg/1280px-Night_rain_in_Tokyo.jpg",
        wikiBase + "7/7a/Lightning_over_Oradea_Romania_2.jpg/1280px-Lightning_over_Oradea_Romania_2.jpg"
    )

    private val clearDayWallpapers = listOf(
        wikiBase + "c/c8/Altja_j%C3%B5gi_Lahemaal.jpg/1280px-Altja_j%C3%B5gi_Lahemaal.jpg",
        wikiBase + "a/a9/Hiking_to_the_Ice_Lakes._San_Juan_National_Forest%2C_Colorado.jpg/1280px-Hiking_to_the_Ice_Lakes._San_Juan_National_Forest%2C_Colorado.jpg"
    )

    private val clearNightWallpapers = listOf(
        wikiBase + "6/60/Milky_Way_Night_Sky_Black_Rock_Desert_Nevada.jpg/1280px-Milky_Way_Night_Sky_Black_Rock_Desert_Nevada.jpg",
        wikiBase + "f/f3/Starry_night_over_Mount_Rainier.jpg/1280px-Starry_night_over_Mount_Rainier.jpg"
    )

    fun getMatchingWallpaperUrl(): String {
        val list = when (currentCondition) {
            "SNOW" -> if (isNightMode) snowNightWallpapers else snowDayWallpapers
            "RAIN" -> if (isNightMode) rainNightWallpapers else rainDayWallpapers
            else -> if (isNightMode) clearNightWallpapers else clearDayWallpapers
        }
        return list.random()
    }
}
