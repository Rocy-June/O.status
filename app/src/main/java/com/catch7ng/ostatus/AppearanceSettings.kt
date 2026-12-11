package com.catch7ng.ostatus

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.provider.Settings
import android.graphics.Color
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData

internal enum class BaseStyle(val label: Int) {
    BLACK(R.string.colour_black), WHITE(R.string.colour_white), GREY(R.string.colour_grey),
    CUSTOM(R.string.colour_custom), SYSTEM(R.string.system_default)
}

internal enum class ColourPart(val label: Int) {
    PRIMARY(R.string.primary_colour), ARC(R.string.battery_arc), TRACK(R.string.battery_track),
    NUMBER(R.string.battery_number), SIGNAL(R.string.cellular_dots), WIFI(R.string.wifi),
    MOBILE(R.string.mobile_text), AIRPLANE(R.string.airplane_icon);

    val key get() = "indicator_colour_$name"
}

internal data class AppearanceSettings(
    val automatic: Boolean,
    val base: BaseStyle,
    val overrides: Map<ColourPart, Int>
) {
    fun primary(night: Boolean) = when (base) {
        BaseStyle.BLACK -> Color.BLACK
        BaseStyle.WHITE -> Color.WHITE
        BaseStyle.GREY -> GREY
        BaseStyle.CUSTOM -> overrides[ColourPart.PRIMARY] ?: GREY
        BaseStyle.SYSTEM -> if (night) Color.WHITE else Color.BLACK
    }

    companion object {
        const val AUTO = "indicator_auto"
        const val BASE = "indicator_base"
        const val GREY = 0xFF808080.toInt()

        fun load(context: Context): AppearanceSettings {
            val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
            if (!prefs.contains(BASE)) {
                val old = prefs.getString("color_mode", null) ?: if (prefs.contains("black5")) {
                    if (prefs.getBoolean("black5", false)) "black" else "white"
                } else null
                val base = when (old) {
                    "black" -> BaseStyle.BLACK
                    "white" -> BaseStyle.WHITE
                    "auto" -> BaseStyle.SYSTEM
                    else -> {
                        val app = context.packageManager.getPackageInfo(context.packageName, 0)
                        if (app.firstInstallTime < app.lastUpdateTime) BaseStyle.SYSTEM else BaseStyle.GREY
                    }
                }
                val editor = prefs.edit()
                if (!prefs.contains("battery_percentage") && BootPrefs.batteryPercentage(context)) {
                    editor.putBoolean("battery_percentage", true)
                }
                editor.putString(BASE, base.name)
                    .putBoolean(AUTO, old != "black" && old != "white").apply()
            }
            val storedBase = prefs.getString(BASE, null)
            val base = BaseStyle.entries.find { it.name == storedBase } ?: BaseStyle.GREY
            val colours = ColourPart.entries.filter { prefs.contains(it.key) }
                .associateWith { prefs.getInt(it.key, GREY) }
            return AppearanceSettings(prefs.getBoolean(AUTO, true), base, colours)
        }
    }
}

// The overlay and settings Activities share a process. A reading is valid only for this session.
internal object AutoColour {
    private val latest = MutableLiveData<Boolean?>(null)
    val reading: LiveData<Boolean?> get() = latest

    fun publish(black: Boolean?) {
        if (latest.value != black) latest.value = black
    }
}

internal fun AppearanceSettings.summary(context: Context, black: Boolean?): String {
    val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    if (!prefs.getBoolean("duo_enabled", true) || !Settings.canDrawOverlays(context)) {
        return context.getString(R.string.overlay_inactive)
    }
    val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    val baseLabel = if (base == BaseStyle.SYSTEM) {
        if (night) R.string.colour_white else R.string.colour_black
    } else base.label
    return when {
        !automatic -> context.getString(baseLabel)
        black == null -> context.getString(R.string.using_base, context.getString(baseLabel))
        else -> context.getString(R.string.following_colour,
            context.getString(if (black) R.string.colour_black else R.string.colour_white))
    }
}

internal fun indicatorSizePx(prefs: SharedPreferences, density: Float): Int {
    val baseScale = .62f + prefs.getInt("size5", 24) / 200f
    val scale = baseScale * 1.56f * (prefs.getInt("duo_scale_v3_pct", 100) / 100f)
    return (36 * density * scale).toInt()
}
