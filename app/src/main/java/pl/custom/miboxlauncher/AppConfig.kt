package pl.custom.miboxlauncher

import android.graphics.Color
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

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
    private val cachedWikiUrls = mutableListOf<String>()
    private var lastUrl: String = ""

    val textPrimary: Int get() = if (isNightMode) Color.parseColor("#F8FAFC") else Color.parseColor("#0F172A")
    val textSecondary: Int get() = if (isNightMode) Color.parseColor("#CBD5E1") else Color.parseColor("#1E293B")
    val accentBlue: Int get() = if (isNightMode) Color.parseColor("#38BDF8") else Color.parseColor("#0284C7")
    val cardGlassBg: Int get() = if (isNightMode) Color.parseColor("#CC0F172A") else Color.parseColor("#CCFFFFFF")
    val cardBorder: Int get() = if (isNightMode) Color.parseColor("#6638BDF8") else Color.parseColor("#FFFFFFFF")
    val textShadowColor: Int get() = if (isNightMode) Color.parseColor("#CC000000") else Color.parseColor("#CCFFFFFF")

    // Pobiera losowy krajobraz z ogromnej bazy "Featured pictures of landscapes" na Wikimedia Commons
    fun getMatchingWallpaperUrl(): String {
        try {
            if (cachedWikiUrls.isEmpty()) {
                val host = "commons.wikimedia" + ".org"
                val api = "https://$host/w/api.php?action=query&generator=categorymembers" +
                        "&gcmtitle=Category:Featured_pictures_of_landscapes&gcmtype=file&gcmlimit=100" +
                        "&prop=imageinfo&iiprop=url&iiurlwidth=1280&format=json"
                val conn = URL(api).openConnection() as HttpURLConnection
                conn.setRequestProperty("User-Agent", "MiBoxDashboard/1.0 (AndroidTV; contact@mibox.local)")
                conn.connectTimeout = 8000
                conn.readTimeout = 8000
                if (conn.responseCode == 200) {
                    val json = JSONObject(conn.inputStream.bufferedReader().readText())
                    val pages = json.optJSONObject("query")?.optJSONObject("pages")
                    if (pages != null) {
                        val keys = pages.keys()
                        while (keys.hasNext()) {
                            val page = pages.getJSONObject(keys.next())
                            val infoArr = page.optJSONArray("imageinfo")
                            if (infoArr != null && infoArr.length() > 0) {
                                val thumbUrl = infoArr.getJSONObject(0).optString("thumburl", "")
                                if (thumbUrl.endsWith(".jpg", ignoreCase = true) || thumbUrl.endsWith(".jpeg", ignoreCase = true)) {
                                    cachedWikiUrls.add(thumbUrl)
                                }
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) { }

        if (cachedWikiUrls.isNotEmpty()) {
            val candidates = cachedWikiUrls.filter { it != lastUrl }
            val chosen = (candidates.ifEmpty { cachedWikiUrls }).random()
            lastUrl = chosen
            return chosen
        }

        // Zapasowa pula z Picsum (gdyby API Wikimedia chwilowo nie odpowiadało)
        val p = "https://" + "picsum.photos" + "/id/"
        val fallbackList = listOf(
            p+"1036/1280/720.jpg", p+"1018/1280/720.jpg", p+"1015/1280/720.jpg",
            p+"1043/1280/720.jpg", p+"1011/1280/720.jpg", p+"10/1280/720.jpg",
            p+"11/1280/720.jpg", p+"28/1280/720.jpg", p+"1042/1280/720.jpg", p+"120/1280/720.jpg"
        )
        return fallbackList.random()
    }
}
