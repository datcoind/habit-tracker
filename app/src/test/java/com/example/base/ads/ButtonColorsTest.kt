package com.example.base.ads

import org.junit.Assert.assertEquals
import org.junit.Test

class ButtonColorsTest {
    private val primary = 0xFFEC5B13.toInt()
    private val white = 0xFFFFFFFF.toInt()
    private val validColors = mapOf("#123456" to 0xFF123456.toInt(), "white" to white)
    private fun parse(value: String) = validColors[value]
        ?: throw IllegalArgumentException("Unknown color")

    @Test fun invalidRemoteColorsUseReadableFallbacks() {
        val colors = ButtonConfig(startColor = "bad", endColor = "", textColor = "#XYZ", strokeColor = "bad")
            .resolveColors(::parse)
        assertEquals(ButtonColors(primary, primary, white, primary), colors)
    }

    @Test fun validRemoteColorsRemainUnchanged() {
        val colors = ButtonConfig(startColor = "#123456", endColor = "white", textColor = "#123456", strokeColor = "white")
            .resolveColors(::parse)
        assertEquals(ButtonColors(0xFF123456.toInt(), white, 0xFF123456.toInt(), white), colors)
    }

    @Test fun invalidEndAndStrokeUseTheResolvedStartColor() {
        val colors = ButtonConfig(startColor = "#123456", endColor = "bad", strokeColor = "bad")
            .resolveColors(::parse)
        assertEquals(0xFF123456.toInt(), colors.end)
        assertEquals(colors.start, colors.stroke)
    }

    @Test fun surroundingWhitespaceDoesNotInvalidateAColor() {
        val colors = ButtonConfig(startColor = "  #123456  ").resolveColors(::parse)
        assertEquals(0xFF123456.toInt(), colors.start)
    }
}
