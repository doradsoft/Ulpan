package com.doradsoft.ulpan.niqqud

import kotlin.math.abs
import kotlin.math.hypot

private class Part(val points: Stroke) {
    val left = points.minOf { it.x }
    val right = points.maxOf { it.x }
    val top = points.minOf { it.y }
    val bottom = points.maxOf { it.y }
    val x = (left + right) / 2
    val y = (top + bottom) / 2
    val w = right - left
    val h = bottom - top
    val length = points.zipWithNext { a, b -> hypot(a.x - b.x, a.y - b.y) }.sum()
    val dot = w <= 9 && h <= 9 && length <= 32
    val bar = w in 16f..58f && h <= 8 && length <= w * 1.55f
}

// Test the relation between dots so letter size, writing direction and stroke order are free.
private fun vertical(a: Part, b: Part) = a.dot && b.dot &&
    abs(a.y - b.y) >= 9 && abs(a.x - b.x) <= minOf(8f, abs(a.y - b.y) * .55f)

private fun horizontal(a: Part, b: Part) = a.dot && b.dot &&
    abs(a.x - b.x) >= 10 && abs(a.y - b.y) <= minOf(8f, abs(a.x - b.x) * .55f)

private fun qamats(parts: List<Part>): Boolean {
    if (parts.size == 2) {
        val bar = parts.singleOrNull { it.bar } ?: return false
        val foot = parts.first { it !== bar }
        return abs(foot.x - bar.x) <= bar.w * .3f && foot.w <= 10 &&
            foot.top >= bar.y - 5 && foot.top <= bar.y + 19 &&
            foot.bottom - bar.y in 9f..30f && foot.length <= 40
    }
    // Also allow a T written without lifting, including retracing part of its top.
    val t = parts.singleOrNull() ?: return false
    if (t.w !in 16f..58f || t.h !in 10f..32f || t.length > (t.w + t.h) * 2.1f) return false
    // Check the segments as well as vertices, rejecting a V made of just three points.
    fun fits(x: Float, y: Float) = y <= t.top + 6 || abs(x - t.x) <= t.w * .26f
    return t.points.any { it.x == t.left && it.y <= t.top + 5 } &&
        t.points.any { it.x == t.right && it.y <= t.top + 5 } &&
        t.points.all { fits(it.x, it.y) } && t.points.zipWithNext().all { (a, b) ->
            (1..4).all { i -> fits(a.x + (b.x - a.x) * i / 5, a.y + (b.y - a.y) * i / 5) }
        } && t.points.any { it.y <= t.top + 5 && abs(it.x - t.x) < t.w * .25f }
}

private fun segol(parts: List<Part>): Boolean {
    if (parts.size != 3 || parts.any { !it.dot }) return false
    val (a, b, c) = parts.sortedBy { it.x }
    return horizontal(a, c) && b.y >= maxOf(a.y, c.y) + 7 &&
        b.x - a.x >= 4 && c.x - b.x >= 4 && abs((a.x + c.x) / 2 - b.x) < (c.x - a.x) * .3f
}

internal fun Mark.accepts(ink: List<Stroke>): Boolean {
    if (ink.isEmpty() || ink.size > 5 || ink.any { it.isEmpty() }) return false
    val parts = ink.map(::Part).sortedBy { it.x }
    val single = parts.singleOrNull()
    if (this == Mark.HOLAM) return single != null && single.dot && single.x in 12f..49f && single.y in 0f..21f
    if (this == Mark.SHURUK) return single != null && single.dot && single.x in 24f..54f && single.y in 22f..54f
    if (parts.any { it.top < 54 || it.bottom > 100 || it.left < 5 || it.right > 95 }) return false
    if (abs((parts.minOf { it.left } + parts.maxOf { it.right }) / 2 - 50) > 19) return false
    return when (this) {
        Mark.PATAH -> single?.bar == true
        Mark.QAMATS -> qamats(parts)
        Mark.HIRIQ -> single?.dot == true
        Mark.TSERE -> parts.size == 2 && horizontal(parts[0], parts[1])
        Mark.SEGOL -> segol(parts)
        Mark.SHEVA -> parts.size == 2 && vertical(parts[0], parts[1])
        Mark.QUBUTS -> parts.size == 3 && parts.all { it.dot } && parts.zipWithNext().all { (a, b) ->
            b.x - a.x >= 6 && b.y - a.y >= 5 && (b.y - a.y) / (b.x - a.x) in .36f..2.1f
        }
        Mark.HATAF_PATAH, Mark.HATAF_SEGOL, Mark.HATAF_QAMATS -> {
            if (parts.size < 3 || !vertical(parts.last(), parts[parts.size - 2])) return false
            val vowel = parts.dropLast(2)
            if (vowel.maxOf { it.right } + 6 > parts[parts.size - 2].x) return false
            when (this) {
                Mark.HATAF_PATAH -> vowel.singleOrNull()?.bar == true
                Mark.HATAF_SEGOL -> segol(vowel)
                else -> qamats(vowel)
            }
        }
        else -> false
    }
}
