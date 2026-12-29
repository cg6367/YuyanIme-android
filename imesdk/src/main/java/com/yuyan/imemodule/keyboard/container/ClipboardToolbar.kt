package com.yuyan.imemodule.keyboard.container

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import com.yuyan.imemodule.R
import com.yuyan.imemodule.data.theme.ThemeManager.activeTheme
import com.yuyan.imemodule.manager.PrivacyManager
import com.yuyan.imemodule.prefs.AppPrefs
import splitties.dimensions.dp

/** 常规模式切换分组和记录开关，长按后在同一行显示批量操作。 */
@SuppressLint("ViewConstructor", "UseSwitchCompatOrMaterialCode")
class ClipboardToolbar(context: Context) : LinearLayout(context) {
    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(4), dp(3), dp(4), dp(3))
    }

    private fun label(title: String, active: Boolean = false, action: (() -> Unit)? = null) {
        val chip = TextView(context).apply {
            text = title
            textSize = 14f
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            isSelected = active
            setTextColor(if (active) activeTheme.accentKeyTextColor else activeTheme.keyTextColor)
            if (active) {
                typeface = Typeface.DEFAULT_BOLD
                background = GradientDrawable().apply {
                    cornerRadius = dp(18f)
                    setColor(activeTheme.accentKeyBackgroundColor)
                }
            }
            if (action != null) setOnClickListener { action() }
        }
        addView(chip, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
    }

    fun browse(pinned: Boolean, recentCount: Int, pinnedCount: Int, switchTab: (Boolean) -> Unit) {
        removeAllViews()
        label(context.getString(R.string.clipboard_recent) + "  " + recentCount, !pinned) { switchTab(false) }
        label(context.getString(R.string.clipboard_pinned) + "  " + pinnedCount, pinned) { switchTab(true) }
        val pref = AppPrefs.getInstance().clipboard.clipboardListening
        val toggle = Switch(context).apply {
            text = context.getString(R.string.clipboard_record)
            setTextColor(activeTheme.keyTextColor)
            textSize = 13f
            gravity = Gravity.CENTER_VERTICAL or Gravity.END
            switchPadding = dp(4)
            isEnabled = !PrivacyManager.isIncognito()
            isChecked = isEnabled && pref.getValue()
            setOnCheckedChangeListener { _, checked -> pref.setValue(checked) }
        }
        addView(toggle, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT).apply {
            marginStart = dp(10)
            marginEnd = dp(6)
        })
    }

    fun edit(count: Int, pinned: Boolean, pin: () -> Unit, delete: () -> Unit, cancel: () -> Unit) {
        removeAllViews()
        label(context.getString(R.string.clipboard_selection, count))
        label(context.getString(if (pinned) R.string.clipboard_unpin else R.string.clipboard_pin), true, pin)
        label(context.getString(R.string.clipboard_delete), action = delete)
        label(context.getString(R.string.cancel), action = cancel)
    }
}
