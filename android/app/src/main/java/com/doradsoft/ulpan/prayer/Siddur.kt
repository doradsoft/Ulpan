package com.doradsoft.ulpan.prayer

import com.doradsoft.ulpan.Difficulty

internal data class SiddurPage(
    val service: String,
    val serviceName: String,
    val title: String,
    val text: String,
)

/** Page indices are local to each rite. Navigation follows the source's order. */
internal class SiddurRite(val id: String, val name: String, val pages: List<SiddurPage>) {
    val services = pages.indices.filter { pages[it].service != pages.getOrNull(it - 1)?.service }
    val sections = pages.indices.filter {
        val previous = pages.getOrNull(it - 1)
        previous == null || previous.service != pages[it].service || previous.title != pages[it].title
    }.groupBy { pages[it].service }

    fun opening(level: Difficulty): Int {
        val morning = sections["shacharit"] ?: return 0
        return if (level == Difficulty.TEEN) {
            morning.firstOrNull { pages[it].title.startsWith("עמידה") } ?: morning.first()
        } else morning.first()
    }

    fun corresponding(previous: SiddurPage, level: Difficulty): Int {
        val prayers = sections[previous.service] ?: return opening(level)
        return prayers.firstOrNull { pages[it].title == previous.title } ?: prayers.first()
    }
}

internal fun siddurRites(lines: Sequence<String>): List<SiddurRite> {
    val names = linkedMapOf<String, String>()
    val pages = mutableMapOf<String, MutableList<SiddurPage>>()
    for (line in lines) {
        val fields = line.split('\t', limit = 6)
        require(fields.size == 6 && fields.none { it.isBlank() })
        val id = fields[0]
        names[id] = fields[1]
        pages.getOrPut(id) { mutableListOf() }.add(
            SiddurPage(fields[2], fields[3], fields[4], fields[5].replace("\\n", "\n"))
        )
    }
    require(names.isNotEmpty())
    return names.map { (id, name) -> SiddurRite(id, name, pages.getValue(id)) }
}
