package com.doradsoft.ulpan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StudyUnitTest {
    private val customDiagramGames = setOf(
        Game.SANCTITY, Game.CAMPS, Game.REFUGE, Game.TEMPLE, Game.FIRST_ZION, Game.CHIEF_RABBIS,
    )

    private val main = listOf("src/main", "app/src/main", "android/app/src/main").map(::File)
        .first { File(it, "assets/study.json").isFile }

    @Suppress("UNCHECKED_CAST")
    private val root = JsonReader(File(main, "assets/study.json").readText()).parseValue() as Map<String, Any?>

    private val isolated = Regex("\u2066[^\u2069]*\u2069")

    @Test
    fun everyGameHasACompleteStudyUnit() {
        assertEquals(Game.entries.map { it.name }.toSet(), root.keys)

        for ((id, rawUnit) in root) {
            @Suppress("UNCHECKED_CAST")
            val unit = rawUnit as Map<String, Any?>
            for (field in listOf("title", "explanation", "diagram", "caption")) {
                val value = unit[field] as? String
                assertTrue("Missing or blank $field in $id", !value.isNullOrBlank())
            }

            @Suppress("UNCHECKED_CAST")
            val passages = unit["passages"] as? List<Map<String, Any?>>
            assertTrue("Missing passages list in $id", passages != null)
            val sources = passages!!.map { passage ->
                val source = passage["source"] as? String
                val text = passage["text"] as? String
                assertTrue("Blank passage source in $id", !source.isNullOrBlank())
                assertTrue("Blank passage text in $id", !text.isNullOrBlank())
                source!!
            }
            assertEquals("Duplicate passage source in $id", sources.size, sources.toSet().size)

            if (Game.valueOf(id) !in customDiagramGames) {
                @Suppress("UNCHECKED_CAST")
                val cards = unit["cards"] as? List<Map<String, Any?>>
                assertTrue("Missing study cards in $id", !cards.isNullOrEmpty())
                for (card in cards!!) {
                    assertFalse("Blank card title in $id", (card["title"] as? String).isNullOrBlank())
                    assertFalse("Blank card detail in $id", (card["detail"] as? String).isNullOrBlank())
                }
            }
        }
    }

    @Test
    fun everyCardShowsPicturesThatTheAppHas() {
        for ((id, card) in cards()) {
            val art = card["art"] as? List<*>
            assertFalse("No art on a card of $id", art.isNullOrEmpty())
            for (piece in art!!.map { it as String }.filter(artName::matches)) {
                val places = listOf("assets/study", "assets/objects", "assets/organisms", "assets/world",
                    "res/drawable-nodpi")
                assertTrue("$id shows a missing picture $piece", places.any { File(main, "$it/$piece.webp").isFile })
            }
        }
    }

    /** Right-to-left text reverses 8 + 5 = 13 and turns 3 > 2 around, unless they are isolated. */
    @Test
    fun arithmeticReadsFromLeftToRight() {
        val loose = Regex("""\d\s*[+×÷=<>−]|[+×÷=<>−]\s*\d""")
        for ((id, rawUnit) in root) {
            val unit = rawUnit as Map<*, *>
            val lines = listOf("title", "explanation", "diagram", "caption").map { unit[it] as String }
            for (line in lines) assertFalse("$id: $line", loose.containsMatchIn(line.replace(isolated, "")))
        }
        for ((id, card) in cards()) {
            for (field in listOf("title", "subtitle", "detail")) {
                val line = card[field] as? String ?: continue
                assertFalse("$id: $line", loose.containsMatchIn(line.replace(isolated, "")))
            }
            if (card["ltr"] != true) for (piece in (card["art"] as List<*>).map { it as String }) {
                assertFalse("$id: $piece", !artName.matches(piece) && loose.containsMatchIn(piece.replace(isolated, "")))
            }
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun cards() = root.flatMap { (id, unit) ->
        ((unit as Map<String, Any?>)["cards"] as? List<Map<String, Any?>>).orEmpty().map { id to it }
    }

    /** Minimal strict JSON reader so JVM tests do not rely on Android's stubbed org.json. */
    private class JsonReader(private val input: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWhitespace()
            return when (val ch = input[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> { pos += 4; true }
                'f' -> { pos += 5; false }
                'n' -> { pos += 4; null }
                else -> error("Unexpected character '$ch' at $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // '{'
            skipWhitespace()
            val map = linkedMapOf<String, Any?>()
            if (input[pos] == '}') { pos++; return map }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                check(input[pos++] == ':')
                map[key] = parseValue()
                skipWhitespace()
                when (input[pos++]) {
                    ',' -> continue
                    '}' -> return map
                    else -> error("Expected ',' or '}' at ${pos - 1}")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            pos++ // '['
            skipWhitespace()
            val list = mutableListOf<Any?>()
            if (input[pos] == ']') { pos++; return list }
            while (true) {
                list += parseValue()
                skipWhitespace()
                when (input[pos++]) {
                    ',' -> continue
                    ']' -> return list
                    else -> error("Expected ',' or ']' at ${pos - 1}")
                }
            }
        }

        private fun parseString(): String {
            check(input[pos++] == '"')
            val out = StringBuilder()
            while (true) {
                when (val ch = input[pos++]) {
                    '"' -> return out.toString()
                    '\\' -> out.append(when (val esc = input[pos++]) {
                        '"', '\\', '/' -> esc
                        'b' -> '\b'
                        'f' -> '\u000C'
                        'n' -> '\n'
                        'r' -> '\r'
                        't' -> '\t'
                        'u' -> {
                            val hex = input.substring(pos, pos + 4)
                            pos += 4
                            hex.toInt(16).toChar()
                        }
                        else -> error("Unsupported escape \\$esc at ${pos - 1}")
                    })
                    else -> out.append(ch)
                }
            }
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }
    }
}
