package xyz.mek030399.tokenflow.data

import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.renderer.html.HtmlRenderer
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import org.jsoup.select.NodeTraversor
import org.jsoup.select.NodeVisitor
import xyz.mek030399.tokenflow.markdown.parseMarkdown

/** Builds speech locally without fetching links, executing HTML, or using the UI renderer. */
object SpeechTextFormatter {
    private val renderer = HtmlRenderer.builder().extensions(listOf(TablesExtension.create())).build()
    private const val MAX_INLINE_CODE = 40
    private val hiddenStyle = Regex("""(?i)(?:display\s*:\s*none|visibility\s*:\s*hidden)""")
    private val whitespace = Regex("""[\s\p{Z}]+""")
    private val providerTag = Regex("\uE200[^\uE200\uE201\\r\\n]*\uE201")
    private val sourceId = Regex("""(?i)(?<![a-z0-9_])turn\d+(?:search|view|file|news|image|fetch)\d+(?![a-z0-9_])""")
    private val citation = Regex("""(?i)\[\[(?:KB|URL|SOURCE|CITE)(?::[^\]\r\n]*)?]]""")
    private val link = Regex("""(?i)(?:https?://|ftp://|www\.)[^\s<>\[\]{}，。！？；、：“”【】（）「」]+""")
    private val emptyBrackets = Regex("""\[{1,2}\s*]{1,2}|\(\s*\)|（\s*）|【\s*】""")
    private val beforePunctuation = Regex(""" +(?=[,.;:!?，。；：！？、])""")
    private val cjk = Regex("""[\u3040-\u30ff\u3400-\u9fff]""")
    private val keycap = Regex("[0-9#*]\uFE0F?\u20E3")

    fun format(markdown: String): String {
        if (markdown.isBlank()) return ""
        // Rendering to a local DOM handles inline HTML spanning multiple Markdown text nodes.
        val body = Jsoup.parseBodyFragment(renderer.render(parseMarkdown(markdown))).body()
        body.select(
            "pre, script, style, template, noscript, title, head, iframe, svg, canvas, object, picture, img, " +
                "audio, video, [hidden], [aria-hidden=true]",
        ).remove()
        body.select("[style]").filter { hiddenStyle.containsMatchIn(it.attr("style")) }.forEach { it.remove() }
        body.select("code").forEach { node ->
            val literal = node.wholeText()
            if (literal.codePointCount(0, literal.length) > MAX_INLINE_CODE || '\n' in literal) node.remove()
        }
        body.select("a").forEach { anchor ->
            // Numeric reference labels have no meaning without their destination.
            if (anchor.text().trim('[', ']').all(Char::isDigit)) anchor.remove()
        }
        body.select("table").asReversed().forEach(::expandTable)
        return readBlocks(body)
    }

    private fun readBlocks(body: Element): String {
        val result = StringBuilder()
        val block = StringBuilder()
        val nextNumber = mutableListOf<Long>()
        // A marker belongs to the first speakable line of its own item, never to a nested list.
        val pending = mutableListOf<Long?>()
        fun flush() {
            if (block.isEmpty()) return
            for (raw in block.toString().lineSequence()) {
                val line = clean(raw)
                if (!line.replace(keycap, "").codePoints().anyMatch(Character::isLetterOrDigit)) continue
                if (result.isNotEmpty()) result.append('\n')
                pending.lastOrNull()?.let { number ->
                    result.append(number).append(". ")
                    pending[pending.lastIndex] = null
                }
                result.append(line)
            }
            block.clear()
        }
        NodeTraversor.traverse(object : NodeVisitor {
            override fun head(node: Node, depth: Int) {
                if (node is TextNode) block.append(node.wholeText)
                if (node !is Element) return
                if (node.isBlock || node.normalName() == "br") flush()
                when (node.normalName()) {
                    "ol" -> nextNumber.add(node.attr("start").trim().toIntOrNull()?.toLong() ?: 1L)
                    "li" -> {
                        val number = if (node.parent()?.normalName() == "ol") {
                            val value = node.attr("value").trim().toIntOrNull()?.toLong() ?: nextNumber.last()
                            nextNumber[nextNumber.lastIndex] = value + 1
                            value
                        } else null
                        pending.add(number)
                    }
                }
            }

            override fun tail(node: Node, depth: Int) {
                if (node !is Element) return
                if (node.isBlock) flush()
                when (node.normalName()) {
                    "li" -> pending.removeAt(pending.lastIndex)
                    "ol" -> nextNumber.removeAt(nextNumber.lastIndex)
                }
            }
        }, body)
        flush()
        return result.toString()
    }

    private fun expandTable(table: Element) {
        val spoken = Element("div")
        table.selectFirst("caption")?.let { spoken.appendElement("p").text(it.text()) }
        var headers = emptyList<String>()
        for (row in table.select("tr")) {
            val cells = row.children().filter { it.normalName() == "td" || it.normalName() == "th" }
            if (cells.isEmpty()) continue
            val values = cells.map { clean(it.text()) }
            if (row.parent()?.normalName() == "thead" || cells.all { it.normalName() == "th" }) {
                headers = values
                continue
            }
            val eastAsian = headers.any(cjk::containsMatchIn) || values.any(cjk::containsMatchIn)
            val pairs = values.mapIndexedNotNull { index, value ->
                if (value.isEmpty()) return@mapIndexedNotNull null
                val header = headers.getOrNull(index).orEmpty()
                if (header.isBlank()) value else header + (if (eastAsian) "：" else ": ") + value
            }
            if (pairs.isNotEmpty()) spoken.appendElement("p").text(pairs.joinToString(if (eastAsian) "，" else ", "))
        }
        table.replaceWith(spoken)
    }

    private fun clean(raw: String): String {
        val stripped = raw.replace(providerTag, "").replace(citation, "").replace(sourceId, "")
        val withoutLinks = link.replace(stripped) { match ->
            val punctuation = match.value.takeLastWhile { it in ".,;:!?" }
            val wrapped = stripped.getOrNull(match.range.first - 1) == '('
            if (wrapped && match.value.dropLast(punctuation.length).endsWith(')')) ")$punctuation" else punctuation
        }
        val text = if (withoutLinks == raw) raw else withoutLinks.replace(emptyBrackets, "")
        return text.replace(whitespace, " ").replace(beforePunctuation, "").trim()
    }
}
