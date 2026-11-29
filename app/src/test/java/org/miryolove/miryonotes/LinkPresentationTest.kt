package org.miryolove.miryonotes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.miryolove.miryonotes.util.LinkEditing
import org.miryolove.miryonotes.util.LinkPresenter

/** Reading view (Markdown collapsed) and the note text produced by the link editor. */
class LinkPresentationTest {

    @Test
    fun notesWithoutLinksAreShownAsIs() {
        val presentation = LinkPresenter.present("Просто текст без ссылок")
        assertEquals("Просто текст без ссылок", presentation.text)
        assertTrue(presentation.links.isEmpty())
    }

    @Test
    fun plainLinksKeepEveryCharacter() {
        val note = "Сайт https://miryolove.org и всё"
        val presentation = LinkPresenter.present(note)
        assertEquals(note, presentation.text)
        val link = presentation.links.single()
        assertEquals("https://miryolove.org", link.label)
        assertEquals("https://miryolove.org", link.address)
        assertEquals(note.indexOf("https"), link.displayStart)
        assertEquals(note.indexOf("https") + "https://miryolove.org".length, link.displayEnd)
    }

    @Test
    fun markdownLinkIsCollapsedToItsLabel() {
        val note = "Сайт [MiryoLove](https://miryolove.org) и всё"
        val presentation = LinkPresenter.present(note)
        assertEquals("Сайт MiryoLove и всё", presentation.text)

        val link = presentation.links.single()
        assertEquals("MiryoLove", link.label)
        assertEquals("https://miryolove.org", link.address)
        assertEquals("https://miryolove.org", link.target)
        assertTrue(link.markdown)
        assertEquals("Сайт ".length, link.displayStart)
        assertEquals("Сайт MiryoLove".length, link.displayEnd)
        assertEquals(note.indexOf('['), link.sourceStart)
        assertEquals(note.indexOf(')') + 1, link.sourceEnd)
    }

    @Test
    fun displayAndSourceOffsetsStaySeparateWithSeveralLinks() {
        val note = "[A](https://a.example) и [B](https://b.example)"
        val presentation = LinkPresenter.present(note)
        assertEquals("A и B", presentation.text)
        assertEquals(2, presentation.links.size)

        val first = presentation.links[0]
        val second = presentation.links[1]
        assertEquals("A", presentation.text.substring(first.displayStart, first.displayEnd))
        assertEquals("B", presentation.text.substring(second.displayStart, second.displayEnd))
        assertEquals("[A](https://a.example)", note.substring(first.sourceStart, first.sourceEnd))
        assertEquals("[B](https://b.example)", note.substring(second.sourceStart, second.sourceEnd))
    }

    @Test
    fun unicodeMarkdownLabelIsCollapsed() {
        val note = "[Мой сайт](https://пример.рф/путь)"
        val presentation = LinkPresenter.present(note)
        assertEquals("Мой сайт", presentation.text)
        assertEquals("Мой сайт", presentation.links.single().label)
        assertEquals("https://пример.рф/путь", presentation.links.single().address)
    }

    @Test
    fun urlEditOfPlainLinkKeepsItPlain() {
        val link = LinkPresenter.present("Сайт https://old.example").links.single()
        assertEquals("https://new.example", LinkEditing.snippet(link, link.label, "https://new.example"))
    }

    @Test
    fun labelEditOfPlainLinkProducesMarkdown() {
        val link = LinkPresenter.present("Сайт https://miryolove.org").links.single()
        assertEquals(
            "[MiryoLove](https://miryolove.org)",
            LinkEditing.snippet(link, "MiryoLove", "https://miryolove.org")
        )
    }

    @Test
    fun editOfMarkdownLinkKeepsMarkdown() {
        val link = LinkPresenter.present("[MiryoLove](https://miryolove.org)").links.single()
        assertEquals(
            "[Сайт](https://miryolove.org)",
            LinkEditing.snippet(link, "Сайт", "https://miryolove.org")
        )
    }

    @Test
    fun emptyLabelFallsBackToTheAddress() {
        val link = LinkPresenter.present("[MiryoLove](https://miryolove.org)").links.single()
        assertEquals("https://miryolove.org", LinkEditing.snippet(link, "   ", "https://miryolove.org"))
    }

    @Test
    fun labelEqualToAddressStaysPlain() {
        val link = LinkPresenter.present("https://miryolove.org").links.single()
        assertEquals(
            "https://miryolove.org",
            LinkEditing.snippet(link, "https://miryolove.org", "https://miryolove.org")
        )
    }

    @Test
    fun squareBracketsInLabelAreEscaped() {
        val link = LinkPresenter.present("https://miryolove.org").links.single()
        assertEquals(
            "[(черновик)](https://miryolove.org)",
            LinkEditing.snippet(link, "[черновик]", "https://miryolove.org")
        )
    }

    @Test
    fun addressWithSpacesIsWrappedInAngleBrackets() {
        val link = LinkPresenter.present("https://miryolove.org").links.single()
        assertEquals(
            "[Док](<https://example.com/a b>)",
            LinkEditing.snippet(link, "Док", "https://example.com/a b")
        )
    }

    @Test
    fun editedSnippetReplacesOnlyTheLinkRange() {
        val note = "До [MiryoLove](https://miryolove.org) после"
        val link = LinkPresenter.present(note).links.single()
        val snippet = LinkEditing.snippet(link, "Сайт", "https://example.com")
        val updated = note.replaceRange(link.sourceStart, link.sourceEnd, snippet)
        assertEquals("До [Сайт](https://example.com) после", updated)

        val again = LinkPresenter.present(updated)
        assertEquals("До Сайт после", again.text)
        assertEquals("https://example.com", again.links.single().target)
    }

    @Test
    fun validationRejectsEmptyAndMultilineAddresses() {
        assertNull(LinkEditing.validate("https://miryolove.org"))
        assertEquals("Адрес ссылки не может быть пустым", LinkEditing.validate("   "))
        assertEquals("Адрес должен быть одной строкой", LinkEditing.validate("https://a.example\nb"))
    }
}
