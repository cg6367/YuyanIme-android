package com.yuyan.imemodule.ui.settings

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RectF
import com.yuyan.imemodule.R
import kotlin.math.max

class HandwritingPreviewView(context: Context) : AnimatedPreviewView(context) {

    var strokePercent = 35
        set(value) {
            val clamped = value.coerceIn(0, 100)
            if (field != clamped) {
                field = clamped
                invalidate()
            }
        }

    var recognitionSpeed = 500
        set(value) {
            val clamped = value.coerceIn(300, 1300)
            if (field != clamped) {
                field = clamped
                invalidate()
            }
        }

    override val cycleDurationMs: Long
        get() = 1700L + recognitionSpeed

    override fun idleTimeMs(): Long = cycleDurationMs

    private val accent = context.getColor(R.color.settings_accent)
    private val fieldColor = context.getColor(R.color.settings_field)
    private val titleColor = context.getColor(R.color.settings_title)
    private val labelColor = context.getColor(R.color.settings_label)

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.settings_separator)
        strokeWidth = max(1f, density)
        style = Paint.Style.STROKE
    }
    private val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = titleColor
        style = Paint.Style.FILL_AND_STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val maskStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val chipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
    private val chipTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        color = accent
    }
    private val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val rect = RectF()
    private val glyphPath = parseSvgPath(GLYPH_PATH_DATA)
    private val glyphBounds = RectF().also { glyphPath.computeBounds(it, true) }
    private val maskStrokes = buildMaskStrokes()
    private val totalMaskLength = maskStrokes.sumOf { it.length.toDouble() }.toFloat()
    private val maskSrcPath = Path()
    private val maskFillPath = Path()
    private val segmentPath = Path()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = resolveSize(dp(300f).toInt(), widthMeasureSpec)
        val height = resolveSize(dp(164f).toInt(), heightMeasureSpec)
        setMeasuredDimension(width, height)
    }

    override fun onPreviewDraw(canvas: Canvas, width: Float, height: Float, elapsed: Long) {
        val padding = dp(14f)
        rect.set(0f, 0f, width, height)
        bgPaint.color = fieldColor
        canvas.drawRoundRect(rect, dp(10f), dp(10f), bgPaint)

        val captionArea = dp(22f)
        val left = padding
        val top = padding
        val right = width - padding
        val bottom = height - padding - captionArea
        val cw = right - left
        val ch = bottom - top

        for (i in 1..2) {
            val x = left + cw * i / 3f
            canvas.drawLine(x, top, x, bottom, gridPaint)
            val y = top + ch * i / 3f
            canvas.drawLine(left, y, right, y, gridPaint)
        }

        val side = minOf(cw, ch) * 0.94f
        val glyphWidth = glyphBounds.width()
        val glyphHeight = glyphBounds.height()
        val scale = side / max(glyphWidth, glyphHeight)
        val originX = left + (cw - glyphWidth * scale) / 2f
        val originY = top + (ch - glyphHeight * scale) / 2f
        val translateX = originX - glyphBounds.left * scale
        val translateY = originY + glyphBounds.bottom * scale

        // 字形轮廓来自 Long Cang（SIL OFL 1.1），按笔顺用圆头笔锋遮罩裁切渐显。
        val writeStart = 120L
        val writeDuration = recognitionSpeed.toFloat()
        val writeProgress = ((elapsed - writeStart) / writeDuration).coerceIn(0f, 1f)
        if (writeProgress > 0f) {
            val weight = 2f + strokePercent * 0.30f
            glyphPaint.strokeWidth = weight
            canvas.save()
            canvas.translate(translateX, translateY)
            canvas.scale(scale, -scale)
            if (writeProgress >= 1f) {
                canvas.drawPath(glyphPath, glyphPaint)
            } else {
                buildRevealMask(writeProgress, weight)
                canvas.clipPath(maskFillPath)
                canvas.drawPath(glyphPath, glyphPaint)
            }
            canvas.restore()
        }

        if (writeProgress >= 1f) {
            val resultAt = writeStart + recognitionSpeed
            val pop = progress(elapsed, resultAt, 200L)
            if (pop > 0f) {
                val recognition = context.getString(R.string.preview_handwriting_result)
                chipTextPaint.textSize = 12f * scaledDensity
                val chipWidth = chipTextPaint.measureText(recognition) + dp(18f)
                val chipHeight = dp(24f)
                val chipLeft = right - chipWidth - dp(4f)
                val chipTop = bottom - chipHeight - dp(4f)
                val scale = 0.85f + 0.15f * pop
                val cx = chipLeft + chipWidth / 2f
                val cy = chipTop + chipHeight / 2f
                rect.set(
                    cx - chipWidth / 2f * scale,
                    cy - chipHeight / 2f * scale,
                    cx + chipWidth / 2f * scale,
                    cy + chipHeight / 2f * scale
                )
                chipPaint.alpha = (pop * 32f).toInt().coerceIn(0, 255)
                canvas.drawRoundRect(rect, chipHeight / 2f, chipHeight / 2f, chipPaint)
                chipTextPaint.alpha = (pop * 255f).toInt().coerceIn(0, 255)
                canvas.drawText(recognition, cx, baselineForCenter(chipTextPaint, cy), chipTextPaint)
                chipTextPaint.alpha = 255
            }
        }

        captionPaint.color = labelColor
        captionPaint.textSize = max(10.5f * scaledDensity, dp(10f))
        val caption = context.getString(R.string.preview_handwriting_caption, strokePercent, recognitionSpeed)
        drawFittedText(canvas, caption, width / 2f, height - padding, width - padding * 2f, captionPaint)
    }

    private fun buildRevealMask(progress: Float, weight: Float) {
        maskSrcPath.reset()
        var remaining = totalMaskLength * progress
        for (stroke in maskStrokes) {
            if (remaining <= 0f) break
            val fraction = if (stroke.length > 0f) (remaining / stroke.length).coerceAtMost(1f) else 0f
            if (fraction > 0f) {
                if (fraction >= 1f) {
                    maskSrcPath.addPath(stroke.path)
                } else {
                    segmentPath.reset()
                    stroke.measure.getSegment(0f, stroke.length * fraction, segmentPath, true)
                    maskSrcPath.addPath(segmentPath)
                }
            }
            remaining -= stroke.length
        }
        maskFillPath.reset()
        maskStrokePaint.strokeWidth = MASK_WIDTH + weight
        maskStrokePaint.getFillPath(maskSrcPath, maskFillPath)
    }

    private fun buildMaskStrokes(): List<MaskStroke> {
        return listOf(
            strokeOf(
                293f, 655f, 280f, 610f, 255f, 520f, 228f, 430f, 205f, 340f, 188f, 270f,
                183f, 220f, 192f, 172f, 240f, 128f, 330f, 102f, 415f, 78f, 478f, 45f
            ),
            strokeOf(
                375f, 398f, 362f, 350f, 345f, 285f, 322f, 220f, 296f, 170f, 255f, 122f,
                205f, 82f, 155f, 52f
            ),
            strokeOf(-12f, 245f, 60f, 265f, 150f, 292f, 250f, 326f, 335f, 360f, 368f, 388f),
            strokeOf(528f, 530f, 560f, 546f, 610f, 550f, 665f, 556f, 715f, 562f),
            strokeOf(895f, 650f, 850f, 598f, 800f, 545f, 760f, 495f, 732f, 460f, 710f, 435f),
            strokeOf(
                738f, 470f, 740f, 400f, 746f, 330f, 750f, 240f, 750f, 140f, 748f, 50f,
                740f, -40f, 720f, -65f, 680f, -50f, 630f, -20f, 585f, 0f
            ),
            strokeOf(
                415f, 195f, 480f, 206f, 540f, 220f, 600f, 236f, 660f, 258f, 720f, 285f,
                750f, 300f, 840f, 302f, 930f, 293f, 1008f, 278f
            )
        )
    }

    private fun strokeOf(vararg coords: Float): MaskStroke {
        val path = Path()
        path.moveTo(coords[0], coords[1])
        var index = 2
        while (index < coords.size) {
            path.lineTo(coords[index], coords[index + 1])
            index += 2
        }
        val measure = PathMeasure()
        measure.setPath(path, false)
        return MaskStroke(path, measure, measure.length)
    }

    private fun progress(elapsed: Long, start: Long, duration: Long): Float =
        ((elapsed - start).toFloat() / duration.toFloat()).coerceIn(0f, 1f)

    private class MaskStroke(val path: Path, val measure: PathMeasure, val length: Float)

    private companion object {
        const val MASK_WIDTH = 140f
        const val GLYPH_PATH_DATA = 
            "M770 590Q770 578 684.5 531.0Q599 484 570 479Q558 478 554.5 480.0Q551 482 548 493Q542 510 526.5 5" +
            "15.5Q511 521 511 534Q511 549 526.0 556.0Q541 563 560.5 557.5Q580 552 612.5 563.0Q645 574 688.5 5" +
            "79.5Q732 585 746 590Q755 591 759.0 592.5Q763 594 765.5 594.0Q768 594 769.0 593.5Q770 593 770 590" +
            "ZM890 659Q905 659 927.0 641.5Q949 624 949 612Q949 604 939.5 597.0Q930 590 920 590Q908 590 904.5 " +
            "584.5Q901 579 893.0 579.0Q885 579 855.5 553.5Q826 528 792 507Q760 487 754.0 478.0Q748 469 758 45" +
            "4Q777 427 783 353L788 309L836 313Q883 316 888.0 320.5Q893 325 905.5 325.0Q918 325 928.5 331.0Q93" +
            "9 337 954.5 326.0Q970 315 983.0 315.0Q996 315 1006.5 300.0Q1017 285 1015 271Q1012 256 999 256Q98" +
            "7 256 959.5 265.0Q932 274 924 280Q918 284 897.0 281.0Q876 278 863 283Q851 287 823.5 285.0Q796 28" +
            "3 789 275Q782 269 777 169Q773 44 767 21Q763 11 764 -20Q766 -50 762.0 -61.0Q758 -72 746 -76Q724 -" +
            "85 680 -57Q661 -45 651.5 -45.0Q642 -45 633.0 -38.0Q624 -31 599 -22Q561 -7 579 3Q582 5 585 5Q595 " +
            "9 641.5 7.5Q688 6 698 12Q720 24 733 165Q742 256 726 256Q720 256 684.5 242.0Q649 228 644 222Q633 " +
            "215 597.0 201.0Q561 187 544 184Q521 181 516 174Q510 168 485.5 167.0Q461 166 444 172Q430 177 417." +
            "0 192.5Q404 208 407 213Q411 219 430.0 216.0Q449 213 521 240Q644 284 692 290Q721 294 728.0 306.5Q" +
            "735 319 727 359Q721 396 712.5 413.5Q704 431 693 430Q686 428 684.5 431.0Q683 434 683 441Q685 454 " +
            "668.0 471.0Q651 488 654.5 491.0Q658 494 678.0 489.0Q698 484 709.0 491.5Q720 499 801.5 579.0Q883 " +
            "659 890 659ZM304 671Q317 665 327 662Q338 659 343.0 645.0Q348 631 342 622Q335 612 312.0 565.0Q289" +
            " 518 289 512Q289 506 267.0 448.5Q245 391 238.5 380.0Q232 369 225.5 347.0Q219 325 221.0 322.0Q223" +
            " 319 265.0 329.5Q307 340 327 349Q342 355 344.5 360.0Q347 365 347 385Q347 406 349.0 411.0Q351 416" +
            " 361 421Q385 430 400.5 413.5Q416 397 402 378Q395 365 391.5 345.0Q388 325 378.5 305.0Q369 285 369" +
            ".0 275.0Q369 265 358 249Q316 177 316 163Q316 158 357 143Q422 121 460.5 95.0Q499 69 499 47Q499 28" +
            " 445 50Q423 59 404 72Q370 94 348 103Q332 111 308.5 113.5Q285 116 280 113Q279 111 261 87Q245 68 2" +
            "25.0 59.0Q205 50 163 47Q128 44 125.5 49.5Q123 55 155 69Q185 83 194 87L219 103Q233 113 232.5 118." +
            "5Q232 124 216 127Q201 130 182 153Q169 169 165.0 178.5Q161 188 160 213Q157 252 154.0 257.0Q151 26" +
            "2 131.0 252.5Q111 243 81.0 233.5Q51 224 26 208Q8 197 3.0 196.5Q-2 196 -6 200Q-12 209 -15.0 233.5" +
            "Q-18 258 -15 262Q-2 275 25 262Q33 258 45.0 260.0Q57 262 91 275Q147 296 155.0 303.0Q163 310 172 3" +
            "59Q197 477 244 628Q252 659 257.5 666.5Q263 674 272 675Q289 678 304 671ZM264 305Q223 290 214.0 28" +
            "5.0Q205 280 203 266Q200 250 205.0 237.0Q210 224 210 209Q210 196 222.5 185.0Q235 174 255 169Q272 " +
            "166 279.0 173.5Q286 181 311 231Q335 280 338.5 305.5Q342 331 334.5 331.0Q327 331 324.5 327.5Q322 " +
            "324 264 305Z"

        fun parseSvgPath(data: String): Path {
            val path = Path()
            var index = 0
            var command = ' '
            fun readNumber(): Float {
                while (index < data.length && data[index] == ' ') index++
                val start = index
                while (index < data.length &&
                    (data[index] == '-' || data[index] == '.' || data[index].isDigit())
                ) {
                    index++
                }
                return data.substring(start, index).toFloat()
            }
            while (index < data.length) {
                when (val c = data[index]) {
                    'M', 'L', 'Q', 'Z' -> {
                        command = c
                        index++
                        if (c == 'Z') path.close()
                    }
                    else -> when (command) {
                        'M' -> {
                            path.moveTo(readNumber(), readNumber())
                            command = 'L'
                        }
                        'L' -> path.lineTo(readNumber(), readNumber())
                        'Q' -> {
                            val cx = readNumber()
                            val cy = readNumber()
                            path.quadTo(cx, cy, readNumber(), readNumber())
                        }
                        else -> index++
                    }
                }
            }
            return path
        }
    }
}
