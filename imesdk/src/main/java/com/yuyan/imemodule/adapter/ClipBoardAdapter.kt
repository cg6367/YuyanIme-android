package com.yuyan.imemodule.adapter

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.emoji2.widget.EmojiTextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.yuyan.imemodule.R
import com.yuyan.imemodule.data.theme.ThemeManager
import com.yuyan.imemodule.data.theme.ThemeManager.activeTheme
import com.yuyan.imemodule.database.entry.Clipboard
import com.yuyan.imemodule.prefs.behavior.ClipboardLayoutMode
import com.yuyan.imemodule.singleton.EnvironmentSingleton.Companion.instance
import com.yuyan.imemodule.utils.DevicesUtils.dip2px
import splitties.views.dsl.core.margin

/**
 * 剪切板界面适配器
 */
class ClipBoardAdapter(
    context: Context,
    private val items: List<Clipboard>,
    private val selected: Set<String>,
    private val isHistory: Boolean,
    private val clipboardLayoutCompact: ClipboardLayoutMode
) :
    RecyclerView.Adapter<ClipBoardAdapter.SymbolHolder>() {
    private val mContext = context
    private val textColor = activeTheme.keyTextColor

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SymbolHolder {
        val mContainer = RelativeLayout(mContext)
        mContainer.gravity = Gravity.CENTER_VERTICAL
        val marginValue = dip2px(3)
        when (clipboardLayoutCompact){
            ClipboardLayoutMode.ListView -> {
                mContainer.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    setMargins(marginValue*2, marginValue, marginValue*2, marginValue)
                }
            }
            else -> {
                mContainer.layoutParams = GridLayoutManager.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    setMargins(marginValue, marginValue, marginValue, marginValue)
                }
            }
        }
        mContainer.background = GradientDrawable().apply {
            setColor(activeTheme.keyBackgroundColor)
            setShape(GradientDrawable.RECTANGLE)
            cornerRadius = if (isHistory) dip2px(12).toFloat() else ThemeManager.prefs.keyRadius.getValue().toFloat()
        }
        val viewContext = EmojiTextView(mContext).apply {
            id = R.id.clipboard_adapter_content
            maxLines = 3
            ellipsize = TextUtils.TruncateAt.END
            gravity = if (isHistory) Gravity.START or Gravity.CENTER_VERTICAL else Gravity.CENTER
            if (isHistory) {
                minimumHeight = dip2px(48)
                val horizontal = if (clipboardLayoutCompact == ClipboardLayoutMode.FlexboxView) dip2px(5) else dip2px(10)
                setPadding(horizontal, dip2px(6), horizontal, dip2px(6))
            }
            layoutParams = RelativeLayout.LayoutParams(RelativeLayout.LayoutParams.MATCH_PARENT, RelativeLayout.LayoutParams.WRAP_CONTENT).apply {
                margin = marginValue
                addRule(RelativeLayout.CENTER_IN_PARENT, RelativeLayout.TRUE)
            }
        }
        mContainer.addView(viewContext)
        return SymbolHolder(mContainer)
    }

    override fun onBindViewHolder(holder: SymbolHolder, position: Int) {
        val data = items[position]
        val checked = data.content in selected
        holder.card.isSelected = checked
        holder.card.isActivated = checked
        holder.textView.text = if (isHistory) data.content else data.content.replace("\n", "\\n")
        holder.textView.setTextColor(if (checked) activeTheme.accentKeyTextColor else textColor)
        (holder.card.background as GradientDrawable).setColor(
            if (checked) activeTheme.accentKeyBackgroundColor else activeTheme.keyBackgroundColor
        )
    }

    override fun getItemCount(): Int {
        return items.size
    }

    inner class SymbolHolder(view: RelativeLayout) : RecyclerView.ViewHolder(view) {
        val card = view
        val textView: TextView = view.findViewById(R.id.clipboard_adapter_content)
        init {
            textView.setTextColor(textColor)
            textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, if (isHistory) (instance.candidateTextSize * 0.72f).coerceIn(15f, 21f) else instance.candidateTextSize)
        }
    }
}
