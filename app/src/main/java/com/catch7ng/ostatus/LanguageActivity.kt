package com.catch7ng.ostatus

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.View
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale
import kotlin.math.ceil

class LanguageActivity : SettingsPageActivity() {
    override val pageTitle = R.string.language
    private val languages = listOf(null) + listOf(
        Locale.ENGLISH,
        Locale.forLanguageTag("zh-Hans"),
        Locale.forLanguageTag("zh-Hant"),
        Locale.KOREAN
    ).sortedBy { it.toLanguageTag().lowercase(Locale.ROOT) }
    private lateinit var choices: RadioGroup

    override fun addSettings(content: LinearLayout) {
        choices = RadioGroup(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(cardColor)
                cornerRadius = dp(14).toFloat()
            }
            clipToOutline = true
            setPadding(dp(12), 0, dp(12), 0)
            dividerDrawable = GradientDrawable().apply {
                setColor(separator)
                setSize(1, 1)
            }
            showDividers = LinearLayout.SHOW_DIVIDER_MIDDLE
        }
        for (locale in languages) {
            val row = RadioButton(this).apply {
                id = View.generateViewId()
                text = locale?.getDisplayName(locale) ?: getString(R.string.system_default)
                textSize = 16f
                setTextColor(primary)
                buttonTintList = ColorStateList.valueOf(primary)
                minHeight = dp(54)
                setPaddingRelative(dp(8), dp(8), dp(8), dp(8))
                if (locale != null) {
                    val code = locale.toLanguageTag()
                    val codeLabel = LanguageCodeDrawable(context, code, secondary)
                    setCompoundDrawablesRelative(null, null, codeLabel, null)
                    compoundDrawablePadding = dp(8)
                    contentDescription = "$text ($code)"
                }
                setOnClickListener {
                    val requested = if (locale == null) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.create(locale)
                    AppCompatDelegate.setApplicationLocales(requested)
                }
            }
            choices.addView(row, RadioGroup.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        }
        content.addView(choices)
    }

    override fun onResume() {
        super.onResume()
        val current = AppCompatDelegate.getApplicationLocales()[0]
        val index = languages.indexOfFirst { locale ->
            if (locale == null || current == null) locale == current
            else LocaleListCompat.matchesLanguageAndScript(locale, current)
        }
        choices.check(choices.getChildAt(index)?.id ?: View.NO_ID)
    }
}

// A trailing compound drawable keeps the entire row a single native radio button.
private class LanguageCodeDrawable(context: Context, private val code: String, textColor: Int) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        typeface = context.resources.getFont(R.font.geist_variable)
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 12f, context.resources.displayMetrics)
        textAlign = Paint.Align.RIGHT
    }

    init {
        val metrics = paint.fontMetricsInt
        setBounds(0, 0, ceil(paint.measureText(code)).toInt(), metrics.descent - metrics.ascent)
    }

    override fun draw(canvas: Canvas) {
        canvas.drawText(code, bounds.right.toFloat(), bounds.top - paint.ascent(), paint)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Android")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}
