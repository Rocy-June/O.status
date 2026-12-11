package com.catch7ng.ostatus

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog

class AppearanceActivity : SettingsPageActivity() {
    override val pageTitle = R.string.indicator_appearance
    private val prefs by lazy { getSharedPreferences("settings", MODE_PRIVATE) }
    private lateinit var settings: AppearanceSettings
    private lateinit var autoSwitch: OStatusSwitch
    private lateinit var batterySwitch: OStatusSwitch
    private lateinit var status: TextView
    private lateinit var baseHint: TextView
    private lateinit var custom: LinearLayout
    private val choices = mutableMapOf<BaseStyle, RadioButton>()
    private val colourValues = mutableMapOf<ColourPart, TextView>()
    private lateinit var previewStrip: LinearLayout
    private val samples = mutableListOf<IndicatorSample>()
    private var scene = PreviewScene.WIFI

    override fun onCreate(savedInstanceState: Bundle?) {
        scene = savedInstanceState?.getString("scene")?.let(PreviewScene::valueOf) ?: PreviewScene.WIFI
        super.onCreate(savedInstanceState)
        AutoColour.reading.observe(this) { updateStatus() }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("scene", scene.name)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun addSettings(content: LinearLayout) {
        settings = AppearanceSettings.load(this)
        section(content, R.string.appearance_preview)
        addPreviews(content)

        val mode = card(content)
        autoSwitch = toggle(mode, R.string.auto_theme) { checked ->
            prefs.edit().putBoolean(AppearanceSettings.AUTO, checked).apply()
            settings = settings.copy(automatic = checked)
            updateMode()
        }
        val explanation = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), 0, dp(8), 0)
            mode.addView(this)
        }
        status = text(13, secondary)
        explanation.addView(status, LinearLayout.LayoutParams(0, -2, 1f))
        val help = ImageButton(this).apply {
            setImageResource(R.drawable.ic_circle_exclamation)
            scaleType = ImageView.ScaleType.CENTER
            setColorFilter(secondary)
            selectable(this, true)
            contentDescription = getString(R.string.indicator_colour_help)
            setOnClickListener { IndicatorColourInfoDialog().show(supportFragmentManager, "auto_help") }
        }
        explanation.addView(help, LinearLayout.LayoutParams(dp(48), dp(48)))

        section(content, R.string.base_style)
        baseHint = text(13, secondary).apply {
            setText(R.string.base_hint)
            setPadding(dp(12), 0, dp(12), dp(7))
        }
        content.addView(baseHint)
        val styles = choiceGroup()
        content.addView(styles, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        for (style in BaseStyle.entries) {
            if (style == BaseStyle.SYSTEM && settings.base != style) continue
            val button = choiceRow(getString(style.label)).apply {
                setOnClickListener {
                    prefs.edit().putString(AppearanceSettings.BASE, style.name).apply()
                    refresh()
                }
            }
            choices[style] = button
            styles.addView(button, RadioGroup.LayoutParams(-1, -2))
        }
        custom = card(content)
        for (part in ColourPart.entries) {
            val line = row(custom, part.label)
            val value = text(13, secondary)
            colourValues[part] = value
            line.addView(value)
            clickable(line) {
                IndicatorColourEditor.create(part, effectiveColour(part)).show(supportFragmentManager, "edit_colour")
            }
        }

        section(content, R.string.display_layout)
        val layout = card(content)
        batterySwitch = toggle(layout, R.string.battery_percentage) { enabled ->
            prefs.edit().putBoolean("battery_percentage", enabled).apply()
            BootPrefs.setBatteryPercentage(this, enabled)
            updateSamples()
        }
        val position = row(layout, R.string.position_size)
        position.addView(ForwardChevronView(this), LinearLayout.LayoutParams(dp(18), dp(32)))
        clickable(position) { startActivity(Intent(this, PositionSizeActivity::class.java)) }
        refresh()
    }

    private fun addPreviews(content: LinearLayout) {
        previewStrip = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        content.addView(HorizontalScrollView(this).apply {
            isFillViewport = true
            isHorizontalScrollBarEnabled = false
            addView(previewStrip)
        })
        val grounds = if (dark) {
            listOf(PreviewGround.DARK, PreviewGround.CHECKS, PreviewGround.LIGHT)
        } else {
            listOf(PreviewGround.LIGHT, PreviewGround.CHECKS, PreviewGround.DARK)
        }
        for ((index, ground) in grounds.withIndex()) {
            val sample = sampleDrawable(ground, 12)
            samples += sample
            val frame = FrameLayout(this).apply {
                background = rounded(cardColor, 12)
                clipToOutline = true
                foreground = rounded(Color.TRANSPARENT, 12).apply { setStroke(dp(1), separator) }
                contentDescription = getString(R.string.enlarge_preview, getString(ground.label))
                addView(View(this@AppearanceActivity).apply { background = sample })
                setOnClickListener { showLargePreview(ground) }
            }
            previewStrip.addView(frame, LinearLayout.LayoutParams(dp(76), dp(72), 1f).apply {
                if (index > 0) marginStart = dp(8)
            })
        }
        val selector = Segments(PreviewScene.entries, scene, { getString(it.label) }) { selected ->
            scene = selected
            updateSamples()
        }
        content.addView(selector, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
    }

    private fun showLargePreview(ground: PreviewGround) {
        val sample = sampleDrawable(ground).apply {
            appearance = scene.sample(settings, prefs.getBoolean("battery_percentage", false), dark)
            indicatorSize = dp(128)
        }
        val panel = FrameLayout(this).apply {
            addView(View(context).apply { background = sample }, FrameLayout.LayoutParams(-1, dp(180)))
        }
        AlertDialog.Builder(this).setTitle(ground.label).setView(panel)
            .setPositiveButton(android.R.string.ok, null).show().applySettingsStyle()
    }

    internal fun saveColour(part: ColourPart, colour: Int?) {
        val editor = prefs.edit()
        if (colour == null) editor.remove(part.key) else editor.putInt(part.key, colour)
        editor.apply()
        refresh()
    }

    private fun effectiveColour(part: ColourPart): Int = settings.overrides[part]
        ?: if (part == ColourPart.TRACK) scene.sample(settings, true, dark).track else settings.primary(dark)

    private fun refresh() {
        settings = AppearanceSettings.load(this)
        autoSwitch.isOn = settings.automatic
        batterySwitch.isOn = prefs.getBoolean("battery_percentage", false)
        for ((style, button) in choices) {
            button.visibility = if (style == BaseStyle.SYSTEM && style != settings.base) View.GONE else View.VISIBLE
            button.isChecked = style == settings.base
            val sample = sampleDrawable(PreviewGround.CHECKS, 6).apply {
                appearance = PreviewScene.WIFI.sample(settings.copy(base = style), false, dark)
                setBounds(0, 0, dp(40), dp(32))
            }
            button.setCompoundDrawablesRelative(null, null, sample, null)
        }
        custom.visibility = if (settings.base == BaseStyle.CUSTOM) View.VISIBLE else View.GONE
        if (settings.base == BaseStyle.CUSTOM) for ((part, label) in colourValues) {
            val colour = effectiveColour(part)
            label.text = if (part == ColourPart.PRIMARY || settings.overrides.containsKey(part))
                colourCode(colour) else getString(R.string.inherit_colour)
            val chip = rounded(colour, 9).apply { setStroke(dp(1), secondary); setBounds(0, 0, dp(18), dp(18)) }
            label.setCompoundDrawablesRelative(chip, null, null, null)
            label.compoundDrawablePadding = dp(8)
        }
        updateMode()
        updateSamples()
    }

    private fun updateMode() {
        baseHint.visibility = if (settings.automatic) View.VISIBLE else View.GONE
        updateStatus()
    }

    private fun updateStatus() {
        status.text = settings.summary(this, AutoColour.reading.value)
    }

    private fun updateSamples() {
        val appearance = scene.sample(settings, prefs.getBoolean("battery_percentage", false), dark)
        val size = indicatorSizePx(prefs, resources.displayMetrics.density)
        for ((index, sample) in samples.withIndex()) {
            val tile = previewStrip.getChildAt(index)
            val width = maxOf(dp(76), size)
            val height = maxOf(dp(72), size)
            if (tile.layoutParams.width != width || tile.layoutParams.height != height) {
                tile.layoutParams = tile.layoutParams.apply { this.width = width; this.height = height }
            }
            sample.indicatorSize = size
            sample.appearance = appearance
        }
    }

    private fun text(size: Int, colour: Int) = TextView(this).apply { textSize = size.toFloat(); setTextColor(colour) }
    private fun section(parent: LinearLayout, title: Int) {
        parent.addView(text(13, secondary).apply {
            setText(title); isAccessibilityHeading = true; setPadding(dp(12), dp(12), dp(12), dp(6))
        })
    }
    private fun rounded(colour: Int, radius: Int) = GradientDrawable().apply { setColor(colour); cornerRadius = dp(radius).toFloat() }
    private fun card(parent: LinearLayout) = SettingsCard(this, cardColor, separator).also {
        parent.addView(it, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
    }
    private fun row(parent: LinearLayout, title: Int) = SettingsRow(this, getString(title), primary).also { parent.addView(it) }
    private fun selectable(view: View, borderless: Boolean = false) {
        val value = TypedValue()
        theme.resolveAttribute(if (borderless) android.R.attr.selectableItemBackgroundBorderless else android.R.attr.selectableItemBackground, value, true)
        view.setBackgroundResource(value.resourceId)
    }
    private fun clickable(view: View, action: () -> Unit) {
        selectable(view)
        view.isFocusable = true
        view.setOnClickListener { action() }
    }
    private fun toggle(parent: LinearLayout, label: Int, change: (Boolean) -> Unit): OStatusSwitch {
        return row(parent, label).addToggle(false) { checked -> change(checked); true }
    }
}
