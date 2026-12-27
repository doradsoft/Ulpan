package com.doradsoft.ulpan

import android.content.res.AssetManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.science.illustration
import org.json.JSONObject

/** Only reviewed forms can match. Never infer a prefix, a plural, or the contents of a blank. */
internal class WordArt(private val entries: Map<String, String>) {
    fun prompt(text: String): List<String> {
        val plain = text.replace(marks, "").trim()
        entries[plain]?.let { return listOf(it) }
        return word.findAll(plain).mapNotNull { entries[it.value] }.distinct().take(2).toList()
    }

    fun answers(choices: List<String>): List<String> {
        if (choices.any { it.length > 30 }) return emptyList()
        return choices.map { prompt(it).firstOrNull() ?: return emptyList() }
    }

    companion object {
        private val marks = Regex("[|\\p{M}]")
        private val word = Regex("[א-ת]+")

        fun load(assets: AssetManager): WordArt {
            val data = JSONObject(assets.open("word_art.json").bufferedReader().use { it.readText() })
            return WordArt(data.keys().asSequence().associateWith { data.getString(it) })
        }
    }
}

internal class WordPictures(val prompt: List<ImageBitmap>, val answers: List<ImageBitmap>)

/** Share one decode between repeated illustrations and all of the counters on a board. */
@Composable
internal fun rememberWordPictures(text: String, choices: List<String> = emptyList()): WordPictures {
    val assets = LocalContext.current.assets
    val art = remember(assets) { WordArt.load(assets) }
    return remember(art, text, choices) {
        val prompt = art.prompt(text)
        val answers = art.answers(choices)
        val images = (prompt + answers).distinct().associateWith(assets::illustration)
        val options = answers.mapNotNull { images[it] }
        WordPictures(prompt.mapNotNull { images[it] }, if (options.size == answers.size) options else emptyList())
    }
}

/** Decorative reinforcement. The visible text and its existing speech remain the accessible label. */
@Composable
internal fun WordImages(images: List<ImageBitmap>, side: Dp, modifier: Modifier = Modifier) {
    if (images.isEmpty()) return
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (image in images) Image(image, null, Modifier.size(side).testTag("word-picture"))
    }
}
