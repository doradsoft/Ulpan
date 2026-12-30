package com.doradsoft.ulpan.speech

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Main-thread queue for language exercises. Repeated letters, words and purchases are distinct choices. */
internal class ChoiceSpeech(
    private val scope: CoroutineScope,
    private val speak: suspend (Reading) -> Unit,
    private val applaud: suspend (Applause) -> Unit,
) {
    private data class Choice(val lines: List<Reading>, val applause: Applause?)
    private val pending = ArrayDeque<Choice>()
    private var worker: Job? = null
    private var after: (() -> Unit)? = null
    val busy get() = worker?.isActive == true

    fun enqueue(lines: List<Reading>, applause: Applause? = null, previous: Job? = null) {
        // A choice on the new board supersedes its automatic prompt.
        after = null
        pending += Choice(lines, applause)
        if (busy) return
        worker = scope.launch {
            previous?.join()
            while (pending.isNotEmpty()) {
                val choice = pending.removeFirst()
                for (reading in choice.lines) speak(reading)
                choice.applause?.let { applaud(it) }
            }
            worker = null
            val prompt = after
            after = null
            prompt?.invoke()
        }
    }

    fun whenDone(prompt: () -> Unit) {
        if (busy) after = prompt else prompt()
    }

    fun stop() {
        worker?.cancel()
        worker = null
        pending.clear()
        after = null
    }
}
