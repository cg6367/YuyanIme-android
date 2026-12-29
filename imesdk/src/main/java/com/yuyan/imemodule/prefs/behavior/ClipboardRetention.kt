package com.yuyan.imemodule.prefs.behavior

import androidx.annotation.StringRes
import com.yuyan.imemodule.R
import com.yuyan.imemodule.view.preference.ManagedPreference

enum class ClipboardRetention(minutes: Int, @get:StringRes val label: Int) {
    FiveMinutes(5, R.string.clipboard_five_minutes),
    FifteenMinutes(15, R.string.clipboard_fifteen_minutes),
    OneHour(60, R.string.clipboard_one_hour),
    SixHours(360, R.string.clipboard_six_hours),
    OneDay(1440, R.string.clipboard_one_day),
    Never(0, R.string.clipboard_never);

    val durationMillis = minutes * 60_000L

    fun cutoff(now: Long): Long = if (this == Never) Long.MIN_VALUE else now - durationMillis

    companion object : ManagedPreference.StringLikeCodec<ClipboardRetention> {
        override fun decode(raw: String) = entries.find { it.name == raw }
    }
}
