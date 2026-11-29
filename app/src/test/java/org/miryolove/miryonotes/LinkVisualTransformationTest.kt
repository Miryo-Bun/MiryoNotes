package org.miryolove.miryonotes

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.input.OffsetMapping
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.miryolove.miryonotes.ui.components.LinkVisualTransformation

/**
 * The highlighting must be purely visual: same characters, same offsets, so the cursor and the
 * selection cannot jump while the user types next to or inside a link.
 */
class LinkVisualTransformationTest {

    private val transformation = LinkVisualTransformation(Color(0xFF1257B8))

    @Test
    fun textIsNotModified() {
        val original = "Открой https://miryolove.org и напиши hi@miryolove.org"
        val result = transformation.filter(AnnotatedString(original))
        assertEquals(original, result.text.text)
    }

    @Test
    fun offsetsAreIdentity() {
        val original = "Ссылка https://miryolove.org, конец"
        val result = transformation.filter(AnnotatedString(original))
        assertEquals(OffsetMapping.Identity, result.offsetMapping)
        for (index in 0..original.length) {
            assertEquals(
                IndexedValue(index, index),
                IndexedValue(
                    index,
                    result.offsetMapping.originalToTransformed(index)
                )
            )
            assertEquals(index, result.offsetMapping.transformedToOriginal(index))
        }
    }

    @Test
    fun linksGetUnderlinedAndColoured() {
        val original = "a https://miryolove.org b"
        val result = transformation.filter(AnnotatedString(original))
        val spans = result.text.spanStyles
        assertTrue("expected at least one link span", spans.isNotEmpty())

        val linkStart = original.indexOf("https")
        val linkEnd = linkStart + "https://miryolove.org".length
        val span = spans.first { it.start == linkStart && it.end == linkEnd }
        assertEquals(Color(0xFF1257B8), span.item.color)
        assertEquals(TextDecoration.Underline, span.item.textDecoration)
    }

    @Test
    fun plainTextHasNoSpans() {
        val result = transformation.filter(AnnotatedString("Просто текст без ссылок"))
        assertTrue(result.text.spanStyles.isEmpty())
    }

    @Test
    fun sameTextReusesCachedResult() {
        val original = "https://miryolove.org"
        val first = transformation.filter(AnnotatedString(original))
        val second = transformation.filter(AnnotatedString(original))
        assertSame(first, second)
    }

    @Test
    fun differentColourProducesDifferentTransformation() {
        val other = LinkVisualTransformation(Color(0xFF8AB4F8))
        assertTrue(transformation != other)
        assertEquals(transformation, LinkVisualTransformation(Color(0xFF1257B8)))
    }
}
