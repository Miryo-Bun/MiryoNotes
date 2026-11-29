package org.miryolove.miryonotes.util

/** What a detected token represents, and therefore how it should be opened. */
enum class LinkKind { WEB, EMAIL, PHONE }

/**
 * A link found inside plain note text. Offsets are [start, end) into the original string,
 * so the note text itself is never modified.
 */
data class DetectedLink(
    val start: Int,
    val end: Int,
    val text: String,
    val kind: LinkKind,
    /** Value ready for an Intent: https://..., mailto:..., tel:..., tg://... */
    val target: String,
    /** Visible label for Markdown links ([label](target)); null for plain links. */
    val label: String? = null,
    /** True when the link is stored as a Markdown inline link. */
    val markdown: Boolean = false
) {
    fun contains(offset: Int): Boolean = offset >= start && offset < end
}

/**
 * Pure-Kotlin, offline link detection.
 *
 * Everything is computed locally with regular expressions; no network, no external services.
 * The detector never rewrites the text — it only returns ranges that the UI may highlight.
 */
object LinkDetector {

    private val PRIORITY = mapOf(
        LinkKind.WEB to 6,
        LinkKind.EMAIL to 4,
        LinkKind.PHONE to 1
    )

    /** Common generic TLDs plus the country codes MiryoNotes users are likely to type. */
    private val TLDS = listOf(
        // generic
        "com", "org", "net", "edu", "gov", "mil", "int", "info", "biz", "name",
        "pro", "aero", "coop", "museum", "travel", "jobs", "mobi", "tel", "asia",
        "app", "dev", "page", "tech", "store", "online", "site", "website", "space",
        "blog", "cloud", "digital", "media", "news", "live", "life", "world", "today",
        "design", "studio", "agency", "shop", "club", "center", "company", "group",
        "team", "solutions", "services", "systems", "network", "software", "codes",
        "tools", "works", "wiki", "xyz", "top", "link", "art", "photo", "video",
        "email", "social", "community", "global", "expert", "zone", "city", "plus",
        "cafe", "market", "school", "academy", "foundation", "care", "health",
        "finance", "bank", "fund", "capital", "consulting", "marketing",
        // country codes
        "ru", "рф", "uk", "de", "fr", "it", "es", "nl", "pl", "se", "no", "fi",
        "dk", "ch", "at", "be", "cz", "pt", "gr", "tr", "ua", "by", "kz", "uz",
        "ge", "am", "az", "md", "lt", "lv", "ee", "ro", "hu", "bg", "sk", "si",
        "hr", "rs", "is", "ie", "lu", "mt", "cy", "jp", "cn", "in", "kr", "sg",
        "hk", "tw", "th", "vn", "id", "my", "ph", "au", "nz", "ca", "mx", "br",
        "ar", "cl", "za", "eg", "ma", "ng", "ke", "il", "ae", "sa", "pk", "bd",
        "lk", "io", "ai", "co", "me", "tv", "cc"
    ).sortedByDescending { it.length }

    private val tldAlternation = TLDS.joinToString("|")

    private val tldLookahead = "(?![\\p{L}\\p{N}-])"
    private val notAfterWord = "(?<![\\p{L}\\p{N}_@./-])"
    private val notAfterDigit = "(?<![\\p{L}\\p{N}+])"
    private val notAfterEmailChar = "(?<![\\p{L}\\p{N}._%+-])"

    private val label = "[\\p{L}\\p{N}](?:[\\p{L}\\p{N}-]{0,61}[\\p{L}\\p{N}])?"
    private val hostName = "(?:$label\\.)+"

    private val schemeUrlRegex = Regex(
        "(?i)https?://[^\\s<>\"']+"
    )

    /**
     * Non-web schemes are matched from a whitelist on purpose: a bare "word:" would otherwise
     * turn ordinary sentences ("Note: купить молоко") into links.
     */
    private val extraSchemes = listOf(
        "ftps", "ftp", "mailto", "tel", "sms", "geo", "tg", "whatsapp",
        "xmpp", "matrix", "magnet"
    )

    private val extraSchemeRegex = Regex(
        "(?i)(?<![\\p{L}\\p{N}+])(?:${extraSchemes.joinToString("|")}):[^\\s<>\"']+"
    )

    /** [visible label](destination) — the only in-text way to keep a label that differs from the URL. */
    private val markdownLinkRegex = Regex(
        "\\[([^\\[\\]\\n]{1,300})\\]\\(\\s*(?:<([^<>\\n]+)>|([^\\s()<>]+))\\s*\\)"
    )

    private val webSchemeRegex = Regex("(?i)^(https?|ftps?)://.+")

    /** Any explicit scheme with a payload: ftp://, tg://, magnet:, geo:, matrix:, ... */
    private val anySchemeRegex = Regex("(?i)^[a-z][a-z0-9+.\\-]*:\\S")

    private val mailtoRegex = Regex(
        "(?i)mailto:[^\\s<>\"']+"
    )

    private val emailRegex = Regex(
        "(?i)$notAfterEmailChar[\\p{L}\\p{N}._%+-]+@$hostName[\\p{L}]{2,24}$tldLookahead"
    )

    private val wwwRegex = Regex(
        "(?i)$notAfterWord" + "www\\.[^\\s<>\"']+"
    )

    private val domainRegex = Regex(
        "(?i)$notAfterWord$hostName(?:$tldAlternation)$tldLookahead" +
            "(?::\\d{2,5})?(?:/[^\\s<>\"']*)?"
    )

    private val phoneRegex = Regex(
        "$notAfterDigit(?:" +
            "\\+\\d{1,3}(?:[\\s-]?\\(?\\d{2,4}\\)?){2,4}" +
            "|8[\\s-]?\\(?\\d{3}\\)?[\\s-]?\\d{3}[\\s-]?\\d{2}[\\s-]?\\d{2}" +
            "|\\(\\d{3,4}\\)[\\s-]?\\d{3}[\\s-]?\\d{2}[\\s-]?\\d{2}" +
            ")(?!\\d)"
    )

    /**
     * File extensions that must never be read as a country-code domain:
     * "README.md" is a file, even though .md is Moldova's TLD.
     */
    private val FILE_EXTENSIONS = setOf(
        "md", "txt", "rtf", "pdf", "doc", "docx", "odt", "xls", "xlsx", "ppt", "pptx",
        "png", "jpg", "jpeg", "gif", "webp", "svg", "bmp", "ico", "heic",
        "mp3", "mp4", "mov", "avi", "mkv", "wav", "flac", "ogg", "webm",
        "zip", "rar", "tar", "gz", "bz2", "7z", "iso", "dmg", "apk", "aab", "jar",
        "json", "xml", "yml", "yaml", "html", "htm", "css", "js", "mjs", "ts", "kt",
        "kts", "java", "gradle", "properties", "pro", "sh", "bat", "ps1", "py", "rb",
        "go", "rs", "cpp", "hpp", "csv", "log", "tmp", "bak", "db", "sql", "sqlite",
        "epub", "mobi", "ini", "cfg", "conf", "lock", "toml", "lua", "vue"
    )

    private const val TRAILING_PUNCTUATION = ".,;:!?…\"'»”’"

    /**
     * Returns all links in [text], ordered by position. Overlapping candidates are resolved
     * so that a URL always wins over the bare domain inside it, and an email over its domain.
     */
    fun detect(text: String): List<DetectedLink> {
        if (text.isEmpty()) return emptyList()

        val candidates = ArrayList<Candidate>(8)

        markdownLinkRegex.findAll(text).forEach { m ->
            val label = m.groupValues[1]
            val destination = m.groupValues[2].ifBlank { m.groupValues[3] }.trim()
            val resolved = resolveDestination(destination) ?: return@forEach
            addCandidate(
                out = candidates,
                text = text,
                start = m.range.first,
                rawEnd = m.range.last + 1,
                kind = resolved.first,
                priority = 8,
                label = label,
                markdown = true,
                targetOverride = resolved.second
            )
        }
        schemeUrlRegex.findAll(text).forEach { m ->
            addCandidate(candidates, text, m.range.first, m.range.last + 1, LinkKind.WEB, 6)
        }
        extraSchemeRegex.findAll(text).forEach { m ->
            val value = text.substring(m.range.first, m.range.last + 1)
            val kind = when (value.substringBefore(':').lowercase()) {
                "mailto" -> LinkKind.EMAIL
                "tel", "sms" -> LinkKind.PHONE
                else -> LinkKind.WEB
            }
            addCandidate(candidates, text, m.range.first, m.range.last + 1, kind, 6)
        }
        mailtoRegex.findAll(text).forEach { m ->
            addCandidate(candidates, text, m.range.first, m.range.last + 1, LinkKind.EMAIL, 5)
        }
        emailRegex.findAll(text).forEach { m ->
            addCandidate(candidates, text, m.range.first, m.range.last + 1, LinkKind.EMAIL, 4)
        }
        wwwRegex.findAll(text).forEach { m ->
            addCandidate(candidates, text, m.range.first, m.range.last + 1, LinkKind.WEB, 3)
        }
        domainRegex.findAll(text).forEach { m ->
            addCandidate(candidates, text, m.range.first, m.range.last + 1, LinkKind.WEB, 2)
        }
        phoneRegex.findAll(text).forEach { m ->
            addCandidate(candidates, text, m.range.first, m.range.last + 1, LinkKind.PHONE, 1)
        }

        if (candidates.isEmpty()) return emptyList()

        candidates.sortWith(compareBy({ it.start }, { -it.priority }))

        val result = ArrayList<DetectedLink>(candidates.size)
        var consumedUntil = 0
        for (candidate in candidates) {
            if (candidate.start < consumedUntil) continue
            val link = candidate.toLink() ?: continue
            if (link.kind == LinkKind.WEB && candidate.priority == 2 && looksLikeFileName(link.text)) continue
            result.add(link)
            consumedUntil = link.end
        }
        return result
    }

    private fun looksLikeFileName(value: String): Boolean {
        val withoutPath = value.substringBefore('/').substringBefore(':')
        if (!withoutPath.contains('.')) return false
        val extension = withoutPath.substringAfterLast('.').lowercase()
        return extension in FILE_EXTENSIONS
    }

    private fun addCandidate(
        out: MutableList<Candidate>,
        text: String,
        start: Int,
        rawEnd: Int,
        kind: LinkKind,
        priority: Int,
        label: String? = null,
        markdown: Boolean = false,
        targetOverride: String? = null
    ) {
        if (rawEnd <= start) return
        val end = trimEnd(text, start, rawEnd, stripBrackets = kind != LinkKind.PHONE)
        if (end <= start) return
        val raw = text.substring(start, end)
        out.add(Candidate(start, end, raw, kind, priority, label, markdown, targetOverride))
    }

    private fun trimEnd(text: String, start: Int, rawEnd: Int, stripBrackets: Boolean): Int {
        var end = rawEnd
        while (end > start) {
            val last = text[end - 1]
            if (last in TRAILING_PUNCTUATION) {
                end--
                continue
            }
            if (stripBrackets && last == ')' && countChar(text, start, end, '(') < countChar(text, start, end, ')')) {
                end--
                continue
            }
            if (stripBrackets && last == ']' && countChar(text, start, end, '[') < countChar(text, start, end, ']')) {
                end--
                continue
            }
            if (stripBrackets && last == '}' && countChar(text, start, end, '{') < countChar(text, start, end, '}')) {
                end--
                continue
            }
            break
        }
        return end
    }

    private fun countChar(text: String, start: Int, end: Int, char: Char): Int {
        var count = 0
        for (i in start until end) if (text[i] == char) count++
        return count
    }

    private fun Candidate.toLink(): DetectedLink? {
        if (targetOverride != null) {
            return DetectedLink(start, end, raw, kind, targetOverride, label, markdown)
        }
        return when (kind) {
        LinkKind.WEB -> {
            val normalized = normalizeWeb(raw) ?: return null
            DetectedLink(start, end, raw, LinkKind.WEB, normalized)
        }

        LinkKind.EMAIL -> {
            val value = raw.trim()
            if (value.contains('@') || value.lowercase().startsWith("mailto:")) {
                DetectedLink(
                    start, end, raw, LinkKind.EMAIL,
                    if (value.lowercase().startsWith("mailto:")) value else "mailto:$value"
                )
            } else {
                null
            }
        }

        LinkKind.PHONE -> {
            if (raw.lowercase().startsWith("tel:") || raw.lowercase().startsWith("sms:")) {
                val digits = raw.count { it.isDigit() }
                if (digits < 3) return null
                val prefix = raw.substringBefore(':').lowercase()
                val value = raw.substringAfter(':').trim()
                return DetectedLink(start, end, raw, LinkKind.PHONE, "$prefix:$value", label, markdown)
            }
            val digits = raw.count { it.isDigit() }
            if (digits !in 10..15) return null
            val normalized = buildString {
                if (raw.trimStart().startsWith("+")) append('+')
                raw.forEach { if (it.isDigit()) append(it) }
            }
            DetectedLink(start, end, raw, LinkKind.PHONE, "tel:$normalized")
        }
        }
    }

    /** Resolves a Markdown link destination to a kind and an intent-ready target. */
    private fun resolveDestination(destination: String): Pair<LinkKind, String>? {
        val value = destination.trim()
        if (value.isEmpty()) return null
        val lower = value.lowercase()
        return when {
            lower.startsWith("mailto:") -> LinkKind.EMAIL to value
            lower.startsWith("tel:") || lower.startsWith("sms:") -> LinkKind.PHONE to value
            webSchemeRegex.matches(value) -> LinkKind.WEB to value
            extraSchemes.any { lower.startsWith("$it:") } -> {
                val kind = when (lower.substringBefore(':')) {
                    "mailto" -> LinkKind.EMAIL
                    "tel", "sms" -> LinkKind.PHONE
                    else -> LinkKind.WEB
                }
                kind to value
            }
            value.contains('@') && value.contains('.') -> LinkKind.EMAIL to "mailto:$value"
            value.startsWith("+") && value.count { it.isDigit() } >= 10 ->
                LinkKind.PHONE to "tel:" + value.filter { it.isDigit() || it == '+' }
            value.contains('.') && !value.startsWith("#") && !value.startsWith("/") ->
                LinkKind.WEB to "https://$value"
            else -> null
        }
    }

    private fun normalizeWeb(raw: String): String? {
        val value = raw.trim()
        if (value.isEmpty()) return null
        val lower = value.lowercase()
        return when {
            lower.startsWith("http://") || lower.startsWith("https://") -> {
                val rest = value.substring(value.indexOf("://") + 3)
                if (rest.isBlank() || !rest.contains('.')) null else value
            }

            // Unknown but explicit schemes are passed through untouched, so ftp://, tg://,
            // magnet: and similar links keep working instead of being rewritten to https://.
            anySchemeRegex.containsMatchIn(value) -> value

            lower.startsWith("www.") ->
                if (value.length > 4 && value.substring(4).contains('.')) "https://$value" else null

            else ->
                if (value.contains('.') && value.substringBefore('.').isNotBlank()) "https://$value" else null
        }
    }

    private data class Candidate(
        val start: Int,
        val end: Int,
        val raw: String,
        val kind: LinkKind,
        val priority: Int,
        val label: String? = null,
        val markdown: Boolean = false,
        val targetOverride: String? = null
    )

    /** Exposed for tests and for the "is this a plausible domain" check in the UI. */
    fun isKnownTld(tld: String): Boolean = TLDS.any { it.equals(tld, ignoreCase = true) }
}
