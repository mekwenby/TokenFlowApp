package xyz.mek030399.tokenflow.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeechTextFormatterTest {
    @Test fun orderedListsReadEachNumberOnceWithItsOwnFirstVisibleParagraph() {
        val markdown = """
            3. 第一步

               仍是第一项。

               - 不读项目符号
               - 另一个子项

            4. ![无正文](image.jpg)
            5. [最后一步](https://example.org)
        """.trimIndent()
        assertEquals("3. 第一步\n仍是第一项。\n不读项目符号\n另一个子项\n5. 最后一步", SpeechTextFormatter.format(markdown))
    }

    @Test fun htmlListCountersHonorStartValueNestedItemsAndEmptyGaps() {
        val html = """
            <ol start="6">
              <li><p>Alpha</p><p>More</p><ol><li>Nested</li></ol></li>
              <li value="10"><p>[[KB:2]]</p><p>Beta</p></li>
              <li>https://example.org</li>
              <li><ul><li>Only a child</li></ul></li>
              <li>Gamma</li>
            </ol>
        """.trimIndent()
        assertEquals("6. Alpha\nMore\n1. Nested\n10. Beta\nOnly a child\n13. Gamma", SpeechTextFormatter.format(html))
    }

    @Test fun emojiOnlyLinesDoNotCreateSpokenNumbersAndMixedProseKeepsEmojiAndPauses() {
        val html = "<ol><li>👍🏽</li><li>1️⃣</li><li>出发🚀！<br>到达。</li><li></li></ol>"
        assertEquals("3. 出发🚀！\n到达。", SpeechTextFormatter.format(html))
        assertEquals("", SpeechTextFormatter.format("🚀\n\n👨‍👩‍👧‍👦\n\n1️⃣"))
    }

    @Test fun headingsListsQuotesAndCjkEmphasisKeepTheirReadingOrder() {
        val markdown = """
            # 路线

            **注意：**先查看[地铁图](https://example.org/map)。

            - 出站后向左
            - 找到 `B2` 入口

            > 末班车 22:30。
        """.trimIndent()
        assertEquals("路线\n注意：先查看地铁图。\n出站后向左\n找到 B2 入口\n末班车 22:30。", SpeechTextFormatter.format(markdown))
    }

    @Test fun tableHeadersStayPairedWithTheCorrectColumnsEvenAcrossEmptyCells() {
        val markdown = """
            | 城市 | 温度 | 天气 |
            | :--- | ---: | --- |
            | [北京](https://example.org) | 25℃ | 晴 |
            | 上海 | | **多云** |
        """.trimIndent()
        assertEquals("城市：北京，温度：25℃，天气：晴\n城市：上海，天气：多云", SpeechTextFormatter.format(markdown))
        assertEquals("Item: Apple, Price: 2", SpeechTextFormatter.format(
            "<table><tr><th>Item</th><th>Price</th></tr><tr><td>Apple</td><td>2</td></tr></table>",
        ))
    }

    @Test fun removesCodeBlocksImagesProviderMarkersAndRawLinksWithoutLosingSurroundingText() {
        val marker = "\uE200cite\uE202turn0search0\uE202turn112view2\uE201"
        val markdown = """
            请核实[[KB:42]]$marker。参阅[财报](https://example.org/report)。

            ![image alt](https://example.org/image.jpg)

            ~~~kotlin
            println("not spoken")
            ~~~

                indented code

            [[https://example.org/details]] <https://example.org> turn2search4

            Done https://example.org/test. Next.
        """.trimIndent()
        assertEquals("请核实。参阅财报。\nDone. Next.", SpeechTextFormatter.format(markdown))
    }

    @Test fun keepsVisibleHtmlAndShortInlineCodeOnly() {
        val markdown = """
            <div>Read <strong>this</strong> &amp; <code>OK</code>.<br>Next.</div>
            <script>ignored()</script><style>.x { display: none }</style>
            <span hidden>hidden text</span><span style="display: none">hidden too</span>

            One <script>skip()</script> two <style>p { color: red }</style> three.
        """.trimIndent()
        assertEquals("Read this & OK.\nNext.\nOne two three.", SpeechTextFormatter.format(markdown))
        assertEquals("", SpeechTextFormatter.format("`" + "long_code".repeat(20) + "`"))
    }

    @Test fun emptyAndNonSpeechContentDoNotProduceRequests() {
        listOf("", " ", "[[KB:18]]", "[1](https://example.org)", "https://example.org", "![caption](x)",
            "```sh\necho hidden\n```", "<pre>raw code</pre>", "<script>bad()</script>",
        ).forEach { assertEquals("", SpeechTextFormatter.format(it)) }
    }

    @Test fun keepsProseAfterBareLinksAndRemovesCitationWrappers() {
        val markdown = "说明（https://example.org/page）见下文。参阅[[https://example.org/path]]说明。"
        assertEquals("说明见下文。参阅说明。", SpeechTextFormatter.format(markdown))
        assertEquals("Text. Next sentence.", SpeechTextFormatter.format("Text (https://example.org/). Next sentence."))
    }
}
