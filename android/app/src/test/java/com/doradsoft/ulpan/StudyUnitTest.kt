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

    @Test
    fun studyJsonMatchesStudyUnitGamesAndIsComplete() {
        val asset = listOf(
            File("src/main/assets/study.json"),
            File("app/src/main/assets/study.json"),
            File("android/app/src/main/assets/study.json"),
        ).first { it.isFile }

        @Suppress("UNCHECKED_CAST")
        val root = JsonReader(asset.readText()).parseValue() as Map<String, Any?>
        val expectedKeys = studyUnitGames.map { it.name }.toSet()
        assertEquals(expectedKeys, root.keys)
        assertEquals(48, root.size)
        assertTrue(root.keys.all { key -> Game.entries.any { it.name == key } })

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
