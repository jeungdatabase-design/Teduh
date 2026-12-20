package com.example.util

import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import com.example.data.Note
import com.example.data.NoteFilter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

enum class FormatKind {
    BOLD, ITALIC, HEADING, LIST, TASK, QUOTE, CODE, LINK
}

sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class CodeBlock(val code: String) : MdBlock
    data object Rule : MdBlock
    data class BulletItem(val text: String) : MdBlock
    data class NumberedItem(val number: String, val text: String) : MdBlock
    data class TaskItem(val lineIndex: Int, val checked: Boolean, val text: String) : MdBlock
    data class Image(val alt: String, val uri: String) : MdBlock
    data object BlankLine : MdBlock
}

object MarkdownUtils {
    private val indoLocale = Locale.forLanguageTag("id-ID")
    private val timeFmtLocal = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("HH.mm", indoLocale)
    }
    private val dayMonthFmtLocal = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("d MMM", indoLocale)
    }
    private val dayMonthYearFmtLocal = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("d MMM yy", indoLocale)
    }
    private val monthYearFmtLocal = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("MMMM yyyy", indoLocale)
    }

    private val headingRegex = Regex("^(#{1,3})\\s+(.*)")
    private val hrRegex = Regex("^---+\\s*$")
    private val quoteRegex = Regex("^>\\s?(.*)")
    private val taskRegex = Regex("^\\s*[-*]\\s+\\[( |x|X)]\\s+(.*)")
    private val bulletRegex = Regex("^\\s*[-*]\\s+(.*)")
    private val numberedRegex = Regex("^\\s*(\\d+)[.)]\\s+(.*)")
    private val imageRegex = Regex("^!\\[([^\\]]*)]\\((teduh-img://[a-zA-Z0-9_-]+\\.jpg)\\)\\s*$")
    private val listContinueRegex = Regex("^(\\s*)([-*]|\\d+)([.)]?)\\s(\\[[ xX]]\\s)?")
    private val plainStripRegex = Regex("```|!\\[[^\\]]*]\\([^)]*\\)|[#>*`~_]|\\[[ xX]]|\\]\\(https?:[^)]*\\)|[\\[\\]]")
    private val leadingDashRegex = Regex("^\\s*-\\s", RegexOption.MULTILINE)
    private val multiSpaceRegex = Regex("\\s+")
    private val taskToggleRegex = Regex("\\[( |x|X)]")
    private val tagSplitRegex = Regex("[\\s,;]+")
    private val tagCleanRegex = Regex("[^\\p{L}\\p{N}_-]")
    private val filenameCleanRegex = Regex("[^\\p{L}\\p{N} _-]")

    /** Snapshot of "today" created once per list-grouping pass to avoid repeated Calendar allocations. */
    class DateContext(nowMs: Long = System.currentTimeMillis()) {
        val todayStartMs: Long
        val currentYear: Int
        private val scratchCal: Calendar = Calendar.getInstance()
        private val timeFmt: SimpleDateFormat = timeFmtLocal.get()!!
        private val dayMonthFmt: SimpleDateFormat = dayMonthFmtLocal.get()!!
        private val dayMonthYearFmt: SimpleDateFormat = dayMonthYearFmtLocal.get()!!
        private val monthYearFmt: SimpleDateFormat = monthYearFmtLocal.get()!!

        init {
            scratchCal.timeInMillis = nowMs
            currentYear = scratchCal.get(Calendar.YEAR)
            scratchCal.set(Calendar.HOUR_OF_DAY, 0)
            scratchCal.set(Calendar.MINUTE, 0)
            scratchCal.set(Calendar.SECOND, 0)
            scratchCal.set(Calendar.MILLISECOND, 0)
            todayStartMs = scratchCal.timeInMillis
        }

        private fun startOfDay(epochMs: Long): Long {
            scratchCal.timeInMillis = epochMs
            scratchCal.set(Calendar.HOUR_OF_DAY, 0)
            scratchCal.set(Calendar.MINUTE, 0)
            scratchCal.set(Calendar.SECOND, 0)
            scratchCal.set(Calendar.MILLISECOND, 0)
            return scratchCal.timeInMillis
        }

        fun listTime(epochMs: Long): String {
            if (epochMs >= todayStartMs && epochMs < todayStartMs + 86_400_000L) {
                return timeFmt.format(Date(epochMs))
            }
            scratchCal.timeInMillis = epochMs
            return if (scratchCal.get(Calendar.YEAR) == currentYear) {
                dayMonthFmt.format(Date(epochMs))
            } else {
                dayMonthYearFmt.format(Date(epochMs))
            }
        }

        fun groupLabel(note: Note, ts: Long, filter: NoteFilter): String {
            if (note.pinned && filter !is NoteFilter.Pinned && !note.isTrashed) return "Disematkan"
            val diffDays = ((todayStartMs - startOfDay(ts)) / 86_400_000L).toInt()
            return when {
                diffDays <= 0 -> "Hari ini"
                diffDays == 1 -> "Kemarin"
                diffDays < 7 -> "Pekan ini"
                else -> monthYearFmt.format(Date(ts))
            }
        }
    }

    fun parseBlocks(src: String): List<MdBlock> {
        if (src.isBlank()) return emptyList()
        val lines = src.split('\n')
        val out = ArrayList<MdBlock>(lines.size.coerceAtMost(64))
        var i = 0
        while (i < lines.size) {
            val l = lines[i]
            if (l.startsWith("```")) {
                val buf = StringBuilder()
                i++
                while (i < lines.size && !lines[i].startsWith("```")) {
                    if (buf.isNotEmpty()) buf.append('\n')
                    buf.append(lines[i])
                    i++
                }
                out.add(MdBlock.CodeBlock(buf.toString()))
                i++
                continue
            }
            headingRegex.find(l)?.let { m ->
                out.add(MdBlock.Heading(m.groupValues[1].length, m.groupValues[2]))
                i++; continue
            }
            if (hrRegex.matches(l)) {
                out.add(MdBlock.Rule)
                i++; continue
            }
            quoteRegex.find(l)?.let { m ->
                out.add(MdBlock.Quote(m.groupValues[1]))
                i++; continue
            }
            taskRegex.find(l)?.let { m ->
                out.add(MdBlock.TaskItem(lineIndex = i, checked = m.groupValues[1] != " ", text = m.groupValues[2]))
                i++; continue
            }
            bulletRegex.find(l)?.let { m ->
                out.add(MdBlock.BulletItem(m.groupValues[1]))
                i++; continue
            }
            numberedRegex.find(l)?.let { m ->
                out.add(MdBlock.NumberedItem(m.groupValues[1], m.groupValues[2]))
                i++; continue
            }
            imageRegex.find(l.trim())?.let { m ->
                out.add(MdBlock.Image(alt = m.groupValues[1], uri = m.groupValues[2]))
                i++; continue
            }
            if (l.isNotBlank()) {
                out.add(MdBlock.Paragraph(l))
            } else {
                out.add(MdBlock.BlankLine)
            }
            i++
        }
        return out
    }

    fun toggleTaskLine(src: String, lineIndex: Int, checked: Boolean): String {
        val lines = src.split('\n').toMutableList()
        if (lineIndex in lines.indices) {
            val replacement = if (checked) "[x]" else "[ ]"
            lines[lineIndex] = lines[lineIndex].replaceFirst(taskToggleRegex, replacement)
        }
        return lines.joinToString("\n")
    }

    fun plainPreview(src: String): String =
        src.replace(plainStripRegex, " ")
            .replace(leadingDashRegex, "")
            .replace(multiSpaceRegex, " ")
            .trim()

    fun cardTitle(note: Note): String {
        val t = note.title.trim()
        if (t.isNotEmpty()) return t
        if (note.isLocked) return "Catatan terkunci"
        val body = note.body
        var start = 0
        val len = body.length
        while (start < len) {
            val nl = body.indexOf('\n', start)
            val end = if (nl < 0) len else nl
            if (end > start) {
                val preview = plainPreview(body.substring(start, end))
                if (preview.isNotEmpty()) return preview.take(140)
            }
            if (nl < 0) break
            start = nl + 1
        }
        return "Tanpa judul"
    }

    /** Short 1-2 line preview snippet for note cards; empty for locked notes for privacy. */
    fun cardSnippet(note: Note): String {
        if (note.isLocked) return "Terenkripsi dengan PIN"
        val body = note.body
        if (body.isBlank()) return ""
        val hasTitle = note.title.trim().isNotEmpty()
        var start = 0
        val len = body.length
        var skippedFirst = false
        val out = StringBuilder()
        while (start < len && out.length < 110) {
            val nl = body.indexOf('\n', start)
            val end = if (nl < 0) len else nl
            if (end > start) {
                val cleaned = plainPreview(body.substring(start, end))
                if (cleaned.isNotEmpty()) {
                    if (!hasTitle && !skippedFirst) {
                        skippedFirst = true
                    } else {
                        if (out.isNotEmpty()) out.append(" · ")
                        out.append(cleaned)
                    }
                }
            }
            if (nl < 0) break
            start = nl + 1
        }
        return out.toString().take(120)
    }

    /** Zero-allocation word counter safe to run on large notes on every keystroke. */
    fun wordCount(text: String): Int {
        var count = 0
        var inWord = false
        for (i in text.indices) {
            val ws = text[i].isWhitespace()
            if (!ws && !inWord) {
                count++
                inWord = true
            } else if (ws) {
                inWord = false
            }
        }
        return count
    }

    fun readingMinutes(wordCount: Int): Int = max(1, (wordCount / 200.0).roundToInt())

    fun sanitizeTagList(raw: String): List<String> =
        raw.split(tagSplitRegex)
            .map { it.trimStart('#').lowercase(indoLocale).replace(tagCleanRegex, "").take(24) }
            .filter { it.isNotEmpty() }

    fun safeFilename(title: String, extension: String): String {
        val cleaned = title.ifBlank { "catatan" }
            .replace(filenameCleanRegex, "")
            .trim()
            .take(60)
            .ifBlank { "catatan" }
        return "$cleaned.$extension"
    }

    fun relativeTime(epochMs: Long): String {
        val d = System.currentTimeMillis() - epochMs
        return when {
            d < 60_000L -> "baru saja"
            d < 3_600_000L -> "${d / 60_000L} mnt lalu"
            d < 86_400_000L -> "${d / 3_600_000L} jam lalu"
            d < 172_800_000L -> "kemarin"
            else -> dayMonthFmtLocal.get()!!.format(Date(epochMs))
        }
    }

    fun listTime(epochMs: Long): String = DateContext().listTime(epochMs)

    fun groupLabel(note: Note, ts: Long, filter: NoteFilter): String =
        DateContext().groupLabel(note, ts, filter)

    fun applyFormat(value: TextFieldValue, kind: FormatKind): TextFieldValue {
        val text = value.text
        val s = value.selection.min.coerceIn(0, text.length)
        val e = value.selection.max.coerceIn(0, text.length)
        val sel = text.substring(s, e)

        fun wrap(before: String, after: String = before, placeholder: String = "teks"): TextFieldValue {
            val content = sel.ifEmpty { placeholder }
            val newText = text.substring(0, s) + before + content + after + text.substring(e)
            val newStart = s + before.length
            return TextFieldValue(newText, TextRange(newStart, newStart + content.length))
        }

        fun prefixLines(prefix: String): TextFieldValue {
            val lineStart = text.lastIndexOf('\n', startIndex = (s - 1).coerceAtLeast(0)).let {
                if (s == 0) 0 else it + 1
            }
            val lineEnd = text.indexOf('\n', startIndex = e).let { if (it < 0) text.length else it }
            val block = text.substring(lineStart, lineEnd)
            val replaced = block.split('\n').joinToString("\n") { prefix + it }
            val newText = text.substring(0, lineStart) + replaced + text.substring(lineEnd)
            return TextFieldValue(newText, TextRange(lineStart + replaced.length))
        }

        fun toggleWrap(marker: String, placeholder: String = "teks"): TextFieldValue {
            val mLen = marker.length
            // Case 1: Selected text itself starts and ends with marker
            if (sel.length >= mLen * 2 && sel.startsWith(marker) && sel.endsWith(marker)) {
                val inner = sel.substring(mLen, sel.length - mLen)
                val newText = text.substring(0, s) + inner + text.substring(e)
                return TextFieldValue(newText, TextRange(s, s + inner.length))
            }
            // Case 2: Selection/cursor sits right inside marker...marker
            if (s >= mLen && e + mLen <= text.length &&
                text.substring(s - mLen, s) == marker &&
                text.substring(e, e + mLen) == marker
            ) {
                val newText = text.substring(0, s - mLen) + sel + text.substring(e + mLen)
                val newStart = s - mLen
                return TextFieldValue(newText, TextRange(newStart, newStart + sel.length))
            }
            return wrap(marker, marker, placeholder)
        }

        return when (kind) {
            FormatKind.BOLD -> toggleWrap("**", "teks tebal")
            FormatKind.ITALIC -> toggleWrap("*", "teks miring")
            FormatKind.CODE -> if (sel.contains('\n')) wrap("```\n", "\n```") else wrap("`")
            FormatKind.LINK -> {
                val label = sel.ifEmpty { "tautan" }
                val insert = "[$label](https://)"
                val newText = text.substring(0, s) + insert + text.substring(e)
                // Place cursor right after "https://" so typing a domain preserves the scheme
                val urlEnd = s + label.length + 11
                TextFieldValue(newText, TextRange(urlEnd))
            }
            FormatKind.HEADING -> prefixLines("## ")
            FormatKind.LIST -> prefixLines("- ")
            FormatKind.TASK -> prefixLines("- [ ] ")
            FormatKind.QUOTE -> prefixLines("> ")
        }
    }

    /** Formats a validated Markdown link with an automatic https:// scheme if omitted. */
    fun buildMarkdownLink(value: TextFieldValue, rawLabel: String, rawUrl: String): TextFieldValue {
        val text = value.text
        val s = value.selection.min.coerceIn(0, text.length)
        val e = value.selection.max.coerceIn(0, text.length)
        val trimmedUrl = rawUrl.trim()
        val normalizedUrl = when {
            trimmedUrl.isEmpty() -> "https://"
            trimmedUrl.startsWith("https://", ignoreCase = true) -> trimmedUrl
            trimmedUrl.startsWith("http://", ignoreCase = true) -> "https://" + trimmedUrl.substring(7)
            else -> "https://$trimmedUrl"
        }
        val label = rawLabel.trim().ifEmpty {
            text.substring(s, e).trim().ifEmpty { normalizedUrl.removePrefix("https://").ifBlank { "tautan" } }
        }
        val insert = "[$label]($normalizedUrl)"
        val newText = text.substring(0, s) + insert + text.substring(e)
        return TextFieldValue(newText, TextRange(s + insert.length))
    }

    /** Handles Enter key list auto-continuation inside Markdown lists and checklists. */
    fun handleEnterContinuation(oldValue: TextFieldValue, newValue: TextFieldValue): TextFieldValue? {
        if (newValue.text.length != oldValue.text.length + 1) return null
        val cursor = newValue.selection.start
        if (cursor <= 0 || newValue.selection.start != newValue.selection.end) return null
        if (newValue.text[cursor - 1] != '\n') return null

        val prevText = oldValue.text
        val prevCursor = oldValue.selection.start
        val lineStart = if (prevCursor == 0) 0 else prevText.lastIndexOf('\n', startIndex = prevCursor - 1) + 1
        val line = prevText.substring(lineStart, prevCursor)
        val match = listContinueRegex.find(line) ?: return null

        val indent = match.groupValues[1]
        val marker = match.groupValues[2]
        val punct = match.groupValues[3]
        val hasCheck = match.groupValues[4].isNotEmpty()

        return if (line.length == match.value.length) {
            // Empty list item -> remove marker instead of adding newline
            val cleaned = prevText.substring(0, lineStart) + prevText.substring(prevCursor)
            TextFieldValue(cleaned, TextRange(lineStart))
        } else {
            val nextMarker = marker.toIntOrNull()?.let { "${it + 1}$punct" } ?: marker
            val insertion = "$indent$nextMarker ${if (hasCheck) "[ ] " else ""}"
            val updated = newValue.text.substring(0, cursor) + insertion + newValue.text.substring(cursor)
            TextFieldValue(updated, TextRange(cursor + insertion.length))
        }
    }
}
