package com.example.base.ads

internal data class ButtonColors(
    val start: Int,
    val end: Int,
    val text: Int,
    val stroke: Int
)

/** Resolve remote colors independently so one invalid value cannot crash the screen. */
internal fun ButtonConfig.resolveColors(parseColor: (String) -> Int): ButtonColors {
    fun resolve(value: String, fallback: Int) =
        runCatching { parseColor(value.trim()) }.getOrDefault(fallback)

    val start = resolve(startColor, 0xFFEC5B13.toInt())
    return ButtonColors(
        start = start,
        end = resolve(endColor, start),
        text = resolve(textColor, 0xFFFFFFFF.toInt()),
        stroke = resolve(strokeColor, start)
    )
}
