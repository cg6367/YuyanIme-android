package com.yuyan.imemodule.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import com.yuyan.imemodule.database.BaseDao
import com.yuyan.imemodule.database.entry.Clipboard

@Dao
interface ClipboardDao : BaseDao<Clipboard> {
    // 读取时也检查有效期，避免休眠、进程重启或系统延迟闹钟时显示过期记录。
    @Query("SELECT * FROM clipboard WHERE isKeep = 1 OR time > :cutoff ORDER BY isKeep DESC, time DESC, rowid DESC")
    fun getAll(cutoff: Long): List<Clipboard>

    @Query("SELECT * FROM clipboard WHERE isKeep = 1 OR time > :cutoff ORDER BY time DESC, rowid DESC LIMIT 1")
    fun getLatest(cutoff: Long): Clipboard?

    @Query("SELECT MIN(time) FROM clipboard WHERE isKeep = 0")
    fun oldestRecentTime(): Long?

    @Query("UPDATE clipboard SET time = :now WHERE content = :content")
    fun touch(content: String, now: Long): Int

    @Transaction
    fun record(content: String, now: Long) {
        // 直接 REPLACE 同文记录会丢失原来的固定状态。
        if (touch(content, now) == 0) insert(Clipboard(content, time = now))
    }

    @Query("UPDATE clipboard SET isKeep = :pin, time = CASE WHEN :pin = 0 THEN :now ELSE time END WHERE content = :content AND (isKeep = 1 OR time > :cutoff)")
    fun setPinned(content: String, pin: Int, now: Long, cutoff: Long)

    @Query("DELETE FROM clipboard WHERE content = :content")
    fun deleteByContent(content: String)

    @Query("DELETE FROM clipboard")
    fun deleteAll()

    @Query("DELETE FROM clipboard WHERE isKeep = 0 AND time <= :cutoff")
    fun deleteExpired(cutoff: Long): Int

    @Query("DELETE FROM clipboard WHERE rowid IN (SELECT rowid FROM clipboard WHERE isKeep = 0 ORDER BY time DESC, rowid DESC LIMIT -1 OFFSET :limit)")
    fun trimRecent(limit: Int): Int

    @Query("DELETE FROM clipboard WHERE isKeep = 0")
    fun deleteAllExceptKeep()
}
