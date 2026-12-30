package com.doradsoft.ulpan.prayer

import com.doradsoft.ulpan.Difficulty
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class SiddurTest {
    private val rites by lazy { File("src/main/assets/siddur.tsv").bufferedReader().useLines(::siddurRites) }

    @Test fun everyBundledRiteHasPointedMorningPrayerAndAWeekdayAmidah() {
        assertEquals(listOf("אשכנז", "ספרד", "עדות המזרח"), rites.map { it.name })
        for (rite in rites) {
            val pages = rite.pages
            val start = rite.opening(Difficulty.BIG)
            val amidah = rite.opening(Difficulty.TEEN)
            assertEquals(pages.indexOfFirst { it.service == "shacharit" }, start)
            assertEquals(pages.indexOfFirst { it.service == "shacharit" && it.title.startsWith("עמידה") }, amidah)
            assertTrue(rite.name, amidah > start)
            assertTrue(rite.name, pages[amidah].text.any { it in '\u05B0'..'\u05BC' })
            assertTrue(pages.none { "\\n" in it.text })
            assertEquals("עמידה · אבות", pages[amidah].title)
            assertEquals(listOf("shacharit", "mincha", "arvit", "bedtime", "meals"),
                rite.services.map { pages[it].service })
            for (i in rite.services) {
                val service = pages[i].service
                val prayers = rite.sections.getValue(service)
                assertEquals(i, prayers.first())
                assertEquals(pages.filter { it.service == service }.map { it.title }.distinct(),
                    prayers.map { pages[it].title }.distinct())
                for (page in prayers.drop(1)) assertNotEquals(pages[page - 1].title, pages[page].title)
            }
        }
    }

    @Test fun riteChangeUsesPrayerAndServiceInsteadOfTransferringPageNumbers() {
        val first = rites.first()
        val other = rites[1]
        val prayers = other.sections.getValue("shacharit")
        val shared = prayers.drop(1).first { index ->
            first.pages.any { it.service == "shacharit" && it.title == other.pages[index].title }
        }
        val original = first.pages.first { it.service == "shacharit" && it.title == other.pages[shared].title }
        assertEquals(shared, other.corresponding(original, Difficulty.BIG))
        assertEquals(prayers.first(), other.corresponding(original.copy(title = "—"), Difficulty.BIG))
        assertEquals(other.opening(Difficulty.TEEN), other.corresponding(original.copy(service = "—"), Difficulty.TEEN))
    }
}
