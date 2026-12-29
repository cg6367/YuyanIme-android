package com.yuyan.imemodule.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SwipeUpSymbolTest {
    @Test
    fun allTenPinyinDigitsRespectTheSwitch() {
        val labels = KeyPreset.t9PYKeyPreset.values.mapNotNull { it.getOrNull(1) }
        val digits = labels.filter { it.toIntOrNull() != null }
        assertEquals(('0'..'9').map { it.toString() }, digits.sorted())
        for (digit in digits) {
            assertFalse(canSwipeUpSymbol(digit, symbolsEnabled = true, isPinyinT9 = true, t9Digits = false))
            assertTrue(canSwipeUpSymbol(digit, symbolsEnabled = true, isPinyinT9 = true, t9Digits = true))
            assertFalse(canSwipeUpSymbol(digit, symbolsEnabled = false, isPinyinT9 = true, t9Digits = true))
        }
    }

    @Test
    fun otherLayoutsAndPunctuationFollowTheGlobalSetting() {
        assertTrue(canSwipeUpSymbol("2", symbolsEnabled = true, isPinyinT9 = false, t9Digits = false))
        assertTrue(canSwipeUpSymbol("。", symbolsEnabled = true, isPinyinT9 = true, t9Digits = false))
        assertFalse(canSwipeUpSymbol("。", symbolsEnabled = false, isPinyinT9 = true, t9Digits = true))
    }
}
