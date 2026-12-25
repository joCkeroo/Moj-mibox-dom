package pl.custom.miboxlauncher

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.LinearLayout
import android.widget.TextView
import kotlinx.coroutines.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class TriviaModule(private val context: Context, private val scope: CoroutineScope) {

    private lateinit var boxLayout: LinearLayout
    private lateinit var titleText: TextView
    private lateinit var factText: TextView

    private val seenFacts = mutableSetOf<String>()
    private val queue = ArrayDeque<String>()

    // Wyłącznie awaryjne wpisy na wypadek braku internetu
    private val offlineFallback = listOf(
        "Zamek Piastów Śląskich w Brzegu nazywany jest „Śląskim Wawelem” i posiada jedną z najcenniejszych renesansowych bram w Europie Środkowej.",
        "Wrocławski Rynek ma powierzchnię blisko 3,8 hektara i należy do największych dawnych placów targowych w Europie.",
        "Naturalny miód pszczeli nigdy się nie psuje – w egipskich grobowcach znaleziono słoiki miodu sprzed ponad 3000 lat, które wciąż nadawały się do jedzenia.",
        "Słońce stanowi aż 99,86 procent całkowitej masy całego Układu Słonecznego.",
        "Światło ze Słońca potrzebuje około 8 minut i 20 sekund, aby dotrzeć do Ziemi."
    )
    private var offlineIdx = 0

    fun createView(): LinearLayout {
        boxLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 14, 24, 14)
            isFocusable = true
            isClickable = true
            setOnClickListener {
                scope.launch { showNextFact() }
            }
        }

        titleText = TextView(context).apply {
            text = "💡 Czy wiesz, że... (Wikipedia)"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, 4)
        }

        factText = TextView(context).apply {
            text = "Pobieranie ciekawego faktu z Wikipedii..."
            textSize = 14.5f
            maxLines = 3
            setLineSpacing(4f, 1.05f)
        }

        boxLayout.addView(titleText)
        boxLayout.addView(factText)

        applyThemeColors()
        startContinuousFetcher()
        startRotationLoop()
        return boxLayout
    }

    fun applyThemeColors() {
        boxLayout.background = GradientDrawable().apply {
            setColor(AppConfig.cardGlassBg)
            cornerRadius = 20f
            setStroke(2, AppConfig.cardBorder)
        }
        titleText.setTextColor(AppConfig.accentBlue)
        factText.setTextColor(AppConfig.textPrimary)
        factText.setShadowLayer(4f, 0f, 0f, AppConfig.textShadowColor)
    }

    private suspend fun showNextFact() {
        val next = withContext(Dispatchers.IO) {
            if (queue.isEmpty()) fetchBatchFromWikipedia()
            synchronized(queue) {
                if (queue.isNotEmpty()) queue.removeFirst() else null
            }
        }
        if (next != null) {
            factText.text = next
        } else {
            factText.text = offlineFallback[offlineIdx % offlineFallback.size]
            offlineIdx++
        }
    }

    private fun startContinuousFetcher() {
        scope.launch(Dispatchers.IO) {
            fetchBatchFromWikipedia()
            val first = synchronized(queue) { if (queue.isNotEmpty()) queue.removeFirst() else null }
            withContext(Dispatchers.Main) {
                factText.text = first ?: offlineFallback[0]
            }
        }
    }

    private fun startRotationLoop() {
        scope.launch {
            while (isActive) {
                delay(25_000L) // co 25 sekund pobiera i wyświetla zupełnie nowy fakt
                showNextFact()
            }
        }
    }

    private fun fetchBatchFromWikipedia() {
        val host = "pl.wikipedia" + ".org"
        // 1. Najpierw próbujemy pobrać oficjalną sekcję "Czy wiesz" z polskiej Wikipedii
        try {
            val didYouKnowUrl = "https://$host/w/api.php?action=parse&page=Szablon:Czy_wiesz&prop=text&format=json"
            val conn = URL(didYouKnowUrl).openConnection() as HttpURLConnection
            conn.setRequestProperty("User-Agent", "MiBoxDashboard/1.0 (AndroidTV; contact@mibox.local)")
            conn.connectTimeout = 7000
            conn.readTimeout = 7000
            if (conn.responseCode == 200) {
                val html = JSONObject(conn.inputStream.bufferedReader().readText())
                    .optJSONObject("parse")?.optJSONObject("text")?.optString("*", "") ?: ""
                val liRegex = Regex("<li>(.*?)</li>", RegexOption.DOT_MATCHES_ALL)
                liRegex.findAll(html).forEach { match ->
                    val clean = match.groupValues[1]
                        .replace(Regex("<[^>]+>"), "")
                        .replace(Regex("\\[.*?\\]"), "")
                        .replace(Regex("\\s+"), " ")
                        .replace("&quot;", "\"")
                        .replace("&amp;", "&")
                        .trim()
                    if (clean.length in 70..300 && !clean.contains("edytuj") && seenFacts.add(clean)) {
                        val formatted = if (clean.startsWith("…") || clean.startsWith("...")) "Czy wiesz, $clean" else clean
                        synchronized(queue) { queue.addLast(formatted) }
                    }
                }
            }
        } catch (_: Exception) { }

        // 2. Dopełniamy kolejkę losowymi, pełnymi artykułami z polskiej Wikipedii (nieskończona pula)
        var attempts = 0
        while (synchronized(queue) { queue.size } < 6 && attempts < 12) {
            attempts++
            try {
                val randomUrl = "https://$host/api/rest_v1/page/random/summary"
                val conn = URL(randomUrl).openConnection() as HttpURLConnection
                conn.setRequestProperty("User-Agent", "MiBoxDashboard/1.0 (AndroidTV; contact@mibox.local)")
                conn.connectTimeout = 6000
                conn.readTimeout = 6000
                if (conn.responseCode == 200) {
                    val json = JSONObject(conn.inputStream.bufferedReader().readText())
                    val raw = json.optString("extract", "").replace(Regex("\\s+"), " ").trim()
                    if (raw.length in 95..300 && raw.endsWith(".") && !raw.contains("ujednoznacznienie") && seenFacts.add(raw)) {
                        synchronized(queue) { queue.addLast(raw) }
                    }
                }
            } catch (_: Exception) { }
        }
    }
}
