package xyz.mek030399.tokenflow.data

import java.util.regex.Pattern
import kotlin.math.abs

/** Lengths are Unicode code points. All string indices are UTF-16 grapheme boundaries. */
object SpeechSegmenter {
    private const val MIN_TAIL = 40
    private val first = Window(60, 100, 120)
    private val next = Window(180, 240, 300)
    private data class Window(val minimum: Int, val target: Int, val limit: Int)

    // Both ICU (Android) and the JDK support \X for extended grapheme clusters.
    private val grapheme = Pattern.compile("\\X")
    private val token = Regex(
        """(?i)(?:(?:[a-z]\.){2,}+|(?:mr|mrs|ms|dr|prof|sr|jr|st|vs|etc)\.)[ \t]*[a-z]*""" +
            """|[+-]?v?\d+(?:[.,:/-]\d+)*+(?:[ \t]*(?:[a-zµ°%℃℉]+(?:/[a-z]+)?|千米|公里|千克|公斤|毫升|小时|分钟|秒|米|克|元))?""" +
            """|[a-z]+(?:['’-][a-z]+)*+""",
    )
    private const val SENTENCE = "。！？.!?…"
    private const val CLAUSE = "；：;:"
    private const val COMMA = "，、,"
    private const val CLOSING = "”’」』）》】)]}\"'"

    /** Concatenating the parts restores the formatted text, including its pauses. */
    fun split(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        var remaining = text.codePointCount(0, text.length)
        if (remaining <= first.limit) return listOf(text)
        val protected = BooleanArray(text.length + 1)
        for (match in token.findAll(text)) {
            protected.fill(true, match.range.first + 1, match.range.last + 1)
        }
        val clusters = grapheme.matcher(text)
        val result = mutableListOf<String>()
        var start = 0
        while (remaining > 0) {
            val window = if (result.isEmpty()) first else next
            if (remaining <= window.target) break
            // Where merging would exceed the hard limit, leave the next part enough text.
            val limit = if (remaining > window.limit) minOf(window.limit, remaining - MIN_TAIL) else remaining
            var count = 0
            var bestEnd = start
            var bestCount = 0
            var bestRank = Int.MIN_VALUE
            clusters.region(start, text.length)
            while (clusters.find()) {
                val end = clusters.end()
                count += text.codePointCount(clusters.start(), end)
                if (count > window.limit || (count > limit && bestEnd > start)) break
                if (end == text.length) break
                val rank = when {
                    protected[end] -> -3
                    count < window.minimum / 2 -> -4
                    count < window.minimum -> -2
                    else -> boundaryRank(text, end)
                }
                if (rank > bestRank || rank == bestRank && abs(count - window.target) < abs(bestCount - window.target)) {
                    bestEnd = end
                    bestCount = count
                    bestRank = rank
                }
            }
            if (remaining <= window.limit && (bestEnd == start || remaining - bestCount < MIN_TAIL)) break
            require(bestEnd > start) { "A single character exceeds the speech segment limit" }
            result += text.substring(start, bestEnd)
            remaining -= bestCount
            start = bestEnd
        }
        if (start < text.length) result += text.substring(start)
        return result
    }

    private fun boundaryRank(text: String, end: Int): Int {
        val after = text[end]
        if (after.isWhitespace() || after in SENTENCE || after in CLAUSE || after in COMMA || after in CLOSING) return -1
        var index = end - 1
        while (index >= 0 && text[index].isWhitespace()) {
            if (text[index] == '\n') return 5
            index--
        }
        while (index >= 0 && text[index] in CLOSING) index--
        return when {
            index < 0 -> -1
            text[index] in SENTENCE -> 4
            text[index] in CLAUSE -> 3
            text[index] in COMMA -> 2
            text[end - 1].isWhitespace() -> 1
            else -> 0
        }
    }
}
