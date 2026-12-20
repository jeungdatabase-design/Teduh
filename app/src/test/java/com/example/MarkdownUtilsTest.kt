package com.example

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.data.Note
import com.example.util.FormatKind
import com.example.util.MarkdownUtils
import com.example.util.MdBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownUtilsTest {

    @Test
    fun parseBlocks_handlesHeadingsTasksCodeAndImages() {
        val md = buildString {
            appendLine("# Judul Utama")
            appendLine("> Kutipan tenang")
            appendLine("- [ ] Tugas pertama")
            appendLine("- [x] Tugas selesai")
            appendLine("![Pemandangan](teduh-img://abc123_def.jpg)")
            appendLine("```")
            appendLine("val x = 1")
            append("```")
        }
        val blocks = MarkdownUtils.parseBlocks(md)

        assertTrue(blocks[0] is MdBlock.Heading)
        assertEquals(1, (blocks[0] as MdBlock.Heading).level)
        assertTrue(blocks[1] is MdBlock.Quote)
        assertTrue(blocks[2] is MdBlock.TaskItem)
        assertFalse((blocks[2] as MdBlock.TaskItem).checked)
        assertTrue(blocks[3] is MdBlock.TaskItem)
        assertTrue((blocks[3] as MdBlock.TaskItem).checked)
        assertTrue(blocks[4] is MdBlock.Image)
        assertEquals("teduh-img://abc123_def.jpg", (blocks[4] as MdBlock.Image).uri)
        assertTrue(blocks[5] is MdBlock.CodeBlock)
    }

    @Test
    fun toggleTaskLine_flipsCheckboxAtTargetLine() {
        val src = "- [ ] Beli kopi\n- [x] Olahraga"
        val checked = MarkdownUtils.toggleTaskLine(src, 0, true)
        assertTrue(checked.startsWith("- [x] Beli kopi"))
        val unchecked = MarkdownUtils.toggleTaskLine(checked, 1, false)
        assertTrue(unchecked.endsWith("- [ ] Olahraga"))
    }

    @Test
    fun wordCount_countsWordsAccuratelyWithoutTrailingNoise() {
        assertEquals(0, MarkdownUtils.wordCount("   \n\t  "))
        assertEquals(4, MarkdownUtils.wordCount("Pelan  pelan\nsaja ya."))
    }

    @Test
    fun cardTitleAndSnippet_respectTitleAndLockedPrivacy() {
        val titled = Note(id = "1", title = "Rencana Pekan", body = "# Awal\nBeli buku catatan\nRapi meja")
        assertEquals("Rencana Pekan", MarkdownUtils.cardTitle(titled))
        assertTrue(MarkdownUtils.cardSnippet(titled).contains("Beli buku catatan"))

        val untitled = Note(id = "2", title = "", body = "Baris pertama judul\nBaris kedua ringkasan")
        assertEquals("Baris pertama judul", MarkdownUtils.cardTitle(untitled))
        assertEquals("Baris kedua ringkasan", MarkdownUtils.cardSnippet(untitled))

        val locked = Note(
            id = "3",
            title = "Pribadi",
            body = "harusnya tidak muncul",
            lock = com.example.data.NoteLock("s", "iv", "ct")
        )
        assertEquals("Terenkripsi dengan PIN", MarkdownUtils.cardSnippet(locked))
    }

    @Test
    fun sanitizeTagList_normalizesAndRemovesSymbols() {
        val tags = MarkdownUtils.sanitizeTagList("#Kerja, Ide-Baru;  #Harian!  ")
        assertEquals(listOf("kerja", "ide-baru", "harian"), tags)
    }

    @Test
    fun handleEnterContinuation_continuesChecklistAndClearsEmptyMarker() {
        val old = TextFieldValue("- [ ] Catat ide", TextRange(15))
        val pressed = TextFieldValue("- [ ] Catat ide\n", TextRange(16))
        val next = MarkdownUtils.handleEnterContinuation(old, pressed)
        assertNotNull(next)
        assertEquals("- [ ] Catat ide\n- [ ] ", next!!.text)

        val emptyOld = TextFieldValue("- [ ] ", TextRange(6))
        val emptyPressed = TextFieldValue("- [ ] \n", TextRange(7))
        val cleared = MarkdownUtils.handleEnterContinuation(emptyOld, emptyPressed)
        assertNotNull(cleared)
        assertEquals("", cleared!!.text)
    }

    @Test
    fun safeFilename_stripsUnsafeCharacters() {
        assertEquals("Catatan 2026.md", MarkdownUtils.safeFilename("Catatan: 2026/\\*?", "md"))
        assertEquals("catatan.html", MarkdownUtils.safeFilename("", "html"))
    }

    @Test
    fun parseBlocks_preservesBlankLinesBetweenParagraphsAndReturnsEmptyForBlankSource() {
        assertTrue(MarkdownUtils.parseBlocks("   \n\n  ").isEmpty())

        val blocks = MarkdownUtils.parseBlocks("Paragraf satu\n\n\nParagraf dua")
        assertEquals(4, blocks.size)
        assertTrue(blocks[0] is MdBlock.Paragraph)
        assertTrue(blocks[1] is MdBlock.BlankLine)
        assertTrue(blocks[2] is MdBlock.BlankLine)
        assertTrue(blocks[3] is MdBlock.Paragraph)
    }

    @Test
    fun applyFormat_boldTogglesWrapAndUnwrap() {
        val initial = TextFieldValue("Halo dunia", TextRange(5, 10))
        val wrapped = MarkdownUtils.applyFormat(initial, FormatKind.BOLD)
        assertEquals("Halo **dunia**", wrapped.text)
        assertEquals(TextRange(7, 12), wrapped.selection)

        val unwrapped = MarkdownUtils.applyFormat(wrapped, FormatKind.BOLD)
        assertEquals("Halo dunia", unwrapped.text)
        assertEquals(TextRange(5, 10), unwrapped.selection)

        val unwrappedOuter = MarkdownUtils.applyFormat(
            TextFieldValue("Halo **dunia**", TextRange(5, 14)),
            FormatKind.BOLD
        )
        assertEquals("Halo dunia", unwrappedOuter.text)
        assertEquals(TextRange(5, 10), unwrappedOuter.selection)
    }

    @Test
    fun applyFormat_linkPlacesCursorAfterHttpsScheme() {
        val linked = MarkdownUtils.applyFormat(TextFieldValue("Teduh", TextRange(0, 5)), FormatKind.LINK)
        assertEquals("[Teduh](https://)", linked.text)
        assertEquals(TextRange(16), linked.selection)
        assertEquals("https://", linked.text.substring(8, linked.selection.start))
    }

    @Test
    fun buildMarkdownLink_normalizesSchemeAndUsesFallbackLabel() {
        val autoHttps = MarkdownUtils.buildMarkdownLink(
            TextFieldValue("Buka ", TextRange(5)),
            "Panduan",
            "example.com/docs"
        )
        assertEquals("Buka [Panduan](https://example.com/docs)", autoHttps.text)

        val upgraded = MarkdownUtils.buildMarkdownLink(
            TextFieldValue("", TextRange.Zero),
            "",
            "http://teduh.app"
        )
        assertEquals("[teduh.app](https://teduh.app)", upgraded.text)
    }
}
