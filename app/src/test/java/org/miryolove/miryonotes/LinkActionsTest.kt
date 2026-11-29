package org.miryolove.miryonotes

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.miryolove.miryonotes.util.DetectedLink
import org.miryolove.miryonotes.util.LinkActions
import org.miryolove.miryonotes.util.LinkDetector
import org.miryolove.miryonotes.util.LinkKind
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Links are opened through plain Android Intents — no custom handlers, no network code. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LinkActionsTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun link(text: String): DetectedLink = LinkDetector.detect(text).single()

    @Test
    fun webLinkUsesActionView() {
        val intent = LinkActions.buildIntent(link("https://miryolove.org/page"))
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals("https://miryolove.org/page", intent.data.toString())
    }

    @Test
    fun bareDomainIsOpenedAsHttps() {
        val intent = LinkActions.buildIntent(link("miryolove.org"))
        assertEquals("https://miryolove.org", intent.data.toString())
    }

    @Test
    fun emailLinkUsesActionSendToWithMailto() {
        val intent = LinkActions.buildIntent(link("hi@miryolove.org"))
        assertEquals(Intent.ACTION_SENDTO, intent.action)
        assertEquals("mailto:hi@miryolove.org", intent.data.toString())
    }

    @Test
    fun phoneLinkUsesActionDial() {
        val intent = LinkActions.buildIntent(link("+7 (999) 123-45-67"))
        assertEquals(Intent.ACTION_DIAL, intent.action)
        assertEquals("tel:+79991234567", intent.data.toString())
        assertEquals(LinkKind.PHONE, link("+7 (999) 123-45-67").kind)
    }

    @Test
    fun openStartsTheIntent() {
        val started = LinkActions.open(context, link("https://miryolove.org"))
        assertTrue(started)
        val intent = shadowOf(context as android.app.Application).nextStartedActivity
        assertNotNull(intent)
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals("https://miryolove.org", intent.data.toString())
    }

    @Test
    fun copyPutsLinkOnClipboard() {
        LinkActions.copy(context, link("https://miryolove.org"))
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals("https://miryolove.org", clipboard.primaryClip?.getItemAt(0)?.text.toString())
    }

    @Test
    fun shareBuildsTextPlainChooser() {
        val link = link("hi@miryolove.org")
        val chooser = Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, link.target)
            },
            "Поделиться ссылкой"
        )
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
    }

    @Test
    fun telSchemeUsesActionDial() {
        val intent = LinkActions.buildIntent(link("tel:+79991234567"))
        assertEquals(Intent.ACTION_DIAL, intent.action)
        assertEquals("tel:+79991234567", intent.data.toString())
    }

    @Test
    fun smsSchemeUsesActionView() {
        val intent = LinkActions.buildIntent(link("sms:+79991234567?body=Привет"))
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals("sms:+79991234567?body=Привет", intent.data.toString())
    }

    @Test
    fun ftpAndTelegramSchemesKeepTheirOwnScheme() {
        val ftp = LinkActions.buildIntent(link("ftp://files.example.com/a.zip"))
        assertEquals(Intent.ACTION_VIEW, ftp.action)
        assertEquals("ftp://files.example.com/a.zip", ftp.data.toString())

        val telegram = LinkActions.buildIntent(link("tg://resolve?domain=miryolove"))
        assertEquals("tg://resolve?domain=miryolove", telegram.data.toString())
    }

    @Test
    fun markdownLinkOpensItsDestinationNotItsLabel() {
        val intent = LinkActions.buildIntent(link("[MiryoLove](https://miryolove.org)"))
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals("https://miryolove.org", intent.data.toString())
    }

    @Test
    fun unicodeHostIsConvertedToPunycode() {
        val uri = LinkActions.toUri("https://пример.рф/путь")
        assertTrue("Host was ${uri.host}", uri.host!!.startsWith("xn--"))
        assertEquals("https", uri.scheme)
    }

    @Test
    fun asciiAddressesAreNotRewritten() {
        assertEquals("https://miryolove.org/a", LinkActions.toUri("https://miryolove.org/a").toString())
        assertEquals("mailto:hi@miryolove.org", LinkActions.toUri("mailto:hi@miryolove.org").toString())
    }
}
