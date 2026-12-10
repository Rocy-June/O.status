package com.catch7ng.ostatus

import android.app.Dialog
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDialogFragment

class IndicatorColourInfoDialog : AppCompatDialogFragment() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.indicator_colour)
            .setMessage(R.string.shizuku_explanation)
            .setPositiveButton(android.R.string.ok, null)
            .create()

    override fun onStart() {
        super.onStart()
        val alert = requireDialog() as AlertDialog
        alert.window?.decorView?.let(GeistTypography::apply)
        alert.findViewById<TextView>(android.R.id.message)?.let { message ->
            alert.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(message.textColors)
        }
    }
}
