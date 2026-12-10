package com.catch7ng.ostatus

import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity

abstract class SettingsPageActivity : AppCompatActivity() {
    @get:StringRes protected abstract val pageTitle: Int
    protected abstract fun addSettings(content: LinearLayout)

    protected val dark get() = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    private val pageColor get() = if (dark) Color.BLACK else Color.rgb(242, 242, 247)
    protected val cardColor get() = if (dark) Color.rgb(28, 28, 30) else Color.WHITE
    protected val primary get() = if (dark) Color.WHITE else Color.BLACK
    protected val secondary get() = if (dark) Color.rgb(142, 142, 147) else Color.rgb(99, 99, 102)
    protected val separator get() = if (dark) Color.rgb(56, 56, 58) else Color.rgb(229, 229, 234)

    protected fun dp(value: Int) = (value * resources.displayMetrics.density + 0.5f).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = pageColor
        window.navigationBarColor = pageColor
        if (!dark) window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR

        val scroll = ScrollView(this).apply { setBackgroundColor(pageColor) }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(38), dp(20), dp(28))
        }
        val back = BackChevronView(this).apply { setOnClickListener { finish() } }
        content.addView(back, LinearLayout.LayoutParams(dp(44), dp(44)).apply {
            marginStart = -dp(12)
            bottomMargin = dp(2)
        })
        content.addView(TextView(this).apply {
            setText(pageTitle)
            textSize = 34f
            setTextColor(primary)
            typeface = Typeface.DEFAULT_BOLD
            isAccessibilityHeading = true
            setPadding(dp(2), 0, 0, dp(14))
        })
        addSettings(content)
        scroll.addView(content)
        GeistTypography.apply(scroll)
        setContentView(scroll)
    }
}
