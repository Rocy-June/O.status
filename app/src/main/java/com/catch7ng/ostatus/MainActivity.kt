package com.catch7ng.ostatus

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.core.content.ContextCompat
import rikka.shizuku.Shizuku

class MainActivity : SettingsPageActivity() {
    override val pageTitle = R.string.app_name
    override val showBackButton = false
    private val prefs by lazy { getSharedPreferences("settings", MODE_PRIVATE) }
    private lateinit var permissions: PermissionRows
    private var colorValue: TextView? = null
    private val shizukuReceived = Shizuku.OnBinderReceivedListener { runOnUiThread(::refreshPermissionStates) }
    private val shizukuDied = Shizuku.OnBinderDeadListener { runOnUiThread(::refreshPermissionStates) }
    private val shizukuAuthorized = Shizuku.OnRequestPermissionResultListener { _, _ -> runOnUiThread(::refreshPermissionStates) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AutoColour.reading.observe(this) { refreshAppearanceSummary() }
    }

    override fun onStart() {
        super.onStart()
        Shizuku.addBinderReceivedListener(shizukuReceived)
        Shizuku.addBinderDeadListener(shizukuDied)
        Shizuku.addRequestPermissionResultListener(shizukuAuthorized)
    }

    override fun onStop() {
        Shizuku.removeBinderReceivedListener(shizukuReceived)
        Shizuku.removeBinderDeadListener(shizukuDied)
        Shizuku.removeRequestPermissionResultListener(shizukuAuthorized)
        super.onStop()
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

    override fun addSettings(content: LinearLayout) {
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

        sectionTitle(content, getString(R.string.section_permissions))
        permissions = PermissionRows(this, grantedOnly = false)
        permissions.card.addView(navigationRow(R.string.allowed_permissions, AllowedPermissionsActivity::class.java))
        content.addView(permissions.card)

        sectionTitle(content, getString(R.string.section_appearance))
        val appearance = card()
        colorValue = valueLabel("").apply { setPadding(0, 0, 0, 0); textSize = 13f }
        val appearanceRow = row(getString(R.string.indicator_appearance), colorValue)
        appearanceRow.addView(ForwardChevronView(this), LinearLayout.LayoutParams(dp(18), dp(32)))
        appearanceRow.setOnClickListener { startActivity(Intent(this, AppearanceActivity::class.java)) }
        appearance.addView(appearanceRow)
        content.addView(appearance)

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
        refreshAppearanceSummary()

        refreshPermissionStates()
    }

    private fun refreshAppearanceSummary() {
        colorValue?.text = AppearanceSettings.load(this).summary(this, AutoColour.reading.value)
    }

    private fun refreshPermissionStates() {
        if (::permissions.isInitialized) permissions.refresh()
    }

    private fun navigationRow(label: Int, screen: Class<*>, subtitle: TextView? = null) =
        row(getString(label), subtitle).apply {
            addView(ForwardChevronView(this@MainActivity), LinearLayout.LayoutParams(dp(18), dp(32)))
            setOnClickListener { startActivity(Intent(this@MainActivity, screen)) }
            isFocusable = true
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

    private fun valueLabel(value: String) = TextView(this).apply {
        text = value; textSize = 15f; setTextColor(secondary); gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(10), 0, 0, 0)
    }

    private fun separatorView() = View(this).apply {
        setBackgroundColor(separator)
        layoutParams = LinearLayout.LayoutParams(-1, 1).apply { marginStart = dp(16) }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults); refreshPermissionStates()
    }
}
