package com.doradsoft.ulpan.science

import android.content.res.AssetManager
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import org.json.JSONObject

/** The exact notation matters, e.g. O on the periodic table and O₂ in the materials deck. */
internal data class SampleArt(val image: String, val description: String) {
    fun label(name: String, symbol: String) =
        "$name, $symbol. $description. דוגמה ב־20 מעלות צלזיוס ובלחץ של אטמוספרה אחת"

    companion object {
        // Keep the small index, never the activity or the whole set of decoded illustrations.
        private var index: Map<String, SampleArt>? = null

        @Synchronized
        fun read(assets: AssetManager, symbol: String): SampleArt {
            val entries = index ?: run {
                val root = assets.open("samples.json").bufferedReader().use { JSONObject(it.readText()) }
                root.keys().asSequence().associateWith { key ->
                    val item = root.getJSONObject(key)
                    SampleArt(item.getString("image"), item.getString("description"))
                }.also { index = it }
            }
            return entries.getValue(symbol)
        }
    }
}

@Composable
internal fun sampleArt(symbol: String): SampleArt {
    val assets = LocalContext.current.assets
    return remember(assets, symbol) { SampleArt.read(assets, symbol) }
}

@Composable
internal fun SampleImage(symbol: String, modifier: Modifier) {
    val assets = LocalContext.current.assets
    val sample = sampleArt(symbol)
    val bitmap = remember(assets, sample.image) {
        assets.open(sample.image).use { checkNotNull(BitmapFactory.decodeStream(it)).asImageBitmap() }
    }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        Image(bitmap, contentDescription = sample.description, modifier = Modifier.size(minOf(maxWidth, maxHeight))
            .testTag("sample-$symbol").background(Color.White.copy(alpha = .8f), CircleShape))
    }
}
