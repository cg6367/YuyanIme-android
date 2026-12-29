package com.yuyan.imemodule.data.emojicon

import com.yuyan.imemodule.R
import com.yuyan.imemodule.application.Launcher

/** Unicode 顺序，每行包含类别、默认表情及其长按可选的肤色组合。 */
object EmojiCatalog {
    private val icons = mapOf(
        "Smileys & Emotion" to R.drawable.icon_emojibar_smileys,
        "People & Body" to R.drawable.icon_emojibar_people,
        "Animals & Nature" to R.drawable.icon_emojibar_nature,
        "Food & Drink" to R.drawable.icon_emojibar_food,
        "Travel & Places" to R.drawable.icon_emojibar_car,
        "Activities" to R.drawable.icon_emojibar_activity,
        "Objects" to R.drawable.icon_emojibar_objects,
        "Symbols" to R.drawable.icon_emojibar_symbols,
        "Flags" to R.drawable.icon_emojibar_flags,
    )
    private val variants = mutableMapOf<String, List<String>>()
    val groups: Map<Int, List<String>> = buildMap<Int, MutableList<String>> {
        Launcher.instance.context.assets.open("emoji/catalog.tsv").bufferedReader().useLines { lines ->
            lines.forEach { line ->
                val columns = line.split('\t')
                val icon = icons.getValue(columns.first())
                getOrPut(icon) { mutableListOf() }.add(columns[1])
                if (columns.size > 2) {
                    val choices = columns.drop(1)
                    choices.forEach { variants[it] = choices }
                }
            }
        }
    }

    fun variantsFor(symbol: String): List<String>? = variants[symbol]
}
