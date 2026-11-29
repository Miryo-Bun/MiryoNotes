package org.miryolove.miryonotes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.miryolove.miryonotes.util.LinkDetector
import org.miryolove.miryonotes.util.LinkKind

class LinkDetectorTest {

    private fun single(text: String) = LinkDetector.detect(text).single()

    private fun assertNoLinks(text: String) {
        val found = LinkDetector.detect(text)
        assertTrue("Expected no links in <$text> but got $found", found.isEmpty())
    }

    @Test
    fun detectsHttpsUrlWithPathQueryAndAnchor() {
        val text = "Документация: https://example.com/docs/page?q=1&b=2#part-3"
        val link = single(text)
        assertEquals(LinkKind.WEB, link.kind)
        assertEquals("https://example.com/docs/page?q=1&b=2#part-3", link.text)
        assertEquals("https://example.com/docs/page?q=1&b=2#part-3", link.target)
        assertEquals(text.indexOf("https"), link.start)
        assertEquals(text.length, link.end)
    }

    @Test
    fun detectsHttpAndKeepsIt() {
        val link = single("http://miryolove.org")
        assertEquals("http://miryolove.org", link.target)
    }

    @Test
    fun detectsWwwAndAddsHttps() {
        val link = single("сайт www.miryolove.org в сети")
        assertEquals("www.miryolove.org", link.text)
        assertEquals("https://www.miryolove.org", link.target)
    }

    @Test
    fun detectsBareDomain() {
        val link = single("miryolove.org")
        assertEquals(LinkKind.WEB, link.kind)
        assertEquals("https://miryolove.org", link.target)
    }

    @Test
    fun detectsCyrillicDomain() {
        val link = single("сайт проекта: пример.рф")
        assertEquals("пример.рф", link.text)
        assertEquals("https://пример.рф", link.target)
    }

    @Test
    fun detectsDomainWithPortAndPath() {
        val link = single("сервер на localhost.ru:8080/admin")
        assertEquals("localhost.ru:8080/admin", link.text)
    }

    @Test
    fun stripsSentencePunctuationAfterUrl() {
        assertEquals("https://example.com", single("Открой https://example.com.").text)
        assertEquals("https://example.com", single("Открой https://example.com, потом").text)
        assertEquals("https://example.com", single("Открой https://example.com; потом").text)
        assertEquals("https://example.com", single("Открой https://example.com!").text)
        assertEquals("https://example.com", single("Открой https://example.com?").text)
        assertEquals("https://example.com", single("Открой https://example.com…").text)
        assertEquals("https://example.com", single("Открой \"https://example.com\"").text)
        assertEquals("https://example.com", single("Открой «https://example.com»").text)
    }

    @Test
    fun stripsOnlyUnbalancedClosingBracket() {
        assertEquals("https://example.com/wiki", single("(см. https://example.com/wiki)").text)
        assertEquals(
            "https://en.wikipedia.org/wiki/Foo_(bar)",
            single("https://en.wikipedia.org/wiki/Foo_(bar)").text
        )
    }

    @Test
    fun detectsEmail() {
        val link = single("Пишите на hello@miryolove.org пожалуйста")
        assertEquals(LinkKind.EMAIL, link.kind)
        assertEquals("hello@miryolove.org", link.text)
        assertEquals("mailto:hello@miryolove.org", link.target)
    }

    @Test
    fun detectsEmailInsideSentenceWithDot() {
        assertEquals("hi@example.com", single("Почта: hi@example.com.").text)
    }

    @Test
    fun detectsMailtoScheme() {
        val link = single("mailto:hello@miryolove.org")
        assertEquals(LinkKind.EMAIL, link.kind)
        assertEquals("mailto:hello@miryolove.org", link.target)
    }

    @Test
    fun emailBeatsBareDomain() {
        val links = LinkDetector.detect("hello@miryolove.org")
        assertEquals(1, links.size)
        assertEquals(LinkKind.EMAIL, links[0].kind)
    }

    @Test
    fun urlBeatsInnerDomain() {
        val links = LinkDetector.detect("https://miryolove.org/page")
        assertEquals(1, links.size)
        assertEquals("https://miryolove.org/page", links[0].text)
    }

    @Test
    fun detectsPhoneWithPlus() {
        val link = single("Звоните +7 (999) 123-45-67 сегодня")
        assertEquals(LinkKind.PHONE, link.kind)
        assertEquals("+7 (999) 123-45-67", link.text)
        assertEquals("tel:+79991234567", link.target)
    }

    @Test
    fun detectsCompactPhone() {
        assertEquals("tel:+79991234567", single("+79991234567").target)
    }

    @Test
    fun detectsRussianEightFormat() {
        val link = single("Тел. 8 999 123-45-67")
        assertEquals(LinkKind.PHONE, link.kind)
        assertEquals("tel:89991234567", link.target)
    }

    @Test
    fun doesNotTreatPlainNumbersAsPhone() {
        assertNoLinks("Итого 1234 рубля")
        assertNoLinks("Код 12-34-56")
        assertNoLinks("12.05.2026 в 10:30")
        assertNoLinks("1 000 000 рублей")
        assertNoLinks("Заказ №1234567890")
    }

    @Test
    fun doesNotTreatFileNamesAsDomains() {
        assertNoLinks("Файл note.txt лежит рядом")
        assertNoLinks("README.md и LICENSE")
        assertNoLinks("archive.tar.gz")
        assertNoLinks("photo.jpeg")
        assertNoLinks("версия 1.2.3")
    }

    @Test
    fun doesNotTreatOrdinaryTextAsLink() {
        assertNoLinks("Купить молоко и хлеб")
        assertNoLinks("Привет. Как дела?")
        assertNoLinks("и т.д. и т.п.")
        assertNoLinks("эл. почта и т.н. прочее")
        assertNoLinks("https://")
    }

    @Test
    fun findsMultipleLinksInOneParagraph() {
        val text = "Сайт https://miryolove.org, почта hello@miryolove.org, тел. +7 999 123-45-67."
        val links = LinkDetector.detect(text)
        assertEquals(3, links.size)
        assertEquals(LinkKind.WEB, links[0].kind)
        assertEquals(LinkKind.EMAIL, links[1].kind)
        assertEquals(LinkKind.PHONE, links[2].kind)
        assertTrue(links[0].end <= links[1].start)
        assertTrue(links[1].end <= links[2].start)
    }

    @Test
    fun findsLinkOnItsOwnLine() {
        val text = "Первая строка\nhttps://miryolove.org\nТретья строка"
        val link = single(text)
        assertEquals("https://miryolove.org", link.text)
    }

    @Test
    fun detectsSeveralLinksOnSeparateLines() {
        val text = "https://a.ru\nhttps://b.ru"
        val links = LinkDetector.detect(text)
        assertEquals(2, links.size)
    }

    @Test
    fun rangesMatchOriginalTextExactly() {
        val text = "См. https://miryolove.org и hello@miryolove.org, а также +7 999 123-45-67!"
        for (link in LinkDetector.detect(text)) {
            assertEquals(link.text, text.substring(link.start, link.end))
        }
    }

    @Test
    fun detectionDoesNotChangeText() {
        val text = "Ссылка https://miryolove.org/a?b=1#c и всё."
        val before = String(text.toCharArray())
        LinkDetector.detect(text)
        assertEquals(before, text)
    }

    @Test
    fun emptyTextHasNoLinks() {
        assertNoLinks("")
        assertNoLinks("   \n\t ")
    }

    @Test
    fun longTextIsHandledQuickly() {
        val paragraph = "Обычный текст заметки без ссылок, просто слова. " +
            "Ссылка https://miryolove.org/page и почта hi@miryolove.org. "
        val text = paragraph.repeat(400)
        val started = System.nanoTime()
        val links = LinkDetector.detect(text)
        val elapsedMs = (System.nanoTime() - started) / 1_000_000
        assertEquals(800, links.size)
        assertTrue("Detection took ${elapsedMs}ms for ${text.length} chars", elapsedMs < 3_000)
    }
}
