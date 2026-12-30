package com.smartalarm.app.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View

object HapticsHelper {
    fun tick(view: View?, enabled: Boolean) {
        if (!enabled || view == null) return
        view.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                HapticFeedbackConstants.TEXT_HANDLE_MOVE
            } else {
                HapticFeedbackConstants.VIRTUAL_KEY
            }
        )
    }

    fun click(view: View?, enabled: Boolean) {
        if (!enabled || view == null) return
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    fun confirm(view: View?, enabled: Boolean) {
        if (!enabled || view == null) return
        view.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.LONG_PRESS
            }
        )
    }

    fun reject(view: View?, enabled: Boolean) {
        if (!enabled || view == null) return
        view.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.REJECT
            } else {
                HapticFeedbackConstants.LONG_PRESS
            }
        )
    }
}
