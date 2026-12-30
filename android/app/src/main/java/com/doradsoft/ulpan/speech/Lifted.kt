package com.doradsoft.ulpan.speech

/**
 * The thing in the hand, or the one that was dropped last. Its name is read when it is lifted, and its drop does not read it again.
 * Keep in sync with SwiftUI.
 */
internal class Lifted {
    var reading: Reading? = null
    private var dropping = false

    fun drop(act: () -> Unit) {
        val before = dropping
        dropping = true
        try {
            act()
        } finally {
            dropping = before
        }
    }

    /** What is still to be read of [lines]. */
    fun rest(lines: List<Reading>) = if (dropping) lines.filter { it.text != reading?.text } else lines
}
