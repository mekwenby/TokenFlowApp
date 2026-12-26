package xyz.mek030399.tokenflow.ui

import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.style.TextDecoration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import xyz.mek030399.tokenflow.data.KnowledgeCitation
import xyz.mek030399.tokenflow.ui.theme.AppTheme

class MarkdownThemeTest {
    @Test
    fun markdownAndHtmlShareTheActivePalette() {
        val source = parseMarkdown(
            "[Source](https://example.com) <a href=\"https://example.org\">Site</a> " +
                "`inline` <code>literal</code> <mark>highlight</mark>",
        )
        for (theme in AppTheme.entries) {
            for (dark in listOf(false, true)) {
                val colors = theme.colorScheme(dark)
                val text = inlineAnnotatedString(source, colors = colors)
                val styles = text.spanStyles.associate { text.text.substring(it.start, it.end) to it.item }
                for (link in listOf("Source", "Site")) {
                    assertEquals(colors.primary, styles.getValue(link).color)
                    assertEquals(TextDecoration.Underline, styles.getValue(link).textDecoration)
                }
                assertEquals(colors.surfaceContainerHighest, styles.getValue("inline").background)
                assertEquals(styles.getValue("inline"), styles.getValue("literal"))
                assertEquals(colors.primaryContainer, styles.getValue("highlight").background)
                assertEquals(colors.onPrimaryContainer, styles.getValue("highlight").color)
            }
        }
    }

    @Test
    fun nativeActionsOpenOnlySafeLinksAndAuthorizedCitations() {
        val citation = KnowledgeCitation(42, "doc", "Guide", 0)
        val urls = mutableListOf<String>()
        val ids = mutableListOf<Long>()
        val text = inlineAnnotatedString(
            parseMarkdown("[Site](https://example.com) [[KB:42]] [[KB:99]] [Blocked](javascript:bad) `https://other.example`"),
            knowledgeCitations = listOf(citation),
            knowledgeCitationLabels = mapOf(citation.chunkId to citation.documentName),
        ).withMarkdownActions(onOpenUrl = { urls += it }, onOpenCitation = { ids += it })
        val actions = text.getLinkAnnotations(0, text.length)
        assertEquals(2, actions.size)
        assertTrue(actions.any { it.item is LinkAnnotation.Url })
        assertTrue(actions.any { it.item is LinkAnnotation.Clickable })
        actions.forEach { (action) -> action.linkInteractionListener?.onClick(action) }
        assertEquals(listOf("https://example.com"), urls)
        assertEquals(listOf(42L), ids)
        assertEquals(42L, text.knowledgeCitationChunkIdAt(text.text.indexOf("Guide")))
    }

    @Test
    fun syntaxHighlightingRemainsReadableAcrossCodeSurfaces() {
        for (theme in AppTheme.entries) {
            for (dark in listOf(false, true)) {
                val background = theme.colorScheme(dark).surfaceContainerLowest.luminance()
                val code = highlightedCode("val count = 12 // items", "kotlin", dark || theme.forcesDarkTheme)
                assertTrue(code.spanStyles.isNotEmpty())
                for (span in code.spanStyles) {
                    val foreground = span.item.color.luminance()
                    val ratio = (maxOf(foreground, background) + 0.05f) / (minOf(foreground, background) + 0.05f)
                    assertTrue("${theme.name} code contrast was $ratio", ratio >= 4.5f)
                }
            }
        }
    }
}
