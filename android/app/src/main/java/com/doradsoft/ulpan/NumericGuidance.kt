package com.doradsoft.ulpan

/** Describe the current value. The arrow and accessible action point toward the correction. */
internal enum class NumericGuidance(val label: String, val arrow: String, val action: String) {
    TOO_LOW("נמוך מדי", "↑", "הזיזו למעלה"),
    TOO_HIGH("גבוה מדי", "↓", "הזיזו למטה");

    val text get() = "$label $arrow"
    fun describe(current: String) = "$current, $label, $action"
}

internal fun numericGuidance(current: Int?, target: Int): NumericGuidance? = when {
    current == null || current == target -> null
    current < target -> NumericGuidance.TOO_LOW
    else -> NumericGuidance.TOO_HIGH
}
