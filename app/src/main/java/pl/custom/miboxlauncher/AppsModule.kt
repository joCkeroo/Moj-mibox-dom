package pl.custom.miboxlauncher

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

class AppsModule(private val context: Context) {

    private val prefs = context.getSharedPreferences("mibox_apps_prefs", Context.MODE_PRIVATE)
    private val container = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        clipChildren = false
        clipToPadding = false
        layoutParams = LinearLayout.LayoutParams(-1, -2)
    }

    fun getView(): LinearLayout {
        refreshGrid()
        return container
    }

    fun showAppPickerDialog() {
        val allApps = getInstalledApps()
        val names = allApps.map { it.first }.toTypedArray()
        val packages = allApps.map { it.second }
        val savedSet = prefs.getStringSet("selected_apps", null)

        val checked = BooleanArray(packages.size) { idx ->
            savedSet == null || savedSet.contains(packages[idx])
        }

        AlertDialog.Builder(context)
            .setTitle("Wybierz aplikacje na ekran główny")
            .setMultiChoiceItems(names, checked) { _, which, isChecked ->
                checked[which] = isChecked
            }
            .setPositiveButton("Zapisz") { _, _ ->
                val newSet = mutableSetOf<String>()
                for (i in packages.indices) {
                    if (checked[i]) newSet.add(packages[i])
                }
                prefs.edit().putStringSet("selected_apps", newSet).apply()
                refreshGrid()
            }
            .setNegativeButton("Anuluj", null)
            .show()
    }

    private fun getInstalledApps(): List<Triple<String, String, Drawable>> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        }
        var apps = pm.queryIntentActivities(mainIntent, 0)
        if (apps.isEmpty()) {
            val fallback = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            apps = pm.queryIntentActivities(fallback, 0)
        }
        return apps.filter { it.activityInfo.packageName != context.packageName }
            .map { Triple(it.loadLabel(pm).toString(), it.activityInfo.packageName, it.loadIcon(pm)) }
            .sortedBy { it.first }
    }

    fun refreshGrid() {
        container.removeAllViews()
        val pm = context.packageManager
        val savedSet = prefs.getStringSet("selected_apps", null)
        val visibleApps = getInstalledApps().filter { savedSet == null || savedSet.contains(it.second) }

        val columns = 5
        val tileHeight = 175
        visibleApps.chunked(columns).forEach { rowApps ->
            val rowLayout = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                clipChildren = false
                clipToPadding = false
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 20 }
            }

            for (colIndex in 0 until columns) {
                if (colIndex < rowApps.size) {
                    val (appName, pkg, appIcon) = rowApps[colIndex]
                    val tvBanner = try { pm.getApplicationBanner(pkg) } catch (_: Exception) { null }

                    val tile = LinearLayout(context).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER
                        isFocusable = true
                        isClickable = true
                        clipToOutline = true
                        layoutParams = LinearLayout.LayoutParams(0, tileHeight, 1f).apply {
                            if (colIndex < columns - 1) marginEnd = 20
                        }

                        val normalBg = GradientDrawable().apply {
                            setColor(AppConfig.cardGlassBg)
                            cornerRadius = 20f
                            setStroke(2, AppConfig.cardBorder)
                        }
                        val focusedBg = GradientDrawable().apply {
                            setColor(if (AppConfig.isNightMode) Color.parseColor("#E61E293B") else Color.parseColor("#E6FFFFFF"))
                            cornerRadius = 20f
                            setStroke(5, AppConfig.accentBlue)
                        }
                        background = normalBg

                        if (tvBanner != null) {
                            addView(ImageView(context).apply {
                                setImageDrawable(tvBanner)
                                scaleType = ImageView.ScaleType.FIT_XY
                                layoutParams = LinearLayout.LayoutParams(-1, -1)
                            })
                        } else {
                            setPadding(20, 14, 20, 14)
                            addView(ImageView(context).apply {
                                setImageDrawable(appIcon)
                                layoutParams = LinearLayout.LayoutParams(64, 64).apply { marginEnd = 14 }
                            })
                            addView(TextView(context).apply {
                                text = appName
                                textSize = 15f
                                setTextColor(AppConfig.textPrimary)
                                typeface = Typeface.DEFAULT_BOLD
                                maxLines = 2
                                setShadowLayer(4f, 0f, 0f, AppConfig.textShadowColor)
                            })
                        }

                        setOnFocusChangeListener { _, hasFocus ->
                            background = if (hasFocus) focusedBg else normalBg
                            scaleX = if (hasFocus) 1.06f else 1.0f
                            scaleY = if (hasFocus) 1.06f else 1.0f
                        }
                        setOnClickListener {
                            val launch = pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg)
                            if (launch != null) context.startActivity(launch)
                        }
                        setOnLongClickListener {
                            showAppPickerDialog()
                            true
                        }
                    }
                    rowLayout.addView(tile)
                } else {
                    rowLayout.addView(View(context).apply {
                        layoutParams = LinearLayout.LayoutParams(0, tileHeight, 1f).apply {
                            if (colIndex < columns - 1) marginEnd = 20
                        }
                    })
                }
            }
            container.addView(rowLayout)
        }
    }
}
