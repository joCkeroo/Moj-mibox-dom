package pl.custom.miboxlauncher

import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.service.dreams.DreamService
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.VideoView
import kotlinx.coroutines.*
import java.text.SimpleDateFormat
import java.util.*

class WroclawDreamService : DreamService() {

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private lateinit var videoView: VideoView
    private lateinit var clockOverlay: TextView

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false // dowolny przycisk pilota wyłącza wygaszacz
        isFullscreen = true

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
        }

        videoView = object : VideoView(this) {
            override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                setMeasuredDimension(getDefaultSize(0, widthMeasureSpec), getDefaultSize(0, heightMeasureSpec))
            }
        }.apply {
            layoutParams = FrameLayout.LayoutParams(-1, -1)
            setOnPreparedListener { mp ->
                mp.setVolume(0f, 0f)
                mp.isLooping = true
                start()
            }
            setOnErrorListener { _, _, _ ->
                scope.launch {
                    delay(5000)
                    startWroclawStream()
                }
                true
            }
        }

        clockOverlay = TextView(this).apply {
            textSize = 28f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setShadowLayer(6f, 0f, 0f, Color.BLACK)
            setPadding(36, 24, 36, 24)
            layoutParams = FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.END)
        }

        root.addView(videoView)
        root.addView(clockOverlay)
        setContentView(root)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        startWroclawStream()
        scope.launch {
            val tf = SimpleDateFormat("HH:mm", Locale("pl", "PL"))
            while (isActive) {
                clockOverlay.text = "Wrocław – Rynek  •  ${tf.format(Date())}"
                delay(15_000)
            }
        }
    }

    private fun startWroclawStream() {
        try {
            val streamUrl = AppConfig.liveCameras[1].second // indeks 1 to Wrocław – Rynek
            val refererHost = "www.webcamera" + ".pl"
            val headers = mapOf(
                "Referer" to "https://$refererHost/",
                "User-Agent" to "Mozilla/5.0 (Linux; Android 12; MiBox) AppleWebKit/537.36"
            )
            videoView.setVideoURI(Uri.parse(streamUrl), headers)
        } catch (_: Exception) { }
    }

    override fun onDreamingStopped() {
        super.onDreamingStopped()
        if (::videoView.isInitialized) videoView.stopPlayback()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        scope.cancel()
    }
}
