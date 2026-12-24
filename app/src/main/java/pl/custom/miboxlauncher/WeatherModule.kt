package pl.custom.miboxlauncher

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import kotlinx.coroutines.*
import org.json.JSONObject
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*

class WeatherModule(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onThemeOrWeatherChanged: () -> Unit
) {

    private lateinit var cardLayout: LinearLayout
    private lateinit var cityTitle: TextView
    private lateinit var refreshBtn: TextView
    private lateinit var weatherCurrent: TextView
    private lateinit var weatherDetails: TextView
    private lateinit var hourlyRow: LinearLayout
    private lateinit var weatherForecast: TextView

    fun createView(): LinearLayout {
        cardLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            clipChildren = false
            clipToPadding = false
            setPadding(24, 18, 24, 18)
        }

        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            clipChildren = false
            clipToPadding = false
        }

        cityTitle = createText(18f, AppConfig.accentBlue, bold = true).apply {
            text = "🌤️ Pogoda: ${AppConfig.CITY_NAME}"
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = 8 }
        }

        refreshBtn = TextView(context).apply {
            text = "Odśwież ↻"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(16, 8, 16, 8)
            isFocusable = true
            isClickable = true
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { marginEnd = 6 }
            setOnFocusChangeListener { _, f ->
                styleRefreshBtn(f)
                scaleX = if (f) 1.05f else 1f
                scaleY = if (f) 1.05f else 1f
            }
            setOnClickListener {
                weatherCurrent.text = "Odświeżanie..."
                scope.launch(Dispatchers.IO) { fetchWeatherOnce() }
            }
        }

        headerRow.addView(cityTitle)
        headerRow.addView(refreshBtn)

        weatherCurrent = createText(24f, AppConfig.textPrimary, bold = true).apply {
            text = "Pobieranie danych..."
            setPadding(0, 6, 0, 4)
        }
        weatherDetails = createText(13f, AppConfig.textSecondary).apply {
            text = "Ciśnienie: -- hPa • Wilgotność: --%\nWschód: --:-- • Zachód: --:--"
            setLineSpacing(4f, 1.0f)
            setPadding(0, 0, 0, 8)
        }

        hourlyRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = 6
                bottomMargin = 6
            }
        }

        weatherForecast = createText(15f, AppConfig.textPrimary).apply {
            text = "Ładowanie prognozy 3-dniowej..."
            setLineSpacing(8f, 1.08f)
            setPadding(0, 6, 0, 2)
        }

        cardLayout.addView(headerRow)
        cardLayout.addView(weatherCurrent)
        cardLayout.addView(weatherDetails)
        cardLayout.addView(createDivider())
        cardLayout.addView(hourlyRow)
        cardLayout.addView(createDivider())
        cardLayout.addView(weatherForecast)

        applyThemeColors()
        startUpdating()
        return cardLayout
    }
    private fun styleRefreshBtn(hasFocus: Boolean) {
        refreshBtn.background = GradientDrawable().apply {
            setColor(if (hasFocus) AppConfig.accentBlue else AppConfig.cardGlassBg)
            cornerRadius = 14f
            setStroke(if (hasFocus) 3 else 2, if (hasFocus) Color.WHITE else AppConfig.cardBorder)
        }
        refreshBtn.setTextColor(if (hasFocus) Color.WHITE else AppConfig.textPrimary)
        refreshBtn.setShadowLayer(if (hasFocus) 0f else 4f, 0f, 0f, if (hasFocus) Color.TRANSPARENT else AppConfig.textShadowColor)
    }

    fun applyThemeColors() {
        cardLayout.background = GradientDrawable().apply {
            setColor(AppConfig.cardGlassBg)
            cornerRadius = 24f
            setStroke(2, AppConfig.cardBorder)
        }
        cityTitle.setTextColor(AppConfig.accentBlue)
        styleRefreshBtn(refreshBtn.hasFocus())
        weatherCurrent.setTextColor(AppConfig.textPrimary)
        weatherDetails.setTextColor(AppConfig.textSecondary)
        weatherForecast.setTextColor(AppConfig.textPrimary)
    }

    private fun startUpdating() {
        scope.launch(Dispatchers.IO) {
            while (isActive) {
                fetchWeatherOnce()
                delay(30 * 60 * 1000L)
            }
        }
    }

    private suspend fun fetchWeatherOnce() {
        try {
            val host = "api.open-meteo" + ".com"
            val apiUrl = "https://$host/v1/forecast?latitude=${AppConfig.LAT}&longitude=${AppConfig.LON}" +
                    "&current=temperature_2m,apparent_temperature,relative_humidity_2m,surface_pressure,wind_speed_10m,weather_code,is_day" +
                    "&hourly=temperature_2m,weather_code" +
                    "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset" +
                    "&timezone=Europe%2FWarsaw&forecast_days=3"
            val json = JSONObject(URL(apiUrl).readText())

            val current = json.getJSONObject("current")
            val temp = current.getDouble("temperature_2m").toInt()
            val apparent = current.getDouble("apparent_temperature").toInt()
            val humidity = current.getInt("relative_humidity_2m")
            val pressure = current.getDouble("surface_pressure").toInt()
            val wind = current.getDouble("wind_speed_10m").toInt()
            val currentCode = current.getInt("weather_code")
            val isDay = current.optInt("is_day", 1) == 1

            val newNightMode = !isDay
            val newCondition = when (currentCode) {
                71, 73, 75, 77, 85, 86 -> "SNOW"
                51, 53, 55, 61, 63, 65, 80, 81, 82, 95, 96, 99 -> "RAIN"
                else -> "CLEAR"
            }
            val stateChanged = (AppConfig.isNightMode != newNightMode) || (AppConfig.currentCondition != newCondition)
            AppConfig.isNightMode = newNightMode
            AppConfig.currentCondition = newCondition

            val hourly = json.getJSONObject("hourly")
            val hTimes = hourly.getJSONArray("time")
            val hTemps = hourly.getJSONArray("temperature_2m")
            val hCodes = hourly.getJSONArray("weather_code")

            val nowIsoHour = SimpleDateFormat("yyyy-MM-dd'T'HH", Locale.US).format(Date())
            var startIndex = 0
            for (idx in 0 until hTimes.length()) {
                if (hTimes.getString(idx).startsWith(nowIsoHour)) {
                    startIndex = idx + 1
                    break
                }
            }

            val hourlyItems = mutableListOf<Triple<String, String, String>>()
            for (step in 0..3) {
                val targetIdx = startIndex + (step * 3)
                if (targetIdx < hTimes.length()) {
                    val hourLabel = hTimes.getString(targetIdx).substringAfter("T")
                    val icon = mapIconOnly(hCodes.getInt(targetIdx))
                    val t = "${hTemps.getDouble(targetIdx).toInt()}°"
                    hourlyItems.add(Triple(hourLabel, icon, t))
                }
            }

            val daily = json.getJSONObject("daily")
            val maxTemps = daily.getJSONArray("temperature_2m_max")
            val minTemps = daily.getJSONArray("temperature_2m_min")
            val precipProb = daily.getJSONArray("precipitation_probability_max")
            val codes = daily.getJSONArray("weather_code")
            val sunrise = daily.getJSONArray("sunrise").getString(0).substringAfter("T")
            val sunset = daily.getJSONArray("sunset").getString(0).substringAfter("T")

            val dayLabels = listOf("Dziś", "Jutro", "Pojutrze")
            val forecastLines = StringBuilder()
            for (i in 0..2) {
                val icon = mapEmojiLabel(codes.getInt(i))
                val maxT = maxTemps.getDouble(i).toInt()
                val minT = minTemps.getDouble(i).toInt()
                val rain = precipProb.getInt(i)
                forecastLines.append("${dayLabels[i]}:  $icon  $maxT° / $minT°  • 💧$rain%\n")
            }

            withContext(Dispatchers.Main) {
                applyThemeColors()
                weatherCurrent.text = "$temp°C  (odcz. $apparent°C)  •  💨 $wind km/h"
                weatherDetails.text = "Ciśnienie: $pressure hPa  •  Wilgotność: $humidity%\nWschód: $sunrise  •  Zachód: $sunset"
                weatherForecast.text = forecastLines.toString().trim()

                hourlyRow.removeAllViews()
                hourlyItems.forEach { (hour, icon, t) ->
                    val col = LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    }
                    col.addView(createText(13f, AppConfig.textSecondary).apply {
                        text = hour
                        gravity = Gravity.CENTER
                    })
                    col.addView(TextView(context).apply {
                        text = icon
                        textSize = 20f
                        gravity = Gravity.CENTER
                        setPadding(0, 2, 0, 2)
                    })
                    col.addView(createText(15f, AppConfig.textPrimary, bold = true).apply {
                        text = t
                        gravity = Gravity.CENTER
                    })
                    hourlyRow.addView(col)
                }
                if (stateChanged) onThemeOrWeatherChanged()
            }
        } catch (_: Exception) {
            withContext(Dispatchers.Main) {
                weatherCurrent.text = "Błąd połączenia z pogodą"
            }
        }
    }

    private fun createText(sizeSp: Float, color: Int, bold: Boolean = false) = TextView(context).apply {
        textSize = sizeSp
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
        setShadowLayer(4f, 0f, 0f, AppConfig.textShadowColor)
    }

    private fun createDivider() = View(context).apply {
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 2).apply {
            topMargin = 4
            bottomMargin = 4
        }
        setBackgroundColor(Color.parseColor("#6694A3B8"))
    }

    private fun mapIconOnly(code: Int) = when (code) {
        0 -> "☀️"; 1, 2 -> "🌤️"; 3 -> "☁️"; 45, 48 -> "🌫️"
        51, 53, 55, 61, 63, 65, 80, 81, 82 -> "🌧️"
        71, 73, 75, 77, 85, 86 -> "❄️"; 95, 96, 99 -> "⛈️"; else -> "🌤️"
    }

    private fun mapEmojiLabel(code: Int) = when (code) {
        0 -> "☀️ Słonecznie"; 1, 2 -> "🌤️ Pogodnie"; 3 -> "☁️ Pochmurno"; 45, 48 -> "🌫️ Mgła"
        51, 53, 55, 61, 63, 65, 80, 81, 82 -> "🌧️ Deszcz"
        71, 73, 75, 77, 85, 86 -> "❄️ Śnieg"; 95, 96, 99 -> "⛈️ Burza"; else -> "🌤️ Zmiennie"
    }
}
