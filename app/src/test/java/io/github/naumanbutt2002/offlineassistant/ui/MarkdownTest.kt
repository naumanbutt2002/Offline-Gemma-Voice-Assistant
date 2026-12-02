package io.github.naumanbutt2002.offlineassistant.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Test

class MarkdownTest {

    private fun render(markdown: String) = markdownToAnnotatedString(markdown, Color.LightGray)

    @Test
    fun `markers are removed and styled`() {
        val result = render("A **bold** and *italic* `code` word")
        assertEquals("A bold and italic code word", result.text)
        val styles = result.spanStyles.associate { result.text.substring(it.start, it.end) to it.item }
        assertEquals(FontWeight.SemiBold, styles.getValue("bold").fontWeight)
        assertEquals(FontStyle.Italic, styles.getValue("italic").fontStyle)
        assertEquals(FontFamily.Monospace, styles.getValue("code").fontFamily)
    }

    @Test
    fun `headings, bullets and code fences`() {
        val result = render("## Steps\n* one\n  - two\n```kotlin\nval x = 1\n```\n3 * 4 = 12")
        assertEquals("Steps\n•  one\n  •  two\nval x = 1\n3 * 4 = 12", result.text)
    }

    @Test
    fun `unfinished markers stay as typed while streaming`() {
        assertEquals("This is **impor", render("This is **impor").text)
    }
}
