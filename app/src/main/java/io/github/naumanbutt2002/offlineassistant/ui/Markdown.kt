package io.github.naumanbutt2002.offlineassistant.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

private val HEADING = Regex("""^\s{0,3}#{1,6}\s+(.*)$""")
private val BULLET = Regex("""^(\s*)[*+-]\s+(.*)$""")
private val FENCE = Regex("""^\s*```.*$""")
private val INLINE = Regex("""\*\*(.+?)\*\*|`([^`\n]+)`|(?<![*\w])\*(?![\s*])([^*\n]+?)\*(?!\*)""")

private val BOLD = SpanStyle(fontWeight = FontWeight.SemiBold)
private val ITALIC = SpanStyle(fontStyle = FontStyle.Italic)

/**
 * Renders the Markdown subset that small models actually produce: headings, bullet lists,
 * code fences, `**bold**`, `*italic*` and `` `code` ``. Anything else stays as plain text, and an
 * unfinished marker (common while streaming) is shown as typed until it is closed.
 */
fun markdownToAnnotatedString(markdown: String, codeBackground: Color): AnnotatedString = buildAnnotatedString {
    val code = SpanStyle(fontFamily = FontFamily.Monospace, background = codeBackground)
    var inCodeBlock = false
    var firstLine = true
    for (line in markdown.lines()) {
        if (FENCE.matches(line)) {
            inCodeBlock = !inCodeBlock
            continue
        }
        if (!firstLine) append('\n')
        firstLine = false
        if (inCodeBlock) {
            withStyle(code) { append(line) }
            continue
        }
        val heading = HEADING.matchEntire(line)
        val bullet = BULLET.matchEntire(line)
        when {
            heading != null -> withStyle(BOLD) { appendInline(heading.groupValues[1], code) }
            bullet != null -> {
                append(bullet.groupValues[1])
                append("•  ")
                appendInline(bullet.groupValues[2], code)
            }
            else -> appendInline(line, code)
        }
    }
}

private fun AnnotatedString.Builder.appendInline(text: String, code: SpanStyle) {
    var last = 0
    for (match in INLINE.findAll(text)) {
        append(text, last, match.range.first)
        val (bold, inlineCode, italic) = match.destructured
        when {
            bold.isNotEmpty() -> withStyle(BOLD) { append(bold) }
            inlineCode.isNotEmpty() -> withStyle(code) { append(inlineCode) }
            else -> withStyle(ITALIC) { append(italic) }
        }
        last = match.range.last + 1
    }
    append(text, last, text.length)
}
