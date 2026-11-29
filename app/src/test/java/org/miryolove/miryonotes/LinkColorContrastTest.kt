package org.miryolove.miryonotes

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.miryolove.miryonotes.ui.theme.LinkBlueDark
import org.miryolove.miryonotes.ui.theme.LinkBlueLight
import org.miryolove.miryonotes.ui.theme.PaperDark
import org.miryolove.miryonotes.ui.theme.PaperLight

/**
 * Links must stay readable in both themes: WCAG AA (4.5:1) contrast against the note
 * background, and a clearly different colour in dark mode.
 */
class LinkColorContrastTest {

    private fun channel(value: Float): Double {
        val c = value.toDouble()
        return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
    }

    private fun luminance(color: Color): Double =
        0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)

    private fun contrast(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        val lighter = maxOf(la, lb)
        val darker = minOf(la, lb)
        return (lighter + 0.05) / (darker + 0.05)
    }

    @Test
    fun lightThemeLinkIsReadable() {
        val ratio = contrast(LinkBlueLight, PaperLight)
        assertTrue("Light link contrast is $ratio", ratio >= 4.5)
    }

    @Test
    fun darkThemeLinkIsReadable() {
        val ratio = contrast(LinkBlueDark, PaperDark)
        assertTrue("Dark link contrast is $ratio", ratio >= 4.5)
    }

    @Test
    fun themesUseDifferentLinkColours() {
        assertNotEquals(LinkBlueLight, LinkBlueDark)
    }

    @Test
    fun linkColourIsBlueInLightTheme() {
        assertTrue(LinkBlueLight.blue > LinkBlueLight.red)
        assertTrue(LinkBlueLight.blue > LinkBlueLight.green)
        assertEquals(1f, LinkBlueLight.alpha)
    }
}
