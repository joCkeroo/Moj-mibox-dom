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
import android.widget.*
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.*
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private lateinit var outerFrame: FrameLayout
    private lateinit var verticalScroll: ScrollView
    private lateinit var wallpaperImage: ImageView
    private lateinit var clockText: TextView
    private lateinit var dateText: TextView
    private lateinit var camCard: LinearLayout
    private lateinit var camTitle: TextView
    private lateinit var fullScreenBtn: TextView
    private lateinit var switchCamBtn: TextView
    private lateinit var videoContainer: FrameLayout
    private lateinit var camVideoView: VideoView
    private lateinit var newsBoxView: LinearLayout
    private lateinit var triviaBoxView: LinearLayout
    private lateinit var changeBgBtn: TextView
    private lateinit var pickAppsBtn: TextView
    private lateinit var settingsBtn: TextView
    private lateinit var weatherModule: WeatherModule
    private lateinit var newsModule: NewsModule
    private lateinit var triviaModule: TriviaModule
    private lateinit var appsModule: AppsModule
    private var currentCamIdx = 0
    private var isFullScreen = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        weatherModule = WeatherModule(this, scope) {
            applyGlobalTheme()
            scope.launch(Dispatchers.IO) { fetchAndSetWallpaper() }
        }
        newsModule = NewsModule(this, scope)
        triviaModule = TriviaModule(this, scope)
        appsModule = AppsModule(this)
        setContentView(buildUI())
        setupBackHandler()
        applyGlobalTheme()
        startClock()
        startWallpaperLoop()
        playCurrentCamera()
    }

    override fun onResume() {
        super.onResume()
        if (::camVideoView.isInitialized && !camVideoView.isPlaying) playCurrentCamera()
    }

    private fun setupBackHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (isFullScreen) toggleFullScreen(false)
            }
        })
    }

    private fun toggleFullScreen(enable: Boolean) {
        isFullScreen = enable
        if (enable) {
            camCard.removeView(videoContainer)
            verticalScroll.visibility = View.GONE
            videoContainer.layoutParams = FrameLayout.LayoutParams(-1, -1)
            outerFrame.addView(videoContainer)
            camVideoView.requestFocus()
        } else {
            outerFrame.removeView(videoContainer)
            videoContainer.layoutParams = LinearLayout.LayoutParams(-1, 290).apply { topMargin = 12 }
            camCard.addView(videoContainer, 1)
            verticalScroll.visibility = View.VISIBLE
            fullScreenBtn.requestFocus()
        }
    }

    private fun buildUI(): View {
        outerFrame = FrameLayout(this)
        wallpaperImage = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            layoutParams = FrameLayout.LayoutParams(-1, -1)
        }
        outerFrame.addView(wallpaperImage)

        verticalScroll = ScrollView(this).apply {
            layoutParams = FrameLayout.LayoutParams(-1, -1)
            isVerticalScrollBarEnabled = false
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            clipChildren = false
            clipToPadding = false
            setPadding(48, 28, 48, 48)
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            clipChildren = false
            clipToPadding = false
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 20 }
        }
        clockText = TextView(this).apply { textSize = 36f; typeface = Typeface.DEFAULT_BOLD }
        dateText = TextView(this).apply { textSize = 18f; setPadding(24, 0, 0, 0) }
        val spacer = View(this).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) }

        changeBgBtn = createBtn("🖼️ Zmień tło") {
            scope.launch(Dispatchers.IO) { fetchAndSetWallpaper() }
        }.apply {
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { marginEnd = 14 }
        }
        pickAppsBtn = createBtn("📱 Wybierz aplikacje") { appsModule.showAppPickerDialog() }.apply {
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { marginEnd = 14 }
        }
        settingsBtn = createBtn("⚙️ Ustawienia TV") { startActivity(Intent(Settings.ACTION_SETTINGS)) }.apply {
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { marginEnd = 6 }
        }

        topBar.addView(clockText); topBar.addView(dateText); topBar.addView(spacer)
        topBar.addView(changeBgBtn); topBar.addView(pickAppsBtn); topBar.addView(settingsBtn)
        root.addView(topBar)
        val middleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            clipChildren = false
            clipToPadding = false
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 24 }
        }
        camCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            clipChildren = false
            clipToPadding = false
            setPadding(24, 18, 24, 18)
            layoutParams = LinearLayout.LayoutParams(0, -2, 0.54f).apply { marginEnd = 24 }
        }

        val camHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            clipChildren = false
            clipToPadding = false
        }
        camTitle = TextView(this).apply {
            text = AppConfig.liveCameras[0].first
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = 8 }
        }
        fullScreenBtn = createBtn("⛶ Pełny ekran") { toggleFullScreen(true) }.apply {
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { marginEnd = 10 }
        }
        switchCamBtn = createBtn("Zmień ↻") {
            currentCamIdx = (currentCamIdx + 1) % AppConfig.liveCameras.size
            playCurrentCamera()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { marginEnd = 8 }
        }
        camHeader.addView(camTitle); camHeader.addView(fullScreenBtn); camHeader.addView(switchCamBtn)

        videoContainer = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, 290).apply { topMargin = 12 }
            setBackgroundColor(Color.BLACK)
        }
        camVideoView = object : VideoView(this) {
            override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                setMeasuredDimension(getDefaultSize(0, widthMeasureSpec), getDefaultSize(0, heightMeasureSpec))
            }
        }.apply {
            layoutParams = FrameLayout.LayoutParams(-1, -1)
            setOnPreparedListener { mp -> mp.setVolume(0f, 0f); mp.isLooping = true; start() }
            setOnErrorListener { _, _, _ -> scope.launch { delay(5000); playCurrentCamera() }; true }
        }
        videoContainer.addView(camVideoView)

        newsBoxView = newsModule.createView().apply {
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 12 }
        }

        camCard.addView(camHeader)
        camCard.addView(videoContainer)
        camCard.addView(newsBoxView)

        val rightColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            clipChildren = false
            clipToPadding = false
            layoutParams = LinearLayout.LayoutParams(0, -2, 0.46f)
        }
        triviaBoxView = triviaModule.createView().apply {
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 12 }
        }
        rightColumn.addView(weatherModule.createView())
        rightColumn.addView(triviaBoxView)

        middleRow.addView(camCard)
        middleRow.addView(rightColumn)
        root.addView(middleRow)
        root.addView(appsModule.getView())

        verticalScroll.addView(root)
        outerFrame.addView(verticalScroll)
        return outerFrame
    }

    private fun playCurrentCamera() {
        try {
            val (title, streamUrl) = AppConfig.liveCameras[currentCamIdx]
            camTitle.text = title
            camVideoView.stopPlayback()
            val refererHost = "www.webcamera" + ".pl"
            val headers = mapOf(
                "Referer" to "https://$refererHost/",
                "User-Agent" to "Mozilla/5.0 (Linux; Android 12; MiBox) AppleWebKit/537.36"
            )
            camVideoView.setVideoURI(Uri.parse(streamUrl), headers)
            camVideoView.requestFocus()
        } catch (_: Exception) { }
    }

    private fun applyGlobalTheme() {
        outerFrame.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            if (AppConfig.isNightMode) intArrayOf(Color.parseColor("#020617"), Color.parseColor("#0F172A"))
            else intArrayOf(Color.parseColor("#CBE4FA"), Color.parseColor("#E2EFF9"))
        )
        clockText.setTextColor(AppConfig.textPrimary); clockText.setShadowLayer(5f, 0f, 0f, AppConfig.textShadowColor)
        dateText.setTextColor(AppConfig.textSecondary); dateText.setShadowLayer(5f, 0f, 0f, AppConfig.textShadowColor)
        camCard.background = GradientDrawable().apply { setColor(AppConfig.cardGlassBg); cornerRadius = 24f; setStroke(2, AppConfig.cardBorder) }
        camTitle.setTextColor(AppConfig.textPrimary); camTitle.setShadowLayer(4f, 0f, 0f, AppConfig.textShadowColor)
        styleBtn(fullScreenBtn, fullScreenBtn.hasFocus())
        styleBtn(switchCamBtn, switchCamBtn.hasFocus())
        styleBtn(changeBgBtn, changeBgBtn.hasFocus())
        styleBtn(pickAppsBtn, pickAppsBtn.hasFocus())
        styleBtn(settingsBtn, settingsBtn.hasFocus())
        newsModule.applyThemeColors()
        triviaModule.applyThemeColors()
        appsModule.refreshGrid()
    }

    private fun createBtn(label: String, onClick: () -> Unit) = TextView(this).apply {
        text = label; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setPadding(18, 9, 18, 9)
        isFocusable = true; isClickable = true; styleBtn(this, false)
        setOnFocusChangeListener { _, f -> styleBtn(this, f); scaleX = if (f) 1.05f else 1f; scaleY = if (f) 1.05f else 1f }
        setOnClickListener { onClick() }
    }

    private fun styleBtn(btn: TextView, f: Boolean) {
        btn.background = GradientDrawable().apply {
            setColor(if (f) AppConfig.accentBlue else AppConfig.cardGlassBg); cornerRadius = 16f
            setStroke(if (f) 3 else 2, if (f) Color.WHITE else AppConfig.cardBorder)
        }
        btn.setTextColor(if (f) Color.WHITE else AppConfig.textPrimary)
        btn.setShadowLayer(if (f) 0f else 4f, 0f, 0f, if (f) Color.TRANSPARENT else AppConfig.textShadowColor)
    }

    private fun startClock() = scope.launch {
        val tf = SimpleDateFormat("HH:mm", Locale("pl", "PL"))
        val df = SimpleDateFormat("EEEE, d MMM", Locale("pl", "PL"))
        while (isActive) {
            val now = Date(); clockText.text = tf.format(now)
            dateText.text = df.format(now).replaceFirstChar { it.uppercase() }; delay(15_000)
        }
    }

    private fun startWallpaperLoop() = scope.launch(Dispatchers.IO) {
        delay(2000L)
        while (isActive) { fetchAndSetWallpaper(); delay(30 * 60 * 1000L) }
    }

    private suspend fun fetchAndSetWallpaper() {
        try {
            var currentUrl = AppConfig.getMatchingWallpaperUrl()
            var redirects = 0
            while (redirects < 5) {
                val conn = URL(currentUrl).openConnection() as HttpURLConnection
                conn.instanceFollowRedirects = false
                conn.setRequestProperty("User-Agent", "Mozilla/5.0")
                conn.connectTimeout = 10000; conn.readTimeout = 10000
                val code = conn.responseCode
                if (code == 301 || code == 302 || code == 307 || code == 308) {
                    currentUrl = conn.getHeaderField("Location")
                    redirects++
                } else if (code == 200) {
                    val bmp = BitmapFactory.decodeStream(conn.inputStream)
                    if (bmp != null) withContext(Dispatchers.Main) { wallpaperImage.setImageBitmap(bmp) }
                    break
                } else break
            }
        } catch (_: Exception) { }
    }

    override fun onDestroy() { super.onDestroy(); camVideoView.stopPlayback(); scope.cancel() }
}
