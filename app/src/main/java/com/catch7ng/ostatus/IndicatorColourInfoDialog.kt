package com.catch7ng.ostatus

import android.app.Dialog
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDialogFragment

class IndicatorColourInfoDialog : AppCompatDialogFragment() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.auto_theme)
            .setMessage(R.string.shizuku_explanation)
            .setPositiveButton(android.R.string.ok, null)
            .create()

    override fun onStart() {
        super.onStart()
        (requireDialog() as AlertDialog).applySettingsStyle()
    }
}

// Use the dialog theme for contrast in both day and night mode.
internal fun AlertDialog.applySettingsStyle() {
    window?.decorView?.let(GeistTypography::apply)
    val attrs = context.obtainStyledAttributes(intArrayOf(android.R.attr.textColorPrimary))
    val colour = try { attrs.getColorStateList(0) } finally { attrs.recycle() }
    if (colour != null) {
        for (which in listOf(AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_NEUTRAL)) {
            getButton(which)?.setTextColor(colour)
        }
    }
}
