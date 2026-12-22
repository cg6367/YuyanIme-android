package com.yuyan.imemodule.ui.fragment

import com.yuyan.imemodule.R
import com.yuyan.imemodule.prefs.AppPrefs
import com.yuyan.imemodule.ui.settings.HandwritingPreviewView
import com.yuyan.imemodule.ui.settings.SettingsPage
import com.yuyan.imemodule.ui.settings.SettingsPageFragment

class HandwritingSettingsFragment : SettingsPageFragment() {

    private val prefs = AppPrefs.getInstance().handwriting

    override fun onBuildPage(page: SettingsPage) {
        val ctx = requireContext()
        val preview = HandwritingPreviewView(ctx)
        page.sectionTitle(R.string.section_handwriting)
        page.previewCard(preview) {
            listOf(
                sliderRow(
                    R.string.paint_thickness,
                    prefs.handWritingWidth, 0, 100, unit = "%",
                    defaultLabel = ctx.getString(R.string.system_default),
                    onPreview = { preview.strokePercent = it }
                ),
                sliderRow(
                    R.string.discern_sensitive,
                    prefs.handWritingSpeed, 300, 1300, step = 100, unit = "毫秒",
                    defaultLabel = ctx.getString(R.string.number_500_ms),
                    onPreview = { preview.recognitionSpeed = it }
                )
            )
        }
        page.addBinding {
            preview.strokePercent = prefs.handWritingWidth.getValue()
            preview.recognitionSpeed = prefs.handWritingSpeed.getValue()
        }
    }
}
