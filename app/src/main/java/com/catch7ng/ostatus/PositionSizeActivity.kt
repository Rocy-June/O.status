package com.catch7ng.ostatus

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.*
import androidx.core.content.ContextCompat

class PositionSizeActivity : SettingsPageActivity() {
    override val pageTitle = R.string.position_size
    private val prefs by lazy { getSharedPreferences("settings", MODE_PRIVATE) }
    private val controlFill get() = if (dark) Color.rgb(58,58,60) else Color.rgb(229,229,234)
    private var sizeValue: TextView? = null
    private var hValue: TextView? = null
    private var vValue: TextView? = null
    private lateinit var dndSwitch: OStatusSwitch
    private lateinit var dndValue: TextView
    private lateinit var positionSegments: Segments<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycle.addObserver(OverlayPositionPreview)
    }

    override fun addSettings(content: LinearLayout) {
        content.addView(TextView(this).apply{text=getString(R.string.section_position);textSize=13f;setTextColor(secondary);setPadding(dp(16),dp(2),0,dp(7))})
        positionSegments = Segments(listOf("left", "right"), selectedSide(),
            { getString(if (it == "left") R.string.left else R.string.right) }) { side ->
            prefs.edit().putString("duo_side", side).apply()
            applyNow()
        }
        content.addView(positionSegments, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(18) })

        val card=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;background=GradientDrawable().apply{setColor(cardColor);cornerRadius=dp(14).toFloat()};clipToOutline=true}
        val r1=controlRow(getString(R.string.size), "duo_scale_v3_pct", 100, { adjustSize(-5) }, { adjustSize(5) }); sizeValue=r1.second; card.addView(r1.first); card.addView(sep())
        card.addView(offsetHeading())
        val r2=controlRow(getString(R.string.horizontal), "duo_h_offset", 0, { adjust("duo_h_offset",-1) }, { adjust("duo_h_offset",1) }); hValue=r2.second; card.addView(r2.first); card.addView(sep())
        val r3=controlRow(getString(R.string.vertical), "duo_v_offset_v2", 0, { adjust("duo_v_offset_v2",-1) }, { adjust("duo_v_offset_v2",1) }); vValue=r3.second; card.addView(r3.first)
        content.addView(card)
        addDndAvoidance(content)
        content.addView(Button(this).apply{text=getString(R.string.reset_to_default);textSize=16f;isAllCaps=false;stateListAnimator=null;elevation=0f;translationZ=0f;setTextColor(primary);background=GradientDrawable().apply{setColor(cardColor);cornerRadius=dp(14).toFloat()};setOnClickListener{resetPosition()};layoutParams=LinearLayout.LayoutParams(-1,dp(54)).apply{topMargin=dp(20)}})
        refresh()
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
        val (distance, value) = controlRow(
            getString(R.string.dnd_avoidance_distance), DndAvoidance.DISTANCE,
            DndAvoidance.DEFAULT_DISTANCE, { adjustDndDistance(-1) }, { adjustDndDistance(1) }
        )
        card.addView(distance)
        dndValue = value
    }

    private fun adjustDndDistance(delta: Int) {
        val current = DndAvoidance.distance(prefs)
        val next = (current + delta).coerceIn(0, DndAvoidance.MAX_DISTANCE)
        if (next == current) return
        prefs.edit().putInt(DndAvoidance.DISTANCE, next).apply()
        refresh()
        applyNow()
    }

    private fun resetPosition() {
        prefs.edit().putString("duo_side", "right").putInt("duo_scale_v3_pct", 100)
            .putInt("duo_h_offset", 0).putInt("duo_v_offset_v2", 0)
            .remove(DndAvoidance.ENABLED).remove(DndAvoidance.DISTANCE).apply()
        refresh()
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

    private fun controlRow(title:String, key:String, defaultValue:Int, minus:()->Unit, plus:()->Unit):Pair<LinearLayout,TextView>{
        val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;setPadding(dp(16),dp(8),dp(12),dp(8));minimumHeight=dp(62)}
        row.addView(TextView(this).apply{text=title;textSize=16f;setTextColor(primary)},LinearLayout.LayoutParams(0,-2,1f))
        row.addView(roundControl("−", minus),LinearLayout.LayoutParams(dp(38),dp(38)))
        val value=TextView(this).apply{textSize=15f;setTextColor(secondary);gravity=Gravity.CENTER;text="0";setOnClickListener {
            prefs.edit().putInt(key, defaultValue).apply()
            refresh(); applyNow()
        }}
        row.addView(value,LinearLayout.LayoutParams(dp(72),dp(42)))
        row.addView(roundControl("+", plus),LinearLayout.LayoutParams(dp(38),dp(38)))
        return Pair(row,value)
    }

    private fun roundControl(symbol:String, action:()->Unit): TextView {
        val handler=Handler(Looper.getMainLooper())
        var repeated=false
        lateinit var repeater:Runnable
        repeater=Runnable { repeated=true; action(); handler.postDelayed(repeater,80) }
        return TextView(this).apply {
            text=symbol; textSize=21f; gravity=Gravity.CENTER; setTextColor(primary)
            typeface=Typeface.create("sans-serif",Typeface.NORMAL)
            background=GradientDrawable().apply { shape=GradientDrawable.OVAL; setColor(controlFill) }
            isClickable=true
            setOnTouchListener { v,event ->
                when(event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> { repeated=false; v.isPressed=true; handler.postDelayed(repeater,420); true }
                    MotionEvent.ACTION_UP -> { handler.removeCallbacks(repeater); v.isPressed=false; if(!repeated) v.performClick(); true }
                    MotionEvent.ACTION_CANCEL -> { handler.removeCallbacks(repeater); v.isPressed=false; true }
                    else -> true
                }
            }
            setOnClickListener { action() }
        }
    }

    private fun adjustSize(delta:Int){val n=(prefs.getInt("duo_scale_v3_pct",100)+delta).coerceIn(50,250);prefs.edit().putInt("duo_scale_v3_pct",n).apply();refresh();applyNow()}
    private fun adjust(key:String,delta:Int){
        // Do not impose an arbitrary ±100 UI limit. The overlay service clamps the
        // rendered position to the current physical display bounds.
        val current=prefs.getInt(key,0)
        val n=(current+delta).coerceIn(-10000,10000)
        prefs.edit().putInt(key,n).apply()
        refresh()
        applyNow()
    }
    private fun refresh() {
        val percent = java.text.NumberFormat.getPercentInstance(resources.configuration.locales[0])
        sizeValue?.text = percent.format(prefs.getInt("duo_scale_v3_pct", 100) / 100.0)
        hValue?.text = signed(prefs.getInt("duo_h_offset", 0))
        vValue?.text = signed(prefs.getInt("duo_v_offset_v2", 0))
        dndSwitch.isOn = DndAvoidance.isEnabled(prefs)
        dndValue.text = String.format(resources.configuration.locales[0], "%d", DndAvoidance.distance(prefs))
        positionSegments.selection = selectedSide()
    }
    private fun signed(v:Int)=String.format(resources.configuration.locales[0], if (v > 0) "%+d" else "%d", v)
    private fun applyNow(){if(prefs.getBoolean("duo_enabled",true)&&Settings.canDrawOverlays(this)){ContextCompat.startForegroundService(this,Intent(this,StatusBarService::class.java))}}
    private fun sep()=View(this).apply{setBackgroundColor(separator);layoutParams=LinearLayout.LayoutParams(-1,1).apply{marginStart=dp(16)}}
}
