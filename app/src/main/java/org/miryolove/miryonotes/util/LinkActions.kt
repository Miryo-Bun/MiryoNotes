package org.miryolove.miryonotes.util

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Turns a [DetectedLink] into a standard Android Intent / clipboard / share action.
 * No custom schemes, no network calls — only the platform handlers.
 */
object LinkActions {

    fun buildIntent(link: DetectedLink): Intent = when (link.kind) {
        // tel: opens the dialer, sms: and other phone schemes are handled by ACTION_VIEW.
        LinkKind.PHONE -> if (link.target.startsWith("tel:", ignoreCase = true)) {
            Intent(Intent.ACTION_DIAL, toUri(link.target))
        } else {
            Intent(Intent.ACTION_VIEW, toUri(link.target))
        }
        LinkKind.EMAIL -> Intent(Intent.ACTION_SENDTO, toUri(link.target))
        LinkKind.WEB -> Intent(Intent.ACTION_VIEW, toUri(link.target))
    }

    /**
     * Uri.parse handles Unicode, but some system apps and browsers only accept the punycode form
     * of an international domain (пример.рф -> xn--e1afmkfd.xn--p1ai). Convert the host when it
     * contains non-ASCII characters and keep the rest of the address as typed.
     */
    internal fun toUri(target: String): Uri {
        if (target.all { it.code < 128 }) return Uri.parse(target)
        return try {
            val uri = Uri.parse(target)
            val host = uri.host
            if (host != null && host.any { it.code > 127 }) {
                val ascii = java.net.IDN.toASCII(host)
                if (ascii != host) Uri.parse(target.replaceFirst(host, ascii)) else uri
            } else {
                uri
            }
        } catch (e: Exception) {
            Uri.parse(target)
        }
    }

    /** Returns false when no app on the device can handle the link. */
    fun open(context: Context, link: DetectedLink): Boolean {
        val intent = buildIntent(link)
        if (context !is android.app.Activity) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            false
        } catch (e: SecurityException) {
            false
        }
    }

    fun copy(context: Context, link: DetectedLink) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("MiryoNotes", link.target))
    }

    fun share(context: Context, link: DetectedLink) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, link.target)
            putExtra(Intent.EXTRA_SUBJECT, link.text)
        }
        val chooser = Intent.createChooser(send, "Поделиться ссылкой")
        try {
            context.startActivity(chooser)
        } catch (e: ActivityNotFoundException) {
            // Nothing to share with — silently ignored, the note itself is untouched.
        }
    }

    /** Human-readable type label used in the link menu. */
    fun kindLabel(link: DetectedLink): String = when (link.kind) {
        LinkKind.WEB -> "Ссылка"
        LinkKind.EMAIL -> "Адрес электронной почты"
        LinkKind.PHONE -> "Номер телефона"
    }
}
