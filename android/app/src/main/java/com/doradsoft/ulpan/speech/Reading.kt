package com.doradsoft.ulpan.speech

import com.doradsoft.ulpan.Difficulty

/** Matching syllable boundaries in the display spelling and the voice's stressed IPA. */
class Reading(spelling: String, pronunciation: String, val cue: String? = null, val speaker: String = "noa") {
    val text = spelling.replace("|", "")
    val ipa = pronunciation.replace("|", "")
    val syllables = ranges(spelling)
    val sounds = ranges(pronunciation)
    // Preserve the voice model's syllable timings. Only the visible selection changes.
    val words by lazy { ranges(text) }

    internal fun highlightAt(index: Int, level: Difficulty): IntRange {
        val syllable = syllables[index]
        return if (level >= Difficulty.BIG) words.first { syllable.first in it } else syllable
    }

    /** One word of the line as its own utterance, so that it is heard whole and without the line's intonation. */
    internal fun word(index: Int): Reading {
        fun part(text: String, parts: List<IntRange>) = marked(text, parts).split(' ')[index].trim { it in ".,!?;:" }
        return Reading(part(text, syllables), part(ipa, sounds), speaker = speaker)
    }

    /** A line of one word is already read whole. */
    internal fun eachWord(): List<Reading> = if (words.size < 2) emptyList() else words.indices.map(::word)

    // A round may build its readings again whenever it draws. Equal ones share a prepared clip, and do not restart the voice.
    override fun equals(other: Any?) = other is Reading && text == other.text && ipa == other.ipa && cue == other.cue &&
        speaker == other.speaker && syllables == other.syllables && sounds == other.sounds

    override fun hashCode() = 31 * (31 * text.hashCode() + ipa.hashCode()) + speaker.hashCode()

    init {
        require(syllables.isNotEmpty() && syllables.size == sounds.size)
    }

    private fun ranges(marked: String): List<IntRange> {
        var index = 0
        val result = mutableListOf<IntRange>()
        for (part in marked.split(' ')) {
            for (syllable in part.split('|')) {
                require(syllable.isNotEmpty())
                result += index until index + syllable.length
                index += syllable.length
            }
            index++ // Word separator
        }
        return result
    }
}

/** Frame offsets in the final PCM stream, including any leading silence and pauses. */
class SpeechClip(val pcm: ShortArray, val spans: List<IntRange>) {
    fun syllableAt(sample: Int): Int? = spans.indexOfFirst { sample in it }.takeIf { it >= 0 }
}

private fun marked(text: String, parts: List<IntRange>) = parts.withIndex().joinToString("") { (i, part) ->
    (if (i == 0) "" else if (parts[i - 1].last + 1 == part.first) "|" else " ") + text.substring(part)
}

/** One phrase after another, as a single line that is read and highlighted together. */
internal operator fun Reading.plus(next: Reading): Reading {
    require(speaker == next.speaker)
    return Reading("${marked(text, syllables)} ${marked(next.text, next.syllables)}",
        "${marked(ipa, sounds)} ${marked(next.ipa, next.sounds)}", speaker = speaker)
}

/** The phrase with one more syllable at its start, such as ב before a time. */
internal fun Reading.after(letter: String, sound: String): Reading =
    Reading("$letter|${marked(text, syllables)}", "$sound|${marked(ipa, sounds)}", speaker = speaker)
