package com.wordsprout.app.handwriting

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.Typeface
import android.util.Log
import androidx.compose.ui.geometry.Offset
import androidx.core.content.res.ResourcesCompat
import com.wordsprout.app.R
import java.util.ArrayDeque
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 离线手写识别：把笔迹与目标单词的字体骨架做逐字母模板匹配。
 * 已知答案，所以不需要通用 OCR，判断“写的是不是这个单词”即可。
 */
class HandwritingMatcher(context: Context) {

    data class Result(
        val passed: Boolean,
        val wordScore: Float,
        val letterScores: List<Float>,
        val wrongIndex: Int?,
    )

    private class Mask(val w: Int, val h: Int, val px: BooleanArray) {

        fun crop(): Mask {
            var l = w
            var t = h
            var r = -1
            var b = -1
            for (y in 0 until h) {
                val row = y * w
                for (x in 0 until w) {
                    if (px[row + x]) {
                        if (x < l) l = x
                        if (x > r) r = x
                        if (y < t) t = y
                        if (y > b) b = y
                    }
                }
            }
            if (r < 0) return Mask(1, 1, BooleanArray(1))
            return cropRect(l, t, r, b)
        }

        fun cropRect(l: Int, t: Int, r: Int, b: Int): Mask {
            val left = l.coerceIn(0, w - 1)
            val top = t.coerceIn(0, h - 1)
            val right = r.coerceIn(0, w - 1)
            val bottom = b.coerceIn(0, h - 1)
            val nw = (right - left + 1).coerceAtLeast(1)
            val nh = (bottom - top + 1).coerceAtLeast(1)
            val out = BooleanArray(nw * nh)
            for (y in 0 until nh) {
                val src = (y + top) * w + left
                val dst = y * nw
                for (x in 0 until nw) {
                    out[dst + x] = px[src + x]
                }
            }
            return Mask(nw, nh, out)
        }

        fun normalized(size: Int, pad: Int): Mask {
            val src = crop()
            val avail = (size - pad * 2).coerceAtLeast(1)
            val scale = min(avail.toFloat() / src.w, avail.toFloat() / src.h)
            val nw = max(1, (src.w * scale).roundToInt())
            val nh = max(1, (src.h * scale).roundToInt())
            val out = BooleanArray(size * size)
            val ox = (size - nw) / 2
            val oy = (size - nh) / 2
            for (y in 0 until src.h) {
                for (x in 0 until src.w) {
                    if (!src.px[y * src.w + x]) continue
                    val dx = ox + (x * scale).toInt().coerceIn(0, nw - 1)
                    val dy = oy + (y * scale).toInt().coerceIn(0, nh - 1)
                    out[dy * size + dx] = true
                }
            }
            return Mask(size, size, out)
        }

        fun dilate(radius: Int): Mask {
            if (radius <= 0) return this
            val out = px.copyOf()
            val r2 = radius * radius
            for (y in 0 until h) {
                for (x in 0 until w) {
                    if (!px[y * w + x]) continue
                    for (dy in -radius..radius) {
                        val ny = y + dy
                        if (ny !in 0 until h) continue
                        for (dx in -radius..radius) {
                            if (dx * dx + dy * dy > r2) continue
                            val nx = x + dx
                            if (nx !in 0 until w) continue
                            out[ny * w + nx] = true
                        }
                    }
                }
            }
            return Mask(w, h, out)
        }

        fun thin(): Mask {
            val a = px.copyOf()
            var changed = true
            var guard = 0
            while (changed && guard < 32) {
                changed = false
                for (step in 0..1) {
                    val remove = ArrayList<Int>()
                    for (y in 1 until h - 1) {
                        for (x in 1 until w - 1) {
                            val idx = y * w + x
                            if (!a[idx]) continue
                            val p2 = a[idx - w]
                            val p3 = a[idx - w + 1]
                            val p4 = a[idx + 1]
                            val p5 = a[idx + w + 1]
                            val p6 = a[idx + w]
                            val p7 = a[idx + w - 1]
                            val p8 = a[idx - 1]
                            val p9 = a[idx - w - 1]
                            val b = booleanArrayOf(p2, p3, p4, p5, p6, p7, p8, p9)
                            val neighbors = b.count { it }
                            if (neighbors < 2 || neighbors > 6) continue
                            var transitions = 0
                            for (k in 0 until 8) {
                                if (!b[k] && b[(k + 1) % 8]) transitions++
                            }
                            if (transitions != 1) continue
                            val c1 = p2 && p4 && p6
                            val c2 = p4 && p6 && p8
                            val c3 = p2 && p4 && p8
                            val c4 = p2 && p6 && p8
                            if (step == 0 && (c1 || c2)) continue
                            if (step == 1 && (c3 || c4)) continue
                            remove.add(idx)
                        }
                    }
                    if (remove.isNotEmpty()) {
                        changed = true
                        remove.forEach { a[it] = false }
                    }
                }
                guard++
            }
            return Mask(w, h, a)
        }
    }

    private class Prepared(val size: Int, val glyph: Mask, val skeleton: Mask)

    private class Box(val l: Int, val t: Int, val r: Int, val b: Int) {
        val width: Int get() = r - l + 1
        val height: Int get() = b - t + 1
    }

    private val typefaces = buildList {
        add(Typeface.create("sans-serif", Typeface.NORMAL))
        add(Typeface.create("sans-serif", Typeface.BOLD))
        add(Typeface.create("serif", Typeface.NORMAL))
        add(Typeface.create("monospace", Typeface.NORMAL))
        runCatching { ResourcesCompat.getFont(context, R.font.patrick_hand) }
            .getOrNull()
            ?.let { add(it) }
    }

    private val templateCache = HashMap<String, Prepared>()

    suspend fun match(strokes: List<List<Offset>>, target: String): Result = withContext(Dispatchers.Default) {
        val letters = target.lowercase().filter { it.isLetter() }
        val ink = rasterize(strokes)
        if (ink == null || letters.isEmpty()) {
            return@withContext Result(false, 0f, emptyList(), 0)
        }
        val clusters = cluster(ink, components(ink), letters.length)
        val letterScores = ArrayList<Float>()
        if (clusters.size == letters.length) {
            clusters.forEachIndexed { i, box ->
                letterScores.add(letterScore(ink.subMask(box), letters[i]))
            }
        }
        val word = wordScore(ink, target)
        val needed = max(1, ceil(letters.length * LETTER_RATIO).toInt())
        val okLetters = letterScores.isNotEmpty() && letterScores.count { it >= LETTER_PASS } >= needed
        val passed = okLetters || word >= WORD_PASS
        val wrong = if (passed) null else letterScores.indices.minByOrNull { letterScores[it] } ?: 0
        Log.d(
            TAG,
            "target=$target clusters=${clusters.size}/${letters.length} letters=$letterScores word=$word passed=$passed",
        )
        Result(passed, word, letterScores, wrong)
    }

    private fun letterScore(ink: Mask, ch: Char): Float {
        val variants = buildList {
            add(ch.lowercaseChar())
            add(ch.uppercaseChar())
        }.distinct()
        val prepared = variants.flatMap { v -> typefaces.indices.map { fi -> letterTemplate(v, fi) } }
        return scoreAgainst(ink, prepared)
    }

    private fun wordScore(ink: Mask, target: String): Float {
        val variants = listOf(target, target.uppercase(), target.lowercase()).distinct()
        val prepared = variants.flatMap { v -> typefaces.indices.map { fi -> wordTemplate(v, fi) } }
        return scoreAgainst(ink, prepared)
    }

    private fun scoreAgainst(ink: Mask, templates: List<Prepared>): Float {
        if (templates.isEmpty()) return 0f
        val size = templates.first().size
        val raw = ink.normalized(size, 3)
        val a = raw.dilate(1)
        val aDil = a.dilate(1)
        var best = 0f
        for (tpl in templates) {
            val cSkeleton = coverage(tpl.skeleton, aDil)
            val cInk = coverage(a, tpl.glyph)
            val s = 0.7f * cSkeleton + 0.3f * cInk
            if (s > best) best = s
        }
        return best
    }

    private fun coverage(target: Mask, reference: Mask): Float {
        var hit = 0
        var total = 0
        for (i in target.px.indices) {
            if (!target.px[i]) continue
            total++
            if (reference.px[i]) hit++
        }
        return if (total == 0) 0f else hit.toFloat() / total
    }

    private fun letterTemplate(ch: Char, fontIdx: Int): Prepared {
        val key = "L|$ch|$fontIdx"
        templateCache[key]?.let { return it }
        val raw = renderText(ch.toString(), fontIdx, 180f)
        val glyph = raw.normalized(64, 3)
        val prepared = Prepared(64, glyph.dilate(2), glyph.thin().dilate(1))
        templateCache[key] = prepared
        return prepared
    }

    private fun wordTemplate(word: String, fontIdx: Int): Prepared {
        val key = "W|${word.lowercase()}|$fontIdx"
        templateCache[key]?.let { return it }
        if (templateCache.size > 500) templateCache.clear()
        val raw = renderText(word, fontIdx, 140f)
        val glyph = raw.normalized(128, 4)
        val prepared = Prepared(128, glyph.dilate(2), glyph.thin().dilate(1))
        templateCache[key] = prepared
        return prepared
    }

    private fun renderText(text: String, fontIdx: Int, textSize: Float): Mask {
        val w = 1400
        val h = 500
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            this.textSize = textSize
            typeface = typefaces[fontIdx]
            style = Paint.Style.FILL
        }
        val bounds = Rect()
        paint.getTextBounds(text, 0, text.length, bounds)
        canvas.drawText(text, 30f - bounds.left, 30f - bounds.top, paint)
        val mask = maskFromBitmap(bmp)
        bmp.recycle()
        return mask.crop()
    }

    private fun maskFromBitmap(bmp: Bitmap): Mask {
        val w = bmp.width
        val h = bmp.height
        val argb = IntArray(w * h)
        bmp.getPixels(argb, 0, w, 0, 0, w, h)
        val px = BooleanArray(w * h)
        for (i in argb.indices) {
            if (Color.alpha(argb[i]) > 40) px[i] = true
        }
        return Mask(w, h, px)
    }

    private fun rasterize(strokes: List<List<Offset>>): Mask? {
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        var any = false
        for (stroke in strokes) {
            for (p in stroke) {
                any = true
                if (p.x < minX) minX = p.x
                if (p.y < minY) minY = p.y
                if (p.x > maxX) maxX = p.x
                if (p.y > maxY) maxY = p.y
            }
        }
        if (!any) return null
        val bw = (maxX - minX).coerceAtLeast(1f)
        val bh = (maxY - minY).coerceAtLeast(1f)
        var scale = 220f / bh
        if (bw * scale > 1400f) scale = 1400f / bw
        if (scale < 0.02f) scale = 0.02f
        val w = max(16, (bw * scale).roundToInt())
        val h = max(16, (bh * scale).roundToInt())
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = max(3f, h * 0.022f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.FILL
        }
        for (stroke in strokes) {
            if (stroke.isEmpty()) continue
            if (stroke.size == 1) {
                val x = (stroke[0].x - minX) * scale
                val y = (stroke[0].y - minY) * scale
                canvas.drawCircle(x, y, max(2f, h * 0.014f), dot)
                continue
            }
            val path = Path()
            path.moveTo((stroke[0].x - minX) * scale, (stroke[0].y - minY) * scale)
            for (i in 1 until stroke.size) {
                path.lineTo((stroke[i].x - minX) * scale, (stroke[i].y - minY) * scale)
            }
            canvas.drawPath(path, line)
        }
        val mask = maskFromBitmap(bmp)
        bmp.recycle()
        return mask.crop()
    }

    private fun components(mask: Mask): List<Box> {
        val seen = BooleanArray(mask.px.size)
        val queue = ArrayDeque<Int>()
        val result = ArrayList<Box>()
        for (start in mask.px.indices) {
            if (!mask.px[start] || seen[start]) continue
            queue.addLast(start)
            seen[start] = true
            var l = mask.w
            var t = mask.h
            var r = -1
            var b = -1
            var count = 0
            while (queue.isNotEmpty()) {
                val idx = queue.removeFirst()
                val x = idx % mask.w
                val y = idx / mask.w
                count++
                if (x < l) l = x
                if (x > r) r = x
                if (y < t) t = y
                if (y > b) b = y
                for (dy in -1..1) {
                    for (dx in -1..1) {
                        if (dx == 0 && dy == 0) continue
                        val nx = x + dx
                        val ny = y + dy
                        if (nx !in 0 until mask.w || ny !in 0 until mask.h) continue
                        val ni = ny * mask.w + nx
                        if (mask.px[ni] && !seen[ni]) {
                            seen[ni] = true
                            queue.addLast(ni)
                        }
                    }
                }
            }
            if (count >= 4) result.add(Box(l, t, r, b))
        }
        return result
    }

    private fun cluster(mask: Mask, boxes: List<Box>, targetCount: Int): List<Box> {
        val list = boxes.sortedBy { it.l }.toMutableList()
        var merged = true
        while (merged) {
            merged = false
            loop@ for (i in 0 until list.size) {
                for (j in i + 1 until list.size) {
                    val a = list[i]
                    val b = list[j]
                    val overlap = min(a.r, b.r) - max(a.l, b.l) + 1
                    if (overlap > 0 && overlap >= 0.35f * min(a.width, b.width)) {
                        list[i] = union(a, b)
                        list.removeAt(j)
                        merged = true
                        break@loop
                    }
                }
            }
        }
        list.sortBy { it.l }
        while (list.size > targetCount && list.size > 1) {
            var bi = -1
            var bestGap = Int.MAX_VALUE
            for (i in 0 until list.size - 1) {
                val gap = list[i + 1].l - list[i].r
                if (gap < bestGap) {
                    bestGap = gap
                    bi = i
                }
            }
            if (bi < 0 || bestGap > mask.h * 0.12f) break
            list[bi] = union(list[bi], list[bi + 1])
            list.removeAt(bi + 1)
        }
        return list
    }

    private fun union(a: Box, b: Box): Box = Box(min(a.l, b.l), min(a.t, b.t), max(a.r, b.r), max(a.b, b.b))

    private fun Mask.subMask(box: Box): Mask = cropRect(box.l, box.t, box.r, box.b)

    private companion object {
        const val TAG = "InkMatch"
        const val LETTER_PASS = 0.40f
        const val LETTER_RATIO = 0.8f
        const val WORD_PASS = 0.55f
    }
}
