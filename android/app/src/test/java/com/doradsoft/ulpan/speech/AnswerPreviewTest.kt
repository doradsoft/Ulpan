package com.doradsoft.ulpan.speech

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class AnswerPreviewTest {
    private val assets = File("src/main/assets")
    private val answers = AnswerReadings { assets.resolve(it).readText() }

    @Test fun everyWrittenQuizOptionHasAnOfflineReadingRegardlessOfCorrectness() {
        val labels = assets.listFiles()!!.filter {
            it.name.startsWith("quiz_") && it.name.endsWith(".tsv") && it.name != "quiz_readings.tsv"
        }.flatMap { file ->
            file.readLines().map { it.split('\t') }.filter { it.last() != "dots" }
                .flatMap { listOf(it[6]) + it[7].split('|') }
        }.toSet()
        assertTrue(labels.size > 300)
        for (label in labels) {
            val voice = answers.resolve(label)
            assertNotNull(label, voice)
            assertEquals(label, voice!!.text)
            assertTrue(label, voice.ipa.isNotBlank())
        }
        assertNull(answers.resolve("___"))
    }

    @Test fun allLabelAndDateRowsAreReadableWithoutAQuestionOrAnswerKey() {
        for (line in assets.resolve("answer_labels.tsv").readLines()) {
            val (key, text, ipa) = line.split('\t')
            val reading = answers.resolve(key)!!
            assertEquals(text, reading.text)
            assertEquals(ipa, reading.ipa)
        }
        for (name in listOf("first_zion", "chief_rabbis")) {
            for (line in assets.resolve("$name.tsv").readLines()) {
                val date = line.split('\t')[1]
                assertNotNull(date, answers.resolve(date))
            }
        }
        assertEquals("דרגה עשר", answers.resolve("דרגה 10")!!.text)
        assertEquals("גדול מ־", answers.resolve(">")!!.text)
        assertEquals("קטן מ־", answers.resolve("<")!!.text)
    }

    @Test fun generatedNumbersIncludeZeroLargeTotalsAndMinuteAbbreviations() {
        assertEquals("אפס", answers.resolve("0")!!.text)
        assertEquals("מינוס שתים עשרה", answers.resolve("-12")!!.text)
        assertEquals("תשע מאות תשעים ותשע", answers.resolve("999")!!.text)
        assertNull(answers.resolve("1000"))
        for (actor in listOf("דוד", "אורי", "יוסף", "יעקב", "מאיר", "יואל")) {
            assertEquals("$actor שתי דקות", answers.resolve("$actor · 2 דק׳")!!.text)
            assertEquals("$actor עשרים וחמש דקות", answers.resolve("$actor · 25 דק׳")!!.text)
        }
    }
}
