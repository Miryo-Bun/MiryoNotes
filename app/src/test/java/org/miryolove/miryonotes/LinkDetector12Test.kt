package org.miryolove.miryonotes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.miryolove.miryonotes.util.LinkDetector
import org.miryolove.miryonotes.util.LinkKind

/**
 * 1.2.0 detection rules: Markdown inline links `[label](destination)`,
 * explicit non-web schemes and international text.
 */
class LinkDetector12Test {

    private fun single(text: String) = LinkDetector.detect(text).single()

    @Test
    fun markdownLinkKeepsLabelAndDestination() {
        val note = "[Яндекс](https://ya.ru)"
        val link = single(note)
        assertTrue(link.markdown)
        assertEquals("Яндекс", link.label)
        assertEquals("https://ya.ru", link.target)
        assertEquals(note, link.text)
        assertEquals(0, link.start)
        assertEquals(note.length, link.end)
        assertEquals(LinkKind.WEB, link.kind)
    }

    @Test
    fun markdownLinkInsideSentenceUsesExactOffsets() {
        val note = "Смотри [Яндекс](https://ya.ru) и всё"
        val link = single(note)
        assertEquals(note.indexOf('['), link.start)
        assertEquals(note.indexOf(')') + 1, link.end)
        assertEquals("[Яндекс](https://ya.ru)", note.substring(link.start, link.end))
    }

    @Test
    fun markdownLinkIsReportedOnceWithoutTheInnerUrl() {
        val links = LinkDetector.detect("Текст [Сайт](https://ya.ru) конец")
        assertEquals(1, links.size)
        assertTrue(links.single().markdown)
    }

    @Test
    fun markdownBareDomainGetsHttps() {
        val link = single("[MiryoLove](miryolove.org)")
        assertEquals("MiryoLove", link.label)
        assertEquals("https://miryolove.org", link.target)
    }

    @Test
    fun markdownEmailGetsMailto() {
        val link = single("[Почта](hi@miryolove.org)")
        assertEquals(LinkKind.EMAIL, link.kind)
        assertEquals("mailto:hi@miryolove.org", link.target)
    }

    @Test
    fun markdownPhoneGetsTel() {
        val link = single("[Позвонить](+79991234567)")
        assertEquals(LinkKind.PHONE, link.kind)
        assertEquals("tel:+79991234567", link.target)
    }

    @Test
    fun markdownUnicodeLabelAndDomain() {
        val link = single("[Мой сайт](https://пример.рф/путь)")
        assertEquals("Мой сайт", link.label)
        assertEquals("https://пример.рф/путь", link.target)
        assertEquals(LinkKind.WEB, link.kind)
    }

    @Test
    fun markdownAddressInAngleBracketsAllowsSpacesAndParens() {
        val link = single("[документ](<https://example.com/a_(b) c>)")
        assertEquals("документ", link.label)
        assertEquals("https://example.com/a_(b) c", link.target)
    }

    @Test
    fun plainBracketsAreNotALink() {
        assertTrue(LinkDetector.detect("просто [заметка] в скобках").isEmpty())
        assertTrue(LinkDetector.detect("[не ссылка]").isEmpty())
        assertTrue(LinkDetector.detect("[пусто]()").isEmpty())
    }

    @Test
    fun ftpLinkIsNotRewrittenToHttps() {
        val link = single("Файлы: ftp://files.example.com/pub/a.zip")
        assertEquals(LinkKind.WEB, link.kind)
        assertEquals("ftp://files.example.com/pub/a.zip", link.target)
        assertEquals("ftp://files.example.com/pub/a.zip", link.text)
    }

    @Test
    fun telegramSchemeIsDetected() {
        val link = single("Написать: tg://resolve?domain=miryolove")
        assertEquals(LinkKind.WEB, link.kind)
        assertEquals("tg://resolve?domain=miryolove", link.target)
    }

    @Test
    fun telAndSmsSchemesAreDetected() {
        val tel = single("Звонок tel:+79991234567")
        assertEquals(LinkKind.PHONE, tel.kind)
        assertEquals("tel:+79991234567", tel.target)

        val sms = single("SMS sms:+79991234567?body=Привет")
        assertEquals(LinkKind.PHONE, sms.kind)
        assertEquals("sms:+79991234567?body=Привет", sms.target)
    }

    @Test
    fun geoAndMagnetSchemesAreDetected() {
        val geo = single("Место geo:55.7558,37.6173")
        assertEquals(LinkKind.WEB, geo.kind)
        assertEquals("geo:55.7558,37.6173", geo.target)

        val magnet = single("Файл magnet:?xt=urn:btih:abcdef0123456789")
        assertEquals(LinkKind.WEB, magnet.kind)
        assertEquals("magnet:?xt=urn:btih:abcdef0123456789", magnet.target)
    }

    @Test
    fun ordinaryWordsWithColonStayPlainText() {
        assertTrue(LinkDetector.detect("Note: купить молоко").isEmpty())
        assertTrue(LinkDetector.detect("Итог: завтра в 10:00").isEmpty())
        assertTrue(LinkDetector.detect("http://").isEmpty())
    }

    @Test
    fun unicodeUrlIsDetectedAsOnePiece() {
        val note = "Сайт https://пример.рф/путь?q=1 работает"
        val link = single(note)
        assertEquals("https://пример.рф/путь?q=1", link.target)
        assertEquals(LinkKind.WEB, link.kind)
    }

    @Test
    fun markdownAndPlainLinksCoexist() {
        val note = "[Сайт](https://ya.ru) и https://miryolove.org"
        val links = LinkDetector.detect(note)
        assertEquals(2, links.size)
        assertTrue(links[0].markdown)
        assertFalse(links[1].markdown)
        assertEquals("https://miryolove.org", links[1].target)
    }
}
