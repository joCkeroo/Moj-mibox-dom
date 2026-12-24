package pl.custom.miboxlauncher

import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.*
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private lateinit var outerFrame: FrameLayout
    private lateinit var wallpaperImage: ImageView
    private lateinit var clockText: TextView
    private lateinit var dateText: TextView
    private lateinit var camCard: LinearLayout
    private lateinit var camTitle: TextView
    private lateinit var camVideoView: VideoView
    private lateinit var pickAppsBtn: TextView
    private lateinit var settingsBtn: TextView
    private lateinit var weatherModule: WeatherModule
    private lateinit var appsModule: AppsModule

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        weatherModule = WeatherModule(this, scope) {
            applyGlobalTheme()
            loadNewWallpaperNow()
        }
        appsModule = AppsModule(this)
        setContentView(buildUI())
        applyGlobalTheme()
        startClock()
        startWallpaperLoop()
        startBrzegStream()
    }

    override fun onResume() {
        super.onResume()
        if (::camVideoView.isInitialized && !camVideoView.isPlaying) {
            startBrzegStream()
        }
    }

    private fun buildUI(): View {
        outerFrame = FrameLayout(this)

        wallpaperImage = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        outerFrame.addView(wallpaperImage)

        val verticalScroll = ScrollView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            isVerticalScrollBarEnabled = false
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 28, 48, 48)
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 20 }
        }

        clockText = TextView(this).apply {
            textSize = 36f
            typeface = Typeface.DEFAULT_BOLD
        }
        dateText = TextView(this).apply {
            textSize = 18f
            setPadding(24, 0, 0, 0)
        }
        val spacer = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        }
        pickAppsBtn = createFocusableButton("📱 Wybierz aplikacje") {
            appsModule.showAppPickerDialog()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = 16 }
        }
        settingsBtn = createFocusableButton("⚙️ Ustawienia TV") {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }

        topBar.addView(clockText)
        topBar.addView(dateText)
        topBar.addView(spacer)
        topBar.addView(pickAppsBtn)
        topBar.addView(settingsBtn)
        root.addView(topBar)
        val middleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 24 }
        }

        camCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 18, 24, 18)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.54f).apply {
                marginEnd = 24
            }
        }
        camTitle = TextView(this).apply {
            text = "📷 Brzeg – Rynek (Na żywo)"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
        }

        val videoContainer = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 340).apply {
                topMargin = 12
            }
            setBackgroundColor(Color.BLACK)
        }

        camVideoView = VideoView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.CENTER
            )
            setOnPreparedListener { mp ->
                mp.setVolume(0f, 0f)
                mp.isLooping = true
                start()
            }
            setOnErrorListener { _, _, _ ->
                scope.launch {
                    delay(5000)
                    startBrzegStream()
                }
                true
            }
        }
        videoContainer.addView(camVideoView)
        camCard.addView(camTitle)
        camCard.addView(videoContainer)

        val weatherCard = weatherModule.createView().apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.46f)
        }

        middleRow.addView(camCard)
        middleRow.addView(weatherCard)
        root.addView(middleRow)

        root.addView(appsModule.getView())

        verticalScroll.addView(root)
        outerFrame.addView(verticalScroll)
        return outerFrame
    }

    private fun applyGlobalTheme() {
        outerFrame.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            if (AppConfig.isNightMode)
                intArrayOf(Color.parseColor("#020617"), Color.parseColor("#0F172A"), Color.parseColor("#1E293B"))
            else
                intArrayOf(Color.parseColor("#CBE4FA"), Color.parseColor("#E2EFF9"), Color.parseColor("#B3D4EE"))
        )

        clockText.setTextColor(AppConfig.textPrimary)
        clockText.setShadowLayer(5f, 0f, 0f, AppConfig.textShadowColor)
        dateText.setTextColor(AppConfig.textSecondary)
        dateText.setShadowLayer(5f, 0f, 0f, AppConfig.textShadowColor)

        camCard.background = GradientDrawable().apply {
            setColor(AppConfig.cardGlassBg)
            cornerRadius = 24f
            setStroke(2, AppConfig.cardBorder)
        }
        camTitle.setTextColor(AppConfig.textPrimary)
        camTitle.setShadowLayer(4f, 0f, 0f, AppConfig.textShadowColor)

        styleButton(pickAppsBtn, pickAppsBtn.hasFocus())
        styleButton(settingsBtn, settingsBtn.hasFocus())
        appsModule.refreshGrid()
    }

    private fun createFocusableButton(label: String, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(22, 10, 22, 10)
            isFocusable = true
            isClickable = true
            styleButton(this, false)
            setOnFocusChangeListener { _, hasFocus ->
                styleButton(this, hasFocus)
                scaleX = if (hasFocus) 1.05f else 1.0f
                scaleY = if (hasFocus) 1.05f else 1.0f
            }
            setOnClickListener { onClick() }
        }
    }

    private fun styleButton(btn: TextView, hasFocus: Boolean) {
        val normalBg = GradientDrawable().apply {
            setColor(AppConfig.cardGlassBg)
            cornerRadius = 16f
            setStroke(2, AppConfig.cardBorder)
        }
        val focusedBg = GradientDrawable().apply {
            setColor(AppConfig.accentBlue)
            cornerRadius = 16f
            setStroke(3, Color.WHITE)
        }
        btn.background = if (hasFocus) focusedBg else normalBg
        btn.setTextColor(if (hasFocus) Color.WHITE else AppConfig.textPrimary)
        if (hasFocus) btn.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
        else btn.setShadowLayer(4f, 0f, 0f, AppConfig.textShadowColor)
    }

    private fun startClock() {
        scope.launch {
            val timeFmt = SimpleDateFormat("HH:mm", Locale("pl", "PL"))
            val dateFmt = SimpleDateFormat("EEEE, d MMM", Locale("pl", "PL"))
            while (isActive) {
                val now = Date()
                clockText.text = timeFmt.format(now)
                dateText.text = dateFmt.format(now).replaceFirstChar { it.uppercase() }
                delay(15_000)
            }
        }
    }

    private fun startWallpaperLoop() {
        scope.launch(Dispatchers.IO) {
            while (isActive) {
                fetchAndSetWallpaper()
                delay(30 * 60 * 1000L)
            }
        }
    }

    private fun loadNewWallpaperNow() {
        scope.launch(Dispatchers.IO) {
            fetchAndSetWallpaper()
        }
    }

    private suspend fun fetchAndSetWallpaper() {
        try {
            val targetUrl = AppConfig.getMatchingWallpaperUrl()
            val conn = URL(targetUrl).openConnection() as HttpURLConnection
            conn.setRequestProperty("User-Agent", "MiBoxDashboard/1.0 (Android TV)")
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            val bmp = BitmapFactory.decodeStream(conn.inputStream)
            if (bmp != null) {
                withContext(Dispatchers.Main) {
                    wallpaperImage.setImageBitmap(bmp)
                }
            }
        } catch (_: Exception) { }
    }

    private fun startBrzegStream() {
        try {
            camVideoView.setVideoURI(Uri.parse(AppConfig.brzegStreamUrl))
            camVideoView.requestFocus()
        } catch (_: Exception) { }
    }

    override fun onDestroy() {
        super.onDestroy()
        camVideoView.stopPlayback()
        scope.cancel()
    }
}        val middleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 24 }
        }

        camCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 18, 24, 18)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.54f).apply {
                marginEnd = 24
            }
        }
        camTitle = TextView(this).apply {
            text = "📷 Brzeg – Rynek (Na żywo)"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
        }

        val videoContainer = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 340).apply {
                topMargin = 12
            }
            setBackgroundColor(Color.BLACK)
        }

        camVideoView = VideoView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.CENTER
            )
            setOnPreparedListener { mp ->
                mp.setVolume(0f, 0f)
                mp.isLooping = true
                val videoWidth = mp.videoWidth.toFloat()
                val videoHeight = mp.videoHeight.toFloat()
                val viewWidth = videoContainer.width.toFloat()
                val viewHeight = videoContainer.height.toFloat()
                if (videoWidth > 0 && videoHeight > 0 && viewWidth > 0 && viewHeight > 0) {
                    val scale = (viewWidth / viewHeight) / (videoWidth / videoHeight)
                    if (scale > 1f) {
                        scaleX = scale
                    } else {
                        scaleY = 1f / scale
                    }
                }
                start()
            }
            setOnErrorListener { _, _, _ ->
                scope.launch {
                    delay(5000)
                    startBrzegStream()
                }
                true
            }
        }
        videoContainer.addView(camVideoView)
        camCard.addView(camTitle)
        camCard.addView(videoContainer)

        val weatherCard = weatherModule.createView().apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.46f)
        }

        middleRow.addView(camCard)
        middleRow.addView(weatherCard)
        root.addView(middleRow)

        root.addView(appsModule.getView())

        verticalScroll.addView(root)
        outerFrame.addView(verticalScroll)
        return outerFrame
    }

    private fun applyGlobalTheme() {
        outerFrame.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            if (AppConfig.isNightMode)
                intArrayOf(Color.parseColor("#020617"), Color.parseColor("#0F172A"), Color.parseColor("#1E293B"))
            else
                intArrayOf(Color.parseColor("#CBE4FA"), Color.parseColor("#E2EFF9"), Color.parseColor("#B3D4EE"))
        )

        clockText.setTextColor(AppConfig.textPrimary)
        clockText.setShadowLayer(5f, 0f, 0f, AppConfig.textShadowColor)
        dateText.setTextColor(AppConfig.textSecondary)
        dateText.setShadowLayer(5f, 0f, 0f, AppConfig.textShadowColor)

        camCard.background = GradientDrawable().apply {
            setColor(AppConfig.cardGlassBg)
            cornerRadius = 24f
            setStroke(2, AppConfig.cardBorder)
        }
        camTitle.setTextColor(AppConfig.textPrimary)
        camTitle.setShadowLayer(4f, 0f, 0f, AppConfig.textShadowColor)

        styleButton(pickAppsBtn, pickAppsBtn.hasFocus())
        styleButton(settingsBtn, settingsBtn.hasFocus())
        appsModule.refreshGrid()
    }

    private fun createFocusableButton(label: String, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(22, 10, 22, 10)
            isFocusable = true
            isClickable = true
            styleButton(this, false)
            setOnFocusChangeListener { _, hasFocus ->
                styleButton(this, hasFocus)
                scaleX = if (hasFocus) 1.05f else 1.0f
                scaleY = if (hasFocus) 1.05f else 1.0f
            }
            setOnClickListener { onClick() }
        }
    }

    private fun styleButton(btn: TextView, hasFocus: Boolean) {
        val normalBg = GradientDrawable().apply {
            setColor(AppConfig.cardGlassBg)
            cornerRadius = 16f
            setStroke(2, AppConfig.cardBorder)
        }
        val focusedBg = GradientDrawable().apply {
            setColor(AppConfig.accentBlue)
            cornerRadius = 16f
            setStroke(3, Color.WHITE)
        }
        btn.background = if (hasFocus) focusedBg else normalBg
        btn.setTextColor(if (hasFocus) Color.WHITE else AppConfig.textPrimary)
        if (hasFocus) btn.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
        else btn.setShadowLayer(4f, 0f, 0f, AppConfig.textShadowColor)
    }

    private fun startClock() {
        scope.launch {
            val timeFmt = SimpleDateFormat("HH:mm", Locale("pl", "PL"))
            val dateFmt = SimpleDateFormat("EEEE, d MMM", Locale("pl", "PL"))
            while (isActive) {
                val now = Date()
                clockText.text = timeFmt.format(now)
                dateText.text = dateFmt.format(now).replaceFirstChar { it.uppercase() }
                delay(15_000)
            }
        }
    }

    private fun startWallpaperLoop() {
        scope.launch(Dispatchers.IO) {
            delay(2500L)
            while (isActive) {
                fetchAndSetWallpaper()
                delay(30 * 60 * 1000L)
            }
        }
    }

    private fun loadNewWallpaperNow() {
        scope.launch(Dispatchers.IO) {
            fetchAndSetWallpaper()
        }
    }

    private suspend fun fetchAndSetWallpaper() {
        try {
            val targetUrl = AppConfig.getMatchingWallpaperUrl()
            val conn = URL(targetUrl).openConnection() as HttpURLConnection
            conn.instanceFollowRedirects = true
            conn.setRequestProperty(
                "User-Agent",
                "MiBoxHomeDashboard/1.0 (AndroidTV; contact@mibox.local)"
            )
            conn.connectTimeout = 10000
            conn.readTimeout = 10000
            if (conn.responseCode == 200) {
                val bmp = BitmapFactory.decodeStream(conn.inputStream)
                if (bmp != null) {
                    withContext(Dispatchers.Main) {
                        wallpaperImage.setImageBitmap(bmp)
                    }
                }
            }
        } catch (_: Exception) { }
    }

    private fun startBrzegStream() {
        try {
            camVideoView.setVideoURI(Uri.parse(AppConfig.brzegStreamUrl))
            camVideoView.requestFocus()
        } catch (_: Exception) { }
    }

    override fun onDestroy() {
        super.onDestroy()
        camVideoView.stopPlayback()
        scope.cancel()
    }
}

