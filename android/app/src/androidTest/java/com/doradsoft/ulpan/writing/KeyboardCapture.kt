package com.doradsoft.ulpan.writing

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.test.platform.app.InstrumentationRegistry

internal fun SemanticsNodeInteraction.captureKeys(language: String) {
    if (InstrumentationRegistry.getArguments().getString("captureKeys") != "true") return
    val image = captureToImage().asAndroidBitmap()
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    context.openFileOutput("keys-$language.png", Context.MODE_PRIVATE).use {
        check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
    }
}
