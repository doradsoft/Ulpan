package com.doradsoft.ulpan.counting

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.Body

/** Keep the dot area fixed while the spoken numeral grows. Both games offer at most eight. */
@Composable
internal fun CountableNumber(
    value: Int, color: Color, modifier: Modifier = Modifier, speaking: Boolean = false,
) {
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val stacked = maxHeight >= maxWidth * .9f
        val numeral = @Composable {
            BasicText(value.toString(), maxLines = 1,
                autoSize = TextAutoSize.StepBased(12.sp, if (speaking) 56.sp else 42.sp),
                style = TextStyle(color = color, fontFamily = Body, fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center))
        }
        if (stacked) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { numeral() }
                CountingDots(value, color, Modifier.weight(1f).fillMaxWidth())
            }
        } else {
            Row(Modifier.widthIn(max = 176.dp).fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(.34f), contentAlignment = Alignment.Center) { numeral() }
                CountingDots(value, color, Modifier.weight(.66f).fillMaxHeight())
            }
        }
    }
}

@Composable
private fun CountingDots(value: Int, color: Color, modifier: Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        // Reserve a four-by-two grid even for one dot so dot size never gives away the answer.
        val cell = minOf(maxWidth / 4, maxHeight / 2, 26.dp)
        val columns = if (value <= 4) value else (value + 1) / 2
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            for (start in 0 until value step columns) {
                Row {
                    repeat(minOf(columns, value - start)) {
                        Box(Modifier.size(cell), contentAlignment = Alignment.Center) {
                            Box(Modifier.size(cell * .68f).background(color, CircleShape).testTag("quantity-dot"))
                        }
                    }
                }
            }
        }
    }
}
