package com.ehsaan.play.utils

import android.util.Log
import android.view.SoundEffectConstants
import android.view.View

enum class Sfx {
    CLICK,
    NAV,
    BACK,
    OPEN,
    CONFIRM,
    SELECT,
    REFRESH,
    SLIDER_TICK,
    TOGGLE_ON,
    TOGGLE_OFF
}

object SpectraSounds {
    @Volatile
    var enabled: Boolean = true

    fun play(sfx: Sfx, view: View? = null) {
        if (!enabled) return
        view?.playSoundEffect(SoundEffectConstants.CLICK)
    }
}

object SpectraLog {
    fun w(tag: String, msg: String, t: Throwable? = null) {
        Log.w(tag, msg, t)
    }
}
