package com.doradsoft.ulpan.boards

import com.doradsoft.ulpan.Difficulty
import org.json.JSONObject
import kotlin.random.Random

internal data class ArrowEntry(val at: Int, val down: Boolean, val word: String, val clue: String, val art: String)

internal class ArrowGrid(val side: Int, val entries: List<ArrowEntry>) {
    val clues = entries.map { it.at }
    val runs = entries.map { entry ->
        require(entry.at in 0 until side * side && entry.word.isNotEmpty())
        if (entry.down) require(entry.at / side + entry.word.length < side)
        else require(entry.at % side >= entry.word.length)
        entry.word.indices.map { entry.at + (it + 1) * if (entry.down) side else -1 }
    }
    val owners = List(side * side) { cell -> runs.indices.filter { cell in runs[it] } }
    val expected = buildMap<Int, Char> {
        require(clues.isNotEmpty() && clues.distinct().size == clues.size)
        for ((id, cells) in runs.withIndex()) {
            for ((index, cell) in cells.withIndex()) {
                require(cell !in clues)
                val letter = this@ArrowGrid.entries[id].word[index]
                val previous = put(cell, letter)
                require(previous == null || previous == letter)
            }
        }
    }
}

internal class ArrowCrosswords(val boards: List<ArrowGrid>) {
    fun deal(level: Difficulty, random: Random): List<ArrowCrosswordRound> {
        val side = if (level == Difficulty.TEEN) 7 else 6
        return boards.filter { it.side == side }.shuffled(random).take(3).map(::ArrowCrosswordRound)
    }

    companion object {
        fun parse(json: String): ArrowCrosswords {
            val boards = JSONObject(json).getJSONArray("boards")
            return ArrowCrosswords(List(boards.length()) { i ->
                val board = boards.getJSONObject(i)
                val entries = board.getJSONArray("entries")
                ArrowGrid(board.getInt("size"), List(entries.length()) { id ->
                    val entry = entries.getJSONObject(id)
                    ArrowEntry(entry.getInt("at"), entry.getBoolean("down"), entry.getString("word"),
                        entry.getString("clue"), entry.getString("art"))
                })
            })
        }
    }
}
