package com.catch7ng.ostatus

import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

class LanguageActivity : SettingsPageActivity() {
    override val pageTitle = R.string.language
    private val languages = listOf(null, Locale.ENGLISH, Locale.forLanguageTag("zh-Hans"), Locale.forLanguageTag("zh-Hant"), Locale.KOREAN)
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
