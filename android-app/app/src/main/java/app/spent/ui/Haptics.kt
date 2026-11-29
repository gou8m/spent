package app.spent.ui

import android.view.HapticFeedbackConstants
import android.view.View

/** Subtle haptic feedback for key actions. Uses the system haptic setting (off if the person turned touch feedback off). */
object Haptics {
    /** A light tick for taps on the add button and tabs. */
    fun tap(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    /** A soft confirmation after something was saved. */
    fun success(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
    }

    /** A short rejection when something could not be saved. */
    fun error(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.REJECT)
    }
}
