package com.catch7ng.ostatus

import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity

abstract class SettingsPageActivity : AppCompatActivity() {
    @get:StringRes protected abstract val pageTitle: Int
    protected abstract fun addSettings(content: LinearLayout)

    protected val dark get() = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    protected val cardColor get() = if (dark) Color.rgb(28, 28, 30) else Color.WHITE
    protected val primary get() = if (dark) Color.WHITE else Color.BLACK
    protected val secondary get() = if (dark) Color.rgb(142, 142, 147) else Color.rgb(99, 99, 102)
    protected val separator get() = if (dark) Color.rgb(56, 56, 58) else Color.rgb(229, 229, 234)

    protected fun dp(value: Int) = (value * resources.displayMetrics.density + 0.5f).toInt()

    protected fun helpButton(description: Int, open: () -> Unit) = ImageButton(this).apply {
        setImageResource(R.drawable.ic_circle_exclamation)
        scaleType = ImageView.ScaleType.CENTER
        setColorFilter(secondary)
        val ripple = TypedValue()
        theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, ripple, true)
        setBackgroundResource(ripple.resourceId)
        setPadding(0, 0, 0, 0)
        contentDescription = getString(description)
        setOnClickListener { open() }
    }

    protected fun choiceGroup() = RadioGroup(this).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable().apply { setColor(cardColor); cornerRadius = dp(14).toFloat() }
        clipToOutline = true
        setPadding(dp(12), 0, dp(12), 0)
        dividerDrawable = GradientDrawable().apply { setColor(separator); setSize(1, 1) }
        showDividers = LinearLayout.SHOW_DIVIDER_MIDDLE
    }

    protected fun choiceRow(label: String) = RadioButton(this).apply {
        id = View.generateViewId()
        text = label
        textSize = 16f
        setTextColor(primary)
        buttonTintList = ColorStateList.valueOf(primary)
        minHeight = dp(54)
        setPaddingRelative(dp(8), dp(8), dp(8), dp(8))
    }

    protected inner class Segments<T>(
        private val options: List<T>,
        initial: T,
        label: (T) -> String,
        onSelect: (T) -> Unit
    ) : LinearLayout(this@SettingsPageActivity) {
        var selection = initial
            set(value) {
                field = value
                updateSelection()
            }

        init {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            minimumHeight = dp(48)
            setPadding(dp(3), dp(3), dp(3), dp(3))
            background = GradientDrawable().apply {
                setColor(if (dark) Color.rgb(44, 44, 46) else Color.rgb(229, 229, 234))
                cornerRadius = dp(12).toFloat()
            }
            for (option in options) {
                val button = TextView(context).apply {
                    text = label(option)
                    textSize = 15f
                    gravity = Gravity.CENTER
                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                    setPadding(dp(4), dp(4), dp(4), dp(4))
                    isFocusable = true
                    setOnClickListener {
                        if (selection != option) {
                            selection = option
                            onSelect(option)
                        }
                    }
                }
                addView(button, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
            }
            updateSelection()
        }

        private fun updateSelection() {
            options.forEachIndexed { index, option ->
                val button = getChildAt(index) as TextView
                button.isSelected = option == selection
                button.setTextColor(if (button.isSelected) primary else secondary)
                button.background = if (button.isSelected) GradientDrawable().apply {
                    setColor(cardColor)
                    cornerRadius = dp(9).toFloat()
                } else null
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this).apply { setBackgroundResource(R.color.page_background) }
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
