package com.yuyan.imemodule.data.emojicon

import android.content.Context
import android.view.inputmethod.EditorInfo
import androidx.emoji2.text.EmojiCompat
import androidx.emoji2.text.MetadataRepo
import com.yuyan.imemodule.utils.thread.ThreadPoolUtils

object YuyanEmojiCompat {
    var mEditorInfo: EditorInfo? = null
    var isWeChatInput = false
    var isQQChatInput = false

    // 键盘始终使用本地字体。目标应用支持的版本不应限制用户能输入的字符。
    fun init(context: Context) {
        val loader = EmojiCompat.MetadataRepoLoader { callback ->
            ThreadPoolUtils.executeSingleton {
                try {
                    callback.onLoaded(MetadataRepo.create(context.assets, "emoji/NotoColorEmoji-emojicompat.ttf"))
                } catch (error: Exception) {
                    callback.onFailed(error)
                }
            }
        }
        EmojiCompat.init(object : EmojiCompat.Config(loader) {}.setReplaceAll(true))
    }

    fun setEditorInfo(editorInfo: EditorInfo?) {
        mEditorInfo = editorInfo
        isWeChatInput = isWechatInput(editorInfo)
        isQQChatInput = isQQChatInput(editorInfo)
    }

    private fun isWechatInput(editorInfo: EditorInfo?): Boolean {
        if(editorInfo == null || editorInfo.packageName != "com.tencent.mm") return  false
        return editorInfo.extras?.getBoolean("IS_CHAT_EDITOR") == true
    }

    private fun isQQChatInput(editorInfo: EditorInfo?): Boolean {
        if(editorInfo == null || editorInfo.packageName != "com.tencent.mobileqq") return  false
        val bundle = editorInfo.extras ?: return false
        return bundle.getInt("SOGOU_EXPRESSION_WEBP") == 1 || bundle.getInt("SOGOU_EXPRESSION") == 1 || bundle.getInt("SUPPORT_SOGOU_EXPRESSION") == 1
    }
}
