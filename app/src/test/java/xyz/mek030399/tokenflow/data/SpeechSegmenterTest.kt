package xyz.mek030399.tokenflow.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechSegmenterTest {
    @Test fun shortRepliesStayWholeWithCodePointCounting() {
        assertEquals(emptyList<String>(), SpeechSegmenter.split(" \n"))
        val text = "😀".repeat(120)
        assertEquals(listOf(text), SpeechSegmenter.split(text))
    }

    @Test fun continuousTextUsesFastFirstSegmentAndLargerFollowingSegments() {
        val parts = checkSplit("文".repeat(840))
        assertEquals(listOf(100, 240, 240, 260), parts.map { it.length })
        val justOver = checkSplit("字".repeat(121))
        assertEquals(2, justOver.size)
        assertTrue(justOver.last().length >= 40)
    }

    @Test fun prioritizesParagraphsSentencesAndPhrasesAndRetainsClosingMarks() {
        val content = "甲".repeat(65) + "。\n" + "乙".repeat(22) + "；" + "丙".repeat(12) + "，" + "丁".repeat(300)
        assertEquals("甲".repeat(65) + "。\n", checkSplit(content).first())
        for (stop in listOf("。", "！", "？", "! ", ". ", "? ", "。”", "；", "：", ", ")) {
            val prefix = "甲".repeat(77) + stop
            assertEquals(prefix, checkSplit(prefix + "汉".repeat(240)).first())
        }
    }

    @Test fun avoidsCutsInsideNumbersAbbreviationsAndUnits() {
        for (value in listOf("v2.7.0", "12:30:15", "1,234.56 kg", "28.4℃", "Dr. Smith", "U.S.A.", "50 km/h")) {
            val parts = checkSplit("物".repeat(98) + value + "品".repeat(500))
            assertTrue("Split inside $value", parts.any { value in it })
        }
    }

    @Test fun cutsOnlyBetweenGraphemesEvenWithFlagsSkinTonesAndJoiningCharacters() {
        for (cluster in listOf("👨‍👩‍👧‍👦", "🇭🇰", "👍🏽", "e\u0301", "🧑🏾‍💻", "✈️")) {
            val parts = checkSplit(cluster.repeat(401))
            assertTrue(parts.all { it == cluster.repeat(it.length / cluster.length) })
        }
    }

    @Test fun longUnbrokenTokensStillRespectLimitsAndNeverDropInput() {
        checkSplit("x".repeat(2_500))
        checkSplit("2.3-".repeat(4_000))
        checkSplit("word-".repeat(4_000))
        checkSplit(("Take the bus. 下一站，换乘 3 号线。\n").repeat(85))
    }

    private fun checkSplit(text: String): List<String> {
        val parts = SpeechSegmenter.split(text)
        assertEquals(text, parts.joinToString(""))
        parts.forEachIndexed { index, part ->
            assertTrue(part.isNotBlank())
            val limit = if (index == 0) 120 else 300
            assertTrue(part.codePointCount(0, part.length) <= limit)
        }
        return parts
    }
}
