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

    private val triviaList = mutableListOf(
        "Zamek Piastów Śląskich w Brzegu nazywany jest „Śląskim Wawelem” i posiada jedną z najcenniejszych renesansowych bram w Europie.",
        "Ośmiornice mają trzy serca, dziewięć mózgów oraz niebieską krew opartą na miedzi zamiast żelaza.",
        "Miód pszczeli nigdy się nie psuje — w egipskich grobowcach znaleziono słoiki miodu sprzed ponad 3000 lat, które wciąż nadawały się do jedzenia.",
        "Dzień na Wenus trwa dłużej niż jej pełny obieg wokół Słońca (rok wenusjański).",
        "Ludzkie oko potrafi rozróżnić około 10 milionów różnych odcieni kolorów.",
        "Wrocławski Rynek jest jednym z największych rynków staromiejskich w Europie, a jego powierzchnia wynosi blisko 3,8 hektara.",
        "Rekiny istniały na Ziemi wcześniej niż drzewa oraz pierścienie Saturna.",
        "Wieża Eiffla latem rośnie nawet o 15 centymetrów na skutek rozszerzalności cieplnej żelaza.",
        "Banany są z botanicznego punktu widzenia jagodami, natomiast truskawki nimi nie są.",
        "Na Jowiszu i Saturnie padają deszcze z diamentów powstające z węgla ściskanego przez potężne burze.",
        "Kot domowy spędza na śnie średnio od 13 do 16 godzin na dobę, czyli około 70% swojego życia.",
        "Najkrótsza wojna w historii (angielsko-zanzibarska w 1896 roku) trwała zaledwie 38 minut."
    )
    private var currentIndex = 0

    fun createView(): LinearLayout {
        triviaList.shuffle()
        boxLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 10, 16, 10)
            isFocusable = true
            isClickable = true
            setOnClickListener { showNextFact() }
        }

        titleText = TextView(context).apply {
            text = "💡 Czy wiesz, że..."
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, 4)
        }

        factText = TextView(context).apply {
            text = triviaList[0]
            textSize = 13f
            maxLines = 3
            setLineSpacing(3f, 1.02f)
        }

        boxLayout.addView(titleText)
        boxLayout.addView(factText)

        applyThemeColors()
        fetchWikiFactOptional()
        startRotationLoop()
        return boxLayout
    }

    private fun showNextFact() {
        currentIndex = (currentIndex + 1) % triviaList.size
        factText.text = triviaList[currentIndex]
    }

    fun applyThemeColors() {
        boxLayout.background = GradientDrawable().apply {
            setColor(if (AppConfig.isNightMode) Color.parseColor("#4D020617") else Color.parseColor("#66FFFFFF"))
            cornerRadius = 14f
            setStroke(1, AppConfig.cardBorder)
        }
        titleText.setTextColor(AppConfig.accentBlue)
        factText.setTextColor(AppConfig.textPrimary)
        factText.setShadowLayer(3f, 0f, 0f, AppConfig.textShadowColor)
    }

    private fun fetchWikiFactOptional() {
        scope.launch(Dispatchers.IO) {
            try {
                val host = "pl.wikipedia" + ".org"
                val conn = URL("https://$host/api/rest_v1/page/random/summary").openConnection() as HttpURLConnection
                conn.setRequestProperty("User-Agent", "MiBoxDashboard/1.0 (AndroidTV)")
                conn.connectTimeout = 6000
                conn.readTimeout = 6000
                if (conn.responseCode == 200) {
                    val json = JSONObject(conn.inputStream.bufferedReader().readText())
                    val extract = json.optString("extract", "").trim()
                    if (extract.length in 50..180) {
                        triviaList.add(0, extract)
                        withContext(Dispatchers.Main) {
                            currentIndex = 0
                            factText.text = triviaList[0]
                        }
                    }
                }
            } catch (_: Exception) { }
        }
    }

    private fun startRotationLoop() {
        scope.launch {
            while (isActive) {
                delay(20_000L) // zmiana ciekawostki co 20 sekund
                showNextFact()
            }
        }
    }
}
