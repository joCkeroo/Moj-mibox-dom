package pl.custom.miboxlauncher

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.LinearLayout
import android.widget.TextView
import kotlinx.coroutines.*
import java.net.HttpURLConnection
import java.net.URL

class NewsModule(private val context: Context, private val scope: CoroutineScope) {

    private lateinit var boxLayout: LinearLayout
    private val lineViews = mutableListOf<TextView>()
    private var headlines: List<String> = listOf(
        "Ładowanie nagłówków z Brzeg24.pl...",
        "Pobieranie lokalnych informacji...",
        "Aktualizowanie wiadomości z Brzegu..."
    )
    private var offsetIndex = 0

    fun createView(): LinearLayout {
        boxLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 10, 16, 10)
            isFocusable = true
            isClickable = true
            setOnClickListener { rotateNext() }
        }

        lineViews.clear()
        for (i in 0..2) {
            val tv = TextView(context).apply {
                text = "• ${headlines[i]}"
                textSize = 13.5f
                typeface = Typeface.DEFAULT_BOLD
                maxLines = 1
                setPadding(0, 4, 0, 4)
            }
            lineViews.add(tv)
            boxLayout.addView(tv)
        }

        applyThemeColors()
        startNewsFetcher()
        startRotationLoop()
        return boxLayout
    }

    private fun rotateNext() {
        if (headlines.size > 3) {
            offsetIndex = (offsetIndex + 3) % headlines.size
            updateLines()
        }
    }

    private fun updateLines() {
        for (i in 0..2) {
            val item = headlines[(offsetIndex + i) % headlines.size]
            lineViews[i].text = "• $item"
        }
    }

    fun applyThemeColors() {
        boxLayout.background = GradientDrawable().apply {
            setColor(if (AppConfig.isNightMode) Color.parseColor("#4D020617") else Color.parseColor("#66FFFFFF"))
            cornerRadius = 14f
            setStroke(1, AppConfig.cardBorder)
        }
        lineViews.forEach {
            it.setTextColor(AppConfig.textPrimary)
            it.setShadowLayer(3f, 0f, 0f, AppConfig.textShadowColor)
        }
    }

    private fun startNewsFetcher() {
        scope.launch(Dispatchers.IO) {
            while (isActive) {
                try {
                    val host = "brzeg24" + ".pl"
                    val conn = URL("https://$host/").openConnection() as HttpURLConnection
                    conn.setRequestProperty("User-Agent", "Mozilla/5.0")
                    conn.connectTimeout = 8000
                    conn.readTimeout = 8000
                    val html = conn.inputStream.bufferedReader(Charsets.UTF_8).readText()

                    val regex = Regex("""<a[^>]+href="(?:https?://(?:www\.)?brzeg24\.pl)?/pl/[^"]+"[^>]*>([^<]{22,120})</a>""")
                    val extracted = regex.findAll(html)
                        .map {
                            it.groupValues[1]
                                .replace(Regex("\\s+"), " ")
                                .replace("&quot;", "\"")
                                .replace("&amp;", "&")
                                .replace("&#039;", "'")
                                .trim()
                        }
                        .filter {
                            !it.contains("Polityka") &&
                            !it.contains("Regulamin") &&
                            !it.contains("Zaloguj") &&
                            !it.contains("Zarejestruj") &&
                            !it.contains("Wesołych Świąt")
                        }
                        .distinct()
                        .take(12)
                        .toList()

                    if (extracted.size >= 3) {
                        headlines = extracted
                        offsetIndex = 0
                        withContext(Dispatchers.Main) { updateLines() }
                    }
                } catch (_: Exception) { }
                delay(20 * 60 * 1000L)
            }
        }
    }

    private fun startRotationLoop() {
        scope.launch {
            while (isActive) {
                delay(10000L) // co 5 sekund zmienia zestaw 3 nagłówków na kolejne
                rotateNext()
            }
        }
    }
}
