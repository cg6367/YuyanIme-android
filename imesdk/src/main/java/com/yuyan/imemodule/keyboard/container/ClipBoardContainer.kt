package com.yuyan.imemodule.keyboard.container

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Paint
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.yuyan.imemodule.R
import com.yuyan.imemodule.adapter.ClipBoardAdapter
import com.yuyan.imemodule.data.theme.ThemeManager.activeTheme
import com.yuyan.imemodule.manager.PrivacyManager
import com.yuyan.imemodule.service.ClipboardHelper
import com.yuyan.imemodule.database.entry.Clipboard
import com.yuyan.imemodule.libs.recyclerview.SwipeMenu
import com.yuyan.imemodule.libs.recyclerview.SwipeMenuBridge
import com.yuyan.imemodule.libs.recyclerview.SwipeMenuItem
import com.yuyan.imemodule.libs.recyclerview.SwipeRecyclerView
import com.yuyan.imemodule.prefs.AppPrefs
import com.yuyan.imemodule.prefs.behavior.ClipboardLayoutMode
import com.yuyan.imemodule.prefs.behavior.PopupMenuMode
import com.yuyan.imemodule.prefs.behavior.SkbMenuMode
import com.yuyan.imemodule.keyboard.KeyboardManager
import com.yuyan.imemodule.manager.layout.CustomGridLayoutManager
import com.yuyan.imemodule.singleton.EnvironmentSingleton.Companion.instance
import com.yuyan.inputmethod.PhraseStore
import splitties.dimensions.dp
import kotlin.math.ceil

/**
 * 剪贴板与常用语共用的面板。多选状态按内容主键保存，不依赖列表下标。
 */
@SuppressLint("ViewConstructor")
class ClipBoardContainer(context: Context) : BaseContainer(context) {
    private val mPaint : Paint = Paint() // 测量字符串长度
    private val mRVSymbolsView: SwipeRecyclerView = SwipeRecyclerView(context)
    private val toolbar = ClipboardToolbar(context)
    private val empty = TextView(context).apply {
        gravity = Gravity.CENTER
        setTextColor(activeTheme.keyTextColor)
        textSize = 15f
        setLineSpacing(dp(5f), 1f)
        setPadding(dp(8), 0, dp(8), 0)
    }
    private var itemMode: SkbMenuMode? = null
    private var locked = false
    private var pinned = false
    private val selected = mutableSetOf<String>()

    init {
        mPaint.textSize = dp(22f)
        mRVSymbolsView.itemAnimator = null
        mRVSymbolsView.setHasFixedSize(true)
        val body = FrameLayout(context).apply {
            addView(mRVSymbolsView)
            addView(empty)
        }
        addView(LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(toolbar, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(42)))
            addView(body, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
        }, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (changedView === this && visibility == GONE) releaseHistory()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        releaseHistory()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (visibility == VISIBLE && itemMode == SkbMenuMode.ClipBoard && mRVSymbolsView.adapter == null) {
            showClipBoardView(SkbMenuMode.ClipBoard, resetLock = false)
        }
    }

    private fun releaseHistory() {
        selected.clear()
        // KeyboardManager 会缓存整个键盘，离开时不在适配器和监听器中保留剪贴板文本。
        if (itemMode == SkbMenuMode.ClipBoard) {
            mRVSymbolsView.adapter = null
            mRVSymbolsView.setOnItemClickListener { _, _ -> }
            mRVSymbolsView.setOnItemLongClickListener { _, _ -> }
            mRVSymbolsView.setOnItemMenuClickListener { _, _ -> }
            mRVSymbolsView.setSwipeMenuCreator { _, _, _ -> }
            toolbar.removeAllViews()
        }
    }

    private fun updateToolbar(recentCount: Int, pinnedCount: Int) {
        if (selected.isEmpty()) {
            toolbar.browse(pinned, recentCount, pinnedCount) { showPinned ->
                if (pinned != showPinned) {
                    pinned = showPinned
                    showClipBoardView(SkbMenuMode.ClipBoard, resetLock = false)
                }
            }
        } else {
            toolbar.edit(selected.size, pinned,
                pin = { ClipboardHelper.setPinned(selected.toList(), !pinned) },
                delete = { ClipboardHelper.delete(selected.toList()) },
                cancel = {
                    selected.clear()
                    updateToolbar(recentCount, pinnedCount)
                    mRVSymbolsView.adapter?.notifyDataSetChanged()
                })
        }
    }

    fun showClipBoardView(item: SkbMenuMode, resetLock: Boolean) {
        if (resetLock || itemMode != item) {
            locked = false
            pinned = false
            selected.clear()
        }
        itemMode = item
        val isHistory = item == SkbMenuMode.ClipBoard
        toolbar.visibility = if (isHistory) VISIBLE else GONE
        val history = if (isHistory) ClipboardHelper.history() else emptyList()
        val pinnedCount = history.count { it.isKeep == 1 }
        val recentCount = history.size - pinnedCount
        if (resetLock && recentCount == 0 && pinnedCount > 0) pinned = true
        val copyContents = if (isHistory) {
            history.filter { (it.isKeep == 1) == pinned }.toMutableList()
        } else {
            PhraseStore.list().map { line -> Clipboard(line.content) }.toMutableList()
        }
        if (isHistory) {
            selected.retainAll(copyContents.map { it.content }.toSet())
            updateToolbar(recentCount, pinnedCount)
        }
        val prefs = AppPrefs.getInstance().clipboard
        val layoutPref = prefs.clipboardLayoutCompact
        val layout = if (!isHistory && !layoutPref.sharedPreferences.contains(layoutPref.key)) {
            ClipboardLayoutMode.ListView
        } else layoutPref.getValue()
        val manager = when (layout) {
            ClipboardLayoutMode.ListView -> LinearLayoutManager(context)
            ClipboardLayoutMode.GridView -> CustomGridLayoutManager(context, 2)
            ClipboardLayoutMode.FlexboxView -> {
                calculateColumn(copyContents)
                CustomGridLayoutManager(context, 6).apply {
                    spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                        override fun getSpanSize(i: Int) = mHashMapSymbols[i] ?: 1
                    }
                }
            }
        }
        mRVSymbolsView.adapter = null
        mRVSymbolsView.layoutManager = manager
        empty.visibility = if (copyContents.isEmpty()) VISIBLE else GONE
        empty.setText(when {
            !isHistory -> R.string.clipboard_empty_ltip
            PrivacyManager.isIncognito() -> R.string.clipboard_incognito
            pinned -> R.string.clipboard_pinned_empty
            !prefs.clipboardListening.getValue() -> R.string.clipboard_paused
            else -> R.string.clipboard_recent_empty
        })

        fun toggleSelection(content: String) {
            if (!selected.add(content)) selected.remove(content)
            updateToolbar(recentCount, pinnedCount)
            mRVSymbolsView.adapter?.notifyDataSetChanged()
        }

        mRVSymbolsView.setOnItemClickListener { _, position ->
            val entry = copyContents.getOrNull(position) ?: return@setOnItemClickListener
            if (isHistory && entry.isKeep == 0 && entry.time <= prefs.retention.getValue().cutoff(System.currentTimeMillis())) {
                ClipboardHelper.refresh()
            } else if (selected.isNotEmpty()) {
                toggleSelection(entry.content)
            } else {
                if (isHistory) inputView.pasteClipboard(entry.content)
                else inputView.responseLongKeyEvent(Pair(PopupMenuMode.Text, entry.content))
                if (!locked) KeyboardManager.instance.switchKeyboard()
            }
        }
        mRVSymbolsView.setOnItemLongClickListener { _, position ->
            val entry = copyContents.getOrNull(position) ?: return@setOnItemLongClickListener
            if (isHistory) toggleSelection(entry.content)
            else inputView.onSettingsMenuClick(SkbMenuMode.AddPhrases, PhraseStore.list().firstOrNull { it.content == entry.content })
        }
        mRVSymbolsView.setSwipeMenuCreator { _: SwipeMenu, rightMenu: SwipeMenu, _: Int ->
            val topItem = SwipeMenuItem(mContext).apply {
                setImage(when {
                    !isHistory -> R.drawable.ic_menu_edit
                    pinned -> R.drawable.ic_baseline_untop_circle_32
                    else -> R.drawable.ic_baseline_top_circle_32
                })
                image.setTint(activeTheme.keyTextColor)
            }
            rightMenu.addMenuItem(topItem)
            rightMenu.addMenuItem(SwipeMenuItem(mContext).apply {
                setImage(R.drawable.ic_menu_delete)
                image.setTint(activeTheme.keyTextColor)
            })
        }
        mRVSymbolsView.setOnItemMenuClickListener { menu: SwipeMenuBridge, position: Int ->
            menu.closeMenu()
            val content = copyContents.getOrNull(position)?.content ?: return@setOnItemMenuClickListener
            if (isHistory) {
                if (menu.position == 0) ClipboardHelper.setPinned(listOf(content), !pinned)
                else ClipboardHelper.delete(listOf(content))
            } else if (menu.position == 0) {
                inputView.onSettingsMenuClick(SkbMenuMode.AddPhrases, PhraseStore.list().firstOrNull { it.content == content })
            } else {
                PhraseStore.remove(content)
                showClipBoardView(SkbMenuMode.Phrases, resetLock = false)
            }
        }
        mRVSymbolsView.adapter = ClipBoardAdapter(context, copyContents, selected, isHistory, layout)
    }

    private val mHashMapSymbols = HashMap<Int, Int>() //候选词索引列数对应表
    private fun calculateColumn(data : MutableList<Clipboard>) {
        mHashMapSymbols.clear()
        val itemWidth = instance.skbWidth/6 - dp(10)
        var mCurrentColumn = 0
        val contents = data.map { it.content }
        contents.forEachIndexed { position, candidate ->
            var count = getSymbolsCount(candidate, itemWidth)
            var nextCount = 0
            if (contents.size > position + 1) {
                val nextCandidate = contents[position + 1]
                nextCount = getSymbolsCount(nextCandidate, itemWidth)
            }
            mCurrentColumn = if (mCurrentColumn + count + nextCount > 6) {
                count = 6 - mCurrentColumn
                0
            } else  (mCurrentColumn + count) % 6
            mHashMapSymbols[position] = count
        }
    }

    private fun getSymbolsCount(data: String, itemWidth:Int): Int {
        return if (!TextUtils.isEmpty(data)) ceil(mPaint.measureText(data).div(itemWidth.coerceAtLeast(1))).toInt().coerceIn(1, 6) else 1
    }
    fun getMenuMode():SkbMenuMode? {
       return itemMode
    }

    fun isLocked(): Boolean = locked
    fun toggleLock() {
        locked = !locked
    }
}
