package com.yuyan.imemodule.service

import android.os.Build
import android.text.InputType
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnectionWrapper
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test

class EditorAutoSpaceTest {
    @Test
    fun punctuationWaitsForTheFirstLetterInDirectMode() = inEditor {
        for (mark in listOf(",", ".", "!", "?", ":", ";", "…", "?!", "...")) {
            start()
            type("Google", autoSpace = true)
            type(mark)
            assertEquals("Google$mark", text)
            type("M")
            type("aps")
            assertEquals("Google$mark Maps", text)
            assertEquals(text, cache.peekTextBeforeCursor(100))
        }
    }

    @Test
    fun composingAndReplacingTheNextWordPreservesOneSpace() = inEditor {
        type("Hello")
        type(",")
        cache.onUpdateSelection(6, 6)
        compose("w")
        assertEquals("Hello, w", text + preedit)
        compose("wo")
        type("world", autoSpace = true)
        assertEquals("Hello, world ", text)
        type(".")
        compose("N")
        type("Next ")
        assertEquals("Hello, world. Next ", text)
        assertEquals(text, cache.peekTextBeforeCursor(100))
        assertEquals(0, batchDepth)
    }

    @Test
    fun manualSpacingNumbersAndConsecutiveMarks() = inEditor {
        type("3")
        type(".")
        type("1")
        type("4")
        type(",")
        type(" ")
        type("yes")
        type("?")
        type("!")
        type("Next")
        assertEquals("3.14, yes?! Next", text)
    }

    @Test
    fun disabledSpacingAndSpecialFieldsKeepLiteralPunctuation() = inEditor {
        spaceAfterPunctuation = false
        type("file")
        type(".")
        type("txt")
        assertEquals("file.txt", text)
        spaceAfterPunctuation = true
        for (variation in listOf(InputType.TYPE_TEXT_VARIATION_URI, InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
            InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS, InputType.TYPE_TEXT_VARIATION_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD, InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD)) {
            start(variation)
            type("a")
            type(".")
            type("b")
            assertEquals("a.b", text)
        }
        for (address in listOf("me@example", "https://example", "www", "www.example")) {
            start()
            type(address)
            type(".")
            type("com")
            assertEquals("$address.com", text)
        }
    }

    @Test
    fun movingTheCursorOrChangingFieldsCancelsTheNextSpace() = inEditor {
        type("Hi")
        type(",")
        cache.onUpdateSelection(3, 3)
        cache.onSelectionMovedByIme(2, 2)
        cache.onSelectionMovedByIme(3, 3)
        type("x")
        assertEquals("Hi,x", text)
        type(".")
        start()
        type("y")
        assertEquals("y", text)
    }

    @Test
    fun punctuationReplacesOnlyTheAutomaticSpace() = inEditor {
        for (mark in listOf(",", ".", "!", "?", ":", ";", "，", "。", "？", "！", "……", ")", "”")) {
            start()
            type("Google", autoSpace = true)
            assertEquals("Google ", text)
            cache.onUpdateSelection(7, 7)
            cache.onFinishComposingText()
            type(mark)
            type("!")
            assertEquals("Google$mark!", text)
            assertEquals(text, cache.peekTextBeforeCursor(100))
            assertEquals(1, deletes)
            assertEquals(0, batchDepth)
        }
    }

    @Test
    fun fastTypingDoesNotRequireACursorReport() = inEditor {
        cache.onSetComposingText("Go")
        type("Google", autoSpace = true)
        cache.onUpdateSelection(2, 2) // 迟到的预编辑回报
        type(",")
        assertEquals("Google,", text)
        assertEquals(text, cache.peekTextBeforeCursor(100))
    }

    @Test
    fun manualSpacesAndDisabledSettingArePreserved() = inEditor {
        type("Google ")
        type(",")
        type("Google", autoSpace = false)
        type(".")
        type("Google", autoSpace = true)
        type(" ")
        type("!")
        assertEquals("Google , Google. Google  !", text)
        assertEquals(0, deletes)
    }

    @Test
    fun nextWordAndOpeningPunctuationKeepTheSeparator() = inEditor {
        type("Google", autoSpace = true)
        type("Maps", autoSpace = true)
        type("(")
        type("beta")
        type(")")
        assertEquals("Google Maps (beta)", text)
        assertEquals(0, deletes)
    }

    @Test
    fun interveningEditsOrCursorChangesCancelReplacement() = inEditor {
        val changes = listOf<EditorTextCache.() -> Unit>(
            { onSelectionMovedByIme(4, 4); onSelectionMovedByIme(7, 7) },
            { onUpdateSelection(0, 3) },
            { onUpdateSelection(1, 1) },
            { onSetComposingText("a"); onSetComposingText("") },
            { beginKeyDelete {} },
            { onEditorChanged() },
            { onFinishInput(); onStartInput(editorInfo("Google ")) }
        )
        for (change in changes) {
            start()
            type("Google", autoSpace = true)
            cache.onUpdateSelection(7, 7)
            cache.change()
            type(".")
            assertEquals(0, deletes)
        }
    }

    @Test
    fun rejectedDeletionStillCommitsPunctuationOnce() = inEditor {
        type("Google", autoSpace = true)
        allowDelete = false
        type(",")
        type("!")
        assertEquals("Google ,!", text)
        assertEquals(1, deletes)
        assertEquals(0, batchDepth)
    }

    private fun inEditor(block: Editor.() -> Unit) {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
        var result: Result<Unit>? = null
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            result = runCatching {
                val editor = Editor()
                editor.start()
                try { editor.block() } finally { editor.cache.onFinishInput() }
            }
        }
        result!!.getOrThrow()
    }

    private class Editor : InputConnectionWrapper(null, false) {
        val cache = EditorTextCache { this }
        var text = ""
        var preedit = ""
        var spaceAfterPunctuation = true
        var deletes = 0
        var batchDepth = 0
        var allowDelete = true

        fun start(variation: Int = InputType.TYPE_TEXT_VARIATION_NORMAL) {
            text = ""
            preedit = ""
            deletes = 0
            cache.onStartInput(editorInfo(text, variation))
        }

        fun type(value: String, autoSpace: Boolean = false) =
            cache.commitTypedText(this, value, autoSpace, spaceAfterPunctuation)

        fun compose(value: String) = cache.setComposingText(this, value, spaceAfterPunctuation)

        override fun setComposingText(value: CharSequence, newCursorPosition: Int): Boolean {
            preedit = value.toString()
            return true
        }

        override fun commitText(value: CharSequence, newCursorPosition: Int): Boolean {
            preedit = ""
            text += value
            return true
        }

        override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
            assertEquals(1, batchDepth)
            assertEquals(1, beforeLength)
            assertEquals(0, afterLength)
            assertEquals(' ', text.last())
            deletes++
            if (allowDelete) text = text.dropLast(1)
            return allowDelete
        }

        override fun beginBatchEdit(): Boolean { batchDepth++; return true }
        override fun endBatchEdit(): Boolean { batchDepth--; return true }
    }

    companion object {
        private fun editorInfo(text: String, variation: Int = InputType.TYPE_TEXT_VARIATION_NORMAL) = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT or variation
            initialSelStart = text.length
            initialSelEnd = text.length
            setInitialSurroundingText(text)
        }
    }
}
