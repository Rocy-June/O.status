package com.catch7ng.ostatus

import android.content.Intent
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.InputFilter
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import java.text.NumberFormat

class PositionSizeActivity : SettingsPageActivity() {
    private enum class PositionValue(
        val label: Int, val key: String, val default: Int, val range: IntRange, val step: Int = 1
    ) {
        SIZE(R.string.size, "duo_scale_v3_pct", 100, 50..250, 5),
        HORIZONTAL(R.string.horizontal, "duo_h_offset", 0, -10_000..10_000),
        VERTICAL(R.string.vertical, "duo_v_offset_v2", 0, -10_000..10_000),
        DND(R.string.dnd_avoidance_distance, DndAvoidance.DISTANCE,
            DndAvoidance.DEFAULT_DISTANCE, 0..DndAvoidance.MAX_DISTANCE)
    }

    override val pageTitle = R.string.position_size
    private val prefs by lazy { getSharedPreferences("settings", MODE_PRIVATE) }
    private val controlFill get() = if (dark) Color.rgb(58, 58, 60) else Color.rgb(229, 229, 234)
    private val numberFields = mutableMapOf<PositionValue, EditText>()
    private var editingField: EditText? = null
    private lateinit var settingsContent: LinearLayout
    private lateinit var dndSwitch: OStatusSwitch
    private lateinit var positionSegments: Segments<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycle.addObserver(OverlayPositionPreview)
    }

    override fun onPause() {
        finishNumberEdit()
        super.onPause()
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        val field = editingField
        if (event.actionMasked == MotionEvent.ACTION_DOWN && field != null) {
            val location = IntArray(2)
            field.getLocationOnScreen(location)
            val bounds = Rect(location[0], location[1], location[0] + field.width, location[1] + field.height)
            if (!bounds.contains(event.rawX.toInt(), event.rawY.toInt())) {
                finishNumberEdit()
            }
        }
        return super.dispatchTouchEvent(event)
    }

    override fun addSettings(content: LinearLayout) {
        settingsContent = content
        content.isFocusableInTouchMode = true
        content.descendantFocusability = LinearLayout.FOCUS_BEFORE_DESCENDANTS
        content.addView(TextView(this).apply {
            setText(R.string.section_position)
            textSize = 13f
            setTextColor(secondary)
            setPadding(dp(16), dp(2), 0, dp(7))
        })
        positionSegments = Segments(listOf("left", "right"), selectedSide(),
            { getString(if (it == "left") R.string.left else R.string.right) }) { side ->
            prefs.edit().putString("duo_side", side).apply()
            applyNow()
        }
        content.addView(positionSegments, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(18) })

        val card = SettingsCard(this, cardColor)
        card.addView(controlRow(PositionValue.SIZE))
        card.addView(separatorView())
        card.addView(offsetHeading())
        card.addView(controlRow(PositionValue.HORIZONTAL))
        card.addView(separatorView())
        card.addView(controlRow(PositionValue.VERTICAL))
        content.addView(card)
        addDndAvoidance(content)
        content.addView(Button(this).apply {
            setText(R.string.reset_to_default)
            textSize = 16f
            isAllCaps = false
            stateListAnimator = null
            setTextColor(primary)
            background = rounded(cardColor, 14)
            setOnClickListener { resetPosition() }
        }, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(20) })
        content.requestFocus()
    }

    private fun addDndAvoidance(content: LinearLayout) {
        val card = SettingsCard(this, cardColor, separator)
        content.addView(card, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        val description = TextView(this).apply {
            setText(R.string.dnd_avoidance_hint)
            textSize = 13f
            setTextColor(secondary)
            setPaddingRelative(0, dp(3), dp(6), 0)
        }
        val title = SettingsRow(this, getString(R.string.dnd_avoidance), primary, description)
        dndSwitch = title.addToggle(DndAvoidance.isEnabled(prefs)) { enabled ->
            prefs.edit().putBoolean(DndAvoidance.ENABLED, enabled).apply()
            applyNow()
            true
        }
        card.addView(title)
        card.addView(controlRow(PositionValue.DND))
    }

    private fun resetPosition() {
        finishNumberEdit()
        val edit = prefs.edit().putString("duo_side", "right").remove(DndAvoidance.ENABLED)
        for (control in PositionValue.entries) edit.remove(control.key)
        edit.apply()
        for ((control, field) in numberFields) showNumber(field, control)
        dndSwitch.isOn = DndAvoidance.isEnabled(prefs)
        positionSegments.selection = selectedSide()
        applyNow()
    }

    private fun offsetHeading() = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPaddingRelative(dp(16), 0, dp(14), 0)
        addView(TextView(context).apply {
            setText(R.string.position_offset)
            textSize = 13f
            setTextColor(secondary)
            isAccessibilityHeading = true
        }, LinearLayout.LayoutParams(-2, -2))
        addView(helpButton(R.string.position_offset_help) {
            if (supportFragmentManager.findFragmentByTag("offset_help") == null) {
                PositionShiftInfoDialog().showNow(supportFragmentManager, "offset_help")
            }
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
    }

    private fun selectedSide() = if (prefs.getString("duo_side", "right") == "left") "left" else "right"

    private fun controlRow(control: PositionValue): LinearLayout {
        val title = getString(control.label)
        val field = numberField(control)
        numberFields[control] = field
        val controls = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL or Gravity.END
            addView(ImageButton(context).apply {
                setImageResource(R.drawable.ic_reset_value)
                scaleType = ImageView.ScaleType.CENTER
                setColorFilter(secondary)
                val ripple = TypedValue()
                context.theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, ripple, true)
                setBackgroundResource(ripple.resourceId)
                setPadding(0, 0, 0, 0)
                contentDescription = getString(R.string.reset_position_value, title)
                tooltipText = contentDescription
                setOnClickListener {
                    finishNumberEdit()
                    saveNumber(control, control.default)
                    showNumber(field, control)
                }
            }, LinearLayout.LayoutParams(dp(48), dp(48)))
            addView(stepButton(control, -1), LinearLayout.LayoutParams(dp(44), dp(48)))
            addView(field, LinearLayout.LayoutParams(dp(72), dp(48)).apply {
                marginStart = dp(4)
                marginEnd = dp(4)
            })
            addView(stepButton(control, 1), LinearLayout.LayoutParams(dp(44), dp(48)))
        }
        val narrow = resources.configuration.screenWidthDp < 360 || resources.configuration.fontScale >= 1.3f
        return LinearLayout(this).apply {
            orientation = if (narrow) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(62)
            setPaddingRelative(dp(16), dp(8), dp(12), dp(8))
            val label = TextView(context).apply {
                text = title
                textSize = 16f
                setTextColor(primary)
                labelFor = field.id
            }
            addView(label, if (narrow) LinearLayout.LayoutParams(-1, -2) else LinearLayout.LayoutParams(0, -2, 1f))
            addView(controls, LinearLayout.LayoutParams(if (narrow) -1 else -2, -2).apply {
                if (narrow) topMargin = dp(4) else marginStart = dp(6)
            })
        }
    }

    private fun numberField(control: PositionValue): EditText = EditText(this).apply {
        id = View.generateViewId()
        isSingleLine = true
        textSize = 15f
        gravity = Gravity.CENTER
        setPadding(dp(4), 0, dp(4), 0)
        setTextColor(primary)
        setRawInputType(InputType.TYPE_CLASS_NUMBER or
            if (control.range.first < 0) InputType.TYPE_NUMBER_FLAG_SIGNED else 0)
        imeOptions = EditorInfo.IME_ACTION_DONE or EditorInfo.IME_FLAG_NO_EXTRACT_UI
        filters = arrayOf(InputFilter.LengthFilter(12))
        background = null
        showNumber(this, control)
        setOnFocusChangeListener { _, editing ->
            if (editing) {
                editingField = this
                setText(readNumber(control).toString())
                selectAll()
            } else {
                if (editingField === this) editingField = null
                val value = text.toString().trim().replace('−', '-').toLongOrNull()
                if (value != null) saveNumber(control, value.coerceIn(control.range.first.toLong(), control.range.last.toLong()).toInt())
                showNumber(this, control)
            }
        }
        setOnEditorActionListener { _, action, key ->
            if (action == EditorInfo.IME_ACTION_DONE || key?.keyCode == KeyEvent.KEYCODE_ENTER) {
                if (key == null || key.action == KeyEvent.ACTION_DOWN) finishNumberEdit()
                true
            } else false
        }
    }

    private fun finishNumberEdit() {
        val field = editingField ?: return
        field.clearFocus()
        settingsContent.requestFocus()
        getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(field.windowToken, 0)
    }

    private fun readNumber(control: PositionValue) =
        prefs.getInt(control.key, control.default).coerceIn(control.range)

    private fun showNumber(field: EditText, control: PositionValue) {
        val value = readNumber(control)
        val locale = resources.configuration.locales[0]
        field.setText(when (control) {
            PositionValue.SIZE -> NumberFormat.getPercentInstance(locale).format(value / 100.0)
            PositionValue.DND -> String.format(locale, "%d", value)
            else -> String.format(locale, if (value > 0) "%+d" else "%d", value)
        })
    }

    private fun saveNumber(control: PositionValue, value: Int) {
        if (prefs.getInt(control.key, control.default) == value) return
        prefs.edit().putInt(control.key, value).apply()
        applyNow()
    }

    private fun stepButton(control: PositionValue, direction: Int): View {
        val handler = Handler(Looper.getMainLooper())
        var repeated = false
        fun step() {
            finishNumberEdit()
            val value = (readNumber(control) + direction * control.step).coerceIn(control.range)
            saveNumber(control, value)
            showNumber(numberFields.getValue(control), control)
        }
        val repeater = object : Runnable {
            override fun run() {
                repeated = true
                step()
                handler.postDelayed(this, 80)
            }
        }
        val button = TextView(this).apply {
            text = if (direction < 0) "−" else "+"
            textSize = 21f
            gravity = Gravity.CENTER
            setTextColor(primary)
            background = rounded(controlFill, 24)
            contentDescription = getString(
                if (direction < 0) R.string.decrease_position_value else R.string.increase_position_value,
                getString(control.label)
            )
            isFocusable = true
            setOnClickListener { step() }
            setOnTouchListener { view, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        repeated = false
                        view.isPressed = true
                        handler.postDelayed(repeater, 420)
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        handler.removeCallbacks(repeater)
                        view.isPressed = false
                        if (event.actionMasked == MotionEvent.ACTION_UP && !repeated) view.performClick()
                    }
                }
                true
            }
        }
        button.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) = Unit
            override fun onViewDetachedFromWindow(view: View) { handler.removeCallbacks(repeater) }
        })
        return button
    }

    private fun rounded(colour: Int, radius: Int) = GradientDrawable().apply {
        setColor(colour)
        cornerRadius = dp(radius).toFloat()
    }

    private fun applyNow() {
        if (prefs.getBoolean("duo_enabled", true) && Settings.canDrawOverlays(this)) {
            ContextCompat.startForegroundService(this, Intent(this, StatusBarService::class.java))
        }
    }

    private fun separatorView() = View(this).apply {
        setBackgroundColor(separator)
        layoutParams = LinearLayout.LayoutParams(-1, 1).apply { marginStart = dp(16) }
    }
}
