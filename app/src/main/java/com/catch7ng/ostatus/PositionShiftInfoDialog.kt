package com.catch7ng.ostatus

import android.app.Dialog
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDialogFragment

class PositionShiftInfoDialog : AppCompatDialogFragment() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.position_offset_help)
            .setMessage(R.string.position_offset_explanation)
            .setPositiveButton(android.R.string.ok, null)
            .create()

    override fun onStart() {
        super.onStart()
        (requireDialog() as AlertDialog).applySettingsStyle()
    }
}
