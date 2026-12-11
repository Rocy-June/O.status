package com.catch7ng.ostatus

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.*
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import rikka.shizuku.Shizuku

class MainActivity : AppCompatActivity() {
    private val prefs by lazy { getSharedPreferences("settings", MODE_PRIVATE) }
    private val d by lazy { resources.displayMetrics.density }
    private var overlayValue: TextView? = null
    private var phoneValue: TextView? = null
    private var dndValue: TextView? = null
    private var shizukuValue: TextView? = null
    private var colorValue: TextView? = null

    private val dark get() = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    private val cardColor get() = if (dark) Color.rgb(28,28,30) else Color.WHITE
    private val primary get() = if (dark) Color.WHITE else Color.BLACK
    private val secondary get() = if (dark) Color.rgb(142,142,147) else Color.rgb(99,99,102)
    private val separator get() = if (dark) Color.rgb(56,56,58) else Color.rgb(229,229,234)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        AutoColour.reading.observe(this) { refreshAppearanceSummary() }
    }

    override fun onResume() {
        super.onResume()
        refreshAppearanceSummary()
        refreshPermissionStates()
        ensureOverlayStartedIfEnabled()
    }

    private fun ensureOverlayStartedIfEnabled() {
        // The main switch defaults to ON. If the user returns after granting
        // overlay permission, start the service immediately instead of
        // requiring an OFF -> ON toggle.
        if (!prefs.getBoolean("duo_enabled", true)) return
        if (!Settings.canDrawOverlays(this)) return
        BootPrefs.setEnabled(this, true)
        ContextCompat.startForegroundService(this, Intent(this, StatusBarService::class.java))
    }

    private fun buildUi() {
        val scroll = ScrollView(this).apply {
            setBackgroundResource(R.color.page_background)
            isFillViewport = true
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(46), dp(20), dp(28))
        }

        content.addView(TextView(this).apply {
            text = getString(R.string.app_name)
            textSize = 34f
            setTextColor(primary)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setPadding(dp(2), 0, 0, dp(4))
        })
        sectionTitle(content, getString(R.string.section_status_bar))
        val mainCard = card()
        val onRow = row(getString(R.string.status_bar))
        onRow.addToggle(prefs.getBoolean("duo_enabled", true)) { requested ->
            if (requested && !Settings.canDrawOverlays(this@MainActivity)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                false
            } else {
                prefs.edit().putBoolean("duo_enabled", requested).apply()
                BootPrefs.setEnabled(this@MainActivity, requested)
                refreshAppearanceSummary()
                if (requested) ContextCompat.startForegroundService(this@MainActivity, Intent(this@MainActivity, StatusBarService::class.java))
                else stopService(Intent(this@MainActivity, StatusBarService::class.java))
                true
            }
        }
        mainCard.addView(onRow)
        content.addView(mainCard)

        sectionTitle(content, getString(R.string.section_appearance))
        val appearance = card()
        colorValue = valueLabel("").apply { setPadding(0, 0, 0, 0); textSize = 13f }
        val appearanceRow = row(getString(R.string.indicator_appearance), colorValue)
        appearanceRow.addView(ForwardChevronView(this), LinearLayout.LayoutParams(dp(18), dp(32)))
        appearanceRow.setOnClickListener { startActivity(Intent(this, AppearanceActivity::class.java)) }
        appearance.addView(appearanceRow)
        content.addView(appearance)

        sectionTitle(content, getString(R.string.section_permissions))
        val permissions = card()
        val overlayRow = permissionRow(getString(R.string.display_over_apps)) { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) }
        overlayValue = overlayRow.second; permissions.addView(overlayRow.first)
        permissions.addView(separatorView())
        val phoneRow = permissionRow(getString(R.string.phone_status)) { ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.READ_PHONE_STATE), 10) }
        phoneValue = phoneRow.second; permissions.addView(phoneRow.first)
        permissions.addView(separatorView())
        val dndRow = permissionRow(getString(R.string.do_not_disturb_access)) { startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }
        dndValue = dndRow.second; permissions.addView(dndRow.first)
        permissions.addView(separatorView())
        val shizukuRow = permissionRow(getString(R.string.shizuku)) { handleShizukuClick() }
        shizukuValue = shizukuRow.second; permissions.addView(shizukuRow.first)
        content.addView(permissions)

        sectionTitle(content, getString(R.string.section_options))
        val options = card()
        val detailsRow = row(getString(R.string.details))
        detailsRow.addView(ForwardChevronView(this), LinearLayout.LayoutParams(dp(18), dp(32)))
        detailsRow.setOnClickListener { startActivity(Intent(this, DetailsActivity::class.java)) }
        options.addView(detailsRow)
        options.addView(separatorView())
        val languageRow = row(getString(R.string.language))
        languageRow.addView(ForwardChevronView(this), LinearLayout.LayoutParams(dp(18), dp(32)))
        languageRow.setOnClickListener { startActivity(Intent(this, LanguageActivity::class.java)) }
        options.addView(languageRow)
        content.addView(options)

        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(0, dp(22), 0, dp(8))
        }
        fun footerText(value: String, clickable: Boolean = false) = TextView(this).apply {
            text = value
            textSize = 11.5f
            setTextColor(secondary)
            gravity = Gravity.CENTER
            if (clickable) {
                setOnClickListener {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/CATCHINGL")))
                }
            }
        }
        val footerMain = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        footerMain.addView(footerText(getString(R.string.version_label, displayVersion())))
        footerMain.addView(footerText("  ·  "))
        footerMain.addView(footerText(getString(R.string.github), true))
        footerMain.addView(footerText("  ·  "))
        footerMain.addView(footerText(getString(R.string.copyright_notice)))
        footer.addView(footerMain)
        content.addView(footer)

        scroll.addView(content)
        scroll.viewTreeObserver.addOnGlobalLayoutListener {
            val child = scroll.getChildAt(0)
            val fits = child != null && child.height <= scroll.height
            scroll.setOnTouchListener(if (fits) View.OnTouchListener { _, _ -> true } else null)
        }
        GeistTypography.apply(scroll)
        setContentView(scroll)
        refreshPermissionStates()
    }

    private fun refreshAppearanceSummary() {
        colorValue?.text = AppearanceSettings.load(this).summary(this, AutoColour.reading.value)
    }

    private fun refreshPermissionStates() {
        overlayValue?.let { setPermission(it, Settings.canDrawOverlays(this)) }
        phoneValue?.let { setPermission(it, ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) }
        dndValue?.let { setPermission(it, getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted) }
        shizukuValue?.let {
            it.text = ShizukuAppearanceManager.status(this)
            it.setTextColor(if (ShizukuAppearanceManager.isAuthorized()) secondary else primary)
        }
    }

    private fun handleShizukuClick() {
        when {
            !ShizukuAppearanceManager.isInstalled(this) -> {
                val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=moe.shizuku.privileged.api"))
                try { startActivity(market) } catch (_: Exception) {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api")))
                }
            }
            !ShizukuAppearanceManager.isRunning() -> packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")?.let(::startActivity)
            !ShizukuAppearanceManager.isAuthorized() -> Shizuku.requestPermission(1001)
            else -> packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")?.let(::startActivity)
        }
    }

    private fun setPermission(v: TextView, granted: Boolean) {
        v.text = if (granted) getString(R.string.allowed) else getString(R.string.permission_required)
        v.setTextColor(if (granted) secondary else primary)
    }

    private fun displayVersion(): String {
        val raw = packageManager.getPackageInfo(packageName, 0).versionName ?: "2.0.0"
        return raw
    }

    private fun sectionTitle(parent: LinearLayout, title: String) {
        parent.addView(TextView(this).apply {
            text = title; textSize = 12f; setTextColor(secondary)
            setPadding(dp(16), dp(18), 0, dp(6))
        })
    }

    private fun card() = SettingsCard(this, cardColor)

    private fun row(title: String, subtitle: TextView? = null) = SettingsRow(this, title, primary, subtitle)

    private fun permissionRow(title: String, click: () -> Unit): Pair<LinearLayout, TextView> {
        val r = row(title)
        val v = valueLabel("")
        r.addView(v); r.setOnClickListener { click() }
        return Pair(r, v)
    }

    private fun valueLabel(value: String) = TextView(this).apply {
        text = value; textSize = 15f; setTextColor(secondary); gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(10), 0, 0, 0)
    }

    private fun separatorView() = View(this).apply {
        setBackgroundColor(separator)
        layoutParams = LinearLayout.LayoutParams(-1, 1).apply { marginStart = dp(16) }
    }

    private fun dp(v: Int) = (v * d + 0.5f).toInt()

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults); refreshPermissionStates()
    }
}
