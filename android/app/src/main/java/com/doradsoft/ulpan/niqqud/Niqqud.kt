package com.doradsoft.ulpan.niqqud

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import java.io.Serializable

// Coordinates are in a 100 × 100 writing square, without RTL mirroring.
// The carrier occupies x = 32..68 and y = 21..55.
internal data class Point(val x: Float, val y: Float) : Serializable
internal typealias Stroke = List<Point>
private fun point(x: Int, y: Int) = Point(x.toFloat(), y.toFloat())
private fun dot(x: Int, y: Int) = listOf(point(x, y))
private fun bar(left: Int, right: Int, y: Int) = listOf(point(left, y), point(right, y))
private fun stem(x: Int) = listOf(point(x, 69), point(x, 85))
private fun sheva(x: Int) = listOf(dot(x, 69), dot(x, 85))
private fun segol(x: Int) = listOf(dot(x - 10, 69), dot(x + 10, 69), dot(x, 85))

/** Use one source of truth for the names, readings, printed marks, hints and letter targets.
 * U+05BC represents shuruk only on the appropriate vav. Keep dagesh on all other letters.
 */
internal enum class Mark(val code: Char, val label: Reading, val model: List<Stroke>) {
    PATAH('ַ', Reading("פ|תח", "pˈa|taχ"), listOf(bar(33, 67, 73))),
    QAMATS('ָ', Reading("ק|מץ", "ka|mˈats"), listOf(bar(33, 67, 69), stem(50))),
    HIRIQ('ִ', Reading("חי|ריק", "χi|ʁˈik"), listOf(dot(50, 73))),
    TSERE('ֵ', Reading("צי|רי", "tse|ʁˈe"), listOf(dot(40, 73), dot(60, 73))),
    SEGOL('ֶ', Reading("ס|גול", "se|ɡˈol"), segol(50)),
    HOLAM('ֹ', Reading("חו|לם", "χo|lˈam"), listOf(dot(32, 10))),
    SHEVA('ְ', Reading("שווא", "ʃvˈa"), sheva(50)),
    QUBUTS('ֻ', Reading("קי|בוץ", "ki|bˈuts"), listOf(dot(36, 64), dot(50, 76), dot(64, 88))),
    SHURUK('ּ', Reading("שו|רוק", "ʃu|ʁˈuk"), listOf(dot(41, 38))),
    HATAF_PATAH('ֲ', Reading("ח|טף פ|תח", "χa|tˈaf pˈa|taχ"), listOf(bar(22, 54, 73)) + sheva(70)),
    HATAF_SEGOL('ֱ', Reading("ח|טף ס|גול", "χa|tˈaf se|ɡˈol"), segol(36) + sheva(70)),
    HATAF_QAMATS('ֳ', Reading("ח|טף ק|מץ", "χa|tˈaf ka|mˈats"),
        listOf(bar(22, 54, 69), stem(38)) + sheva(70)),
}

internal fun niqqudMarks(level: Difficulty): List<Mark> = Mark.entries.take(when (level) {
    Difficulty.BABY -> error("Niqqud starts at קטנים")
    Difficulty.LITTLE -> 6
    Difficulty.BIG -> 9
    Difficulty.TEEN -> 12
})
