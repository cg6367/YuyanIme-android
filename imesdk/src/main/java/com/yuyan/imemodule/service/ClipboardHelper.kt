package com.yuyan.imemodule.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ClipDescription
import android.content.ClipboardManager.OnPrimaryClipChangedListener
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.Keep
import com.yuyan.imemodule.application.Launcher
import com.yuyan.imemodule.database.DataBaseKT
import com.yuyan.imemodule.database.entry.Clipboard
import com.yuyan.imemodule.manager.PrivacyManager
import com.yuyan.imemodule.prefs.AppPrefs
import com.yuyan.imemodule.prefs.behavior.ClipboardRetention
import com.yuyan.imemodule.utils.clipboardManager
import com.yuyan.imemodule.view.preference.ManagedPreference

/** 管理输入法本地历史。任何清理操作都不改写 Android 系统剪贴板。 */
object ClipboardHelper : OnPrimaryClipChangedListener {
    private val prefs get() = AppPrefs.getInstance().clipboard
    private val dao get() = DataBaseKT.instance.clipboardDao()
    private val context get() = Launcher.instance.context
    private val handler = Handler(Looper.getMainLooper())
    private val cleanup = Runnable { refresh() }
    private val alarm by lazy { context.getSystemService(AlarmManager::class.java) }
    private val alarmIntent by lazy {
        PendingIntent.getBroadcast(context, 0, Intent(context, ClipboardExpiryReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    // 保持强引用，ManagedPreference 只持有弱引用。
    @Keep
    private val preferenceListener = ManagedPreference.OnChangeListener<Any> { _, _ -> refresh() }

    /** true 表示刚刚复制了可用于粘贴提示的新内容。 */
    var onHistoryChanged: ((Boolean) -> Unit)? = null

    fun init() {
        context.clipboardManager.addPrimaryClipChangedListener(this)
        prefs.retention.registerOnChangeListener(preferenceListener)
        prefs.clipboardHistoryLimit.registerOnChangeListener(preferenceListener)
        prefs.clipboardListening.registerOnChangeListener(preferenceListener)
        prefs.clipboardSuggestion.registerOnChangeListener(preferenceListener)
        refresh()
    }

    private fun cutoff(now: Long = System.currentTimeMillis()) = prefs.retention.getValue().cutoff(now)

    fun history(): List<Clipboard> = if (PrivacyManager.isIncognito()) emptyList() else dao.getAll(cutoff())

    fun suggestion(): Clipboard? {
        if (PrivacyManager.isIncognito() || !prefs.clipboardListening.getValue() || !prefs.clipboardSuggestion.getValue()) return null
        val now = System.currentTimeMillis()
        return dao.getLatest(cutoff(now))?.takeIf {
            now - it.time in 0L until prefs.clipboardItemTimeout.getValue() * 1000L
        }
    }

    override fun onPrimaryClipChanged() {
        if (PrivacyManager.isIncognito() || !prefs.clipboardListening.getValue()) return
        val clip = try {
            context.clipboardManager.primaryClip
        } catch (_: SecurityException) {
            null
        }
        // EXTRA_IS_SENSITIVE 在 API 33 正式公开，同一个键也可由早期系统上的应用提供。
        val sensitive = Build.VERSION.SDK_INT >= 24 &&
            clip?.description?.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false) == true
        val text = if (clip != null && clip.itemCount > 0 && !sensitive) clip.getItemAt(0).text else null
        val now = System.currentTimeMillis()
        if (text.isNullOrBlank()) {
            AppPrefs.getInstance().internal.clipboardSuggestShownTime.setValue(now)
            onHistoryChanged?.invoke(false)
            return
        }
        val end = if (text.length > 20_000 && text[19_999].isHighSurrogate()) 19_999 else minOf(text.length, 20_000)
        dao.record(text.subSequence(0, end).toString(), now)
        refresh(copied = true)
    }

    fun setPinned(items: Collection<String>, pin: Boolean) {
        val now = System.currentTimeMillis()
        val cutoff = cutoff(now)
        DataBaseKT.instance.runInTransaction {
            items.forEach { dao.setPinned(it, if (pin) 1 else 0, now, cutoff) }
        }
        // 取消固定重新计时，不作为一次新的复制弹出提示。
        if (!pin) AppPrefs.getInstance().internal.clipboardSuggestShownTime.setValue(now)
        refresh()
    }

    fun delete(items: Collection<String>) {
        DataBaseKT.instance.runInTransaction { items.forEach { dao.deleteByContent(it) } }
        refresh()
    }

    fun clearRecent() {
        dao.deleteAllExceptKeep()
        refresh()
    }

    /** 主线程使用最早一条记录的到期时间调度，进程被回收后由非唤醒型闹钟补清。 */
    fun refresh(copied: Boolean = false) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            handler.post { refresh(copied) }
            return
        }
        val now = System.currentTimeMillis()
        val retention = prefs.retention.getValue()
        handler.removeCallbacks(cleanup)
        if (retention != ClipboardRetention.Never) dao.deleteExpired(retention.cutoff(now))
        dao.trimRecent(prefs.clipboardHistoryLimit.getValue().coerceIn(10, 110))
        val first = if (retention != ClipboardRetention.Never) dao.oldestRecentTime() else null
        if (first != null) {
            val next = minOf(first, now) + retention.durationMillis
            handler.postDelayed(cleanup, (next - System.currentTimeMillis()).coerceAtLeast(1L))
            alarm?.set(AlarmManager.RTC, next, alarmIntent)
        } else {
            alarm?.cancel(alarmIntent)
        }
        onHistoryChanged?.invoke(copied)
    }
}

class ClipboardExpiryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = ClipboardHelper.refresh()
}
