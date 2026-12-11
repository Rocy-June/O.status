package com.catch7ng.ostatus

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.roundToInt

private fun View.dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()

internal class SettingsCard(context: Context, colour: Int, dividerColour: Int? = null) : LinearLayout(context) {
    init {
        orientation = VERTICAL
        background = GradientDrawable().apply { setColor(colour); cornerRadius = dp(14).toFloat() }
        clipToOutline = true
        if (dividerColour != null) {
            dividerDrawable = InsetDrawable(GradientDrawable().apply {
                setColor(dividerColour)
                setSize(1, 1)
            }, dp(16), 0, dp(14), 0)
            showDividers = SHOW_DIVIDER_MIDDLE
        }
    }
}

internal class SettingsRow(
    context: Context,
    private val title: String,
    colour: Int,
    subtitle: TextView? = null,
    titleAction: View? = null
) : LinearLayout(context) {
    init {
        gravity = Gravity.CENTER_VERTICAL
        setPaddingRelative(dp(16), dp(if (titleAction == null) 9 else 3), dp(14), dp(if (titleAction == null) 9 else 3))
        minimumHeight = dp(54)
        val label = TextView(context).apply { text = title; textSize = 16f; setTextColor(colour) }
        val labels = if (subtitle == null) label else LinearLayout(context).apply {
            orientation = VERTICAL
            addView(label)
            addView(subtitle)
        }
        if (titleAction == null) {
            addView(labels, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        } else {
            val group = LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
                addView(labels, LayoutParams(-2, -2, 1f))
                addView(titleAction, LayoutParams(dp(48), dp(48)))
            }
            addView(FrameLayout(context).apply {
                addView(group, FrameLayout.LayoutParams(-2, -2, Gravity.START or Gravity.CENTER_VERTICAL))
            }, LayoutParams(0, -2, 1f))
        }
    }

    fun addToggle(initial: Boolean, onToggle: (Boolean) -> Boolean): OStatusSwitch {
        val toggle = OStatusSwitch(context).apply {
            contentDescription = title
            isOn = initial
            onToggleRequested = onToggle
        }
        addView(toggle, LayoutParams(dp(51), dp(31)))
        setOnClickListener { toggle.requestToggle() }
        return toggle
    }
}
