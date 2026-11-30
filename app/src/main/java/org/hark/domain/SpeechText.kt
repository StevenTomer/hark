package org.hark.domain

object SpeechText {
    const val MAX_CHARS = 600
    const val LINK = "attached link"

    /**
     * Web addresses: anything starting with a scheme or "www.", or a bare domain with a common ending
     * (example.com, bit.ly/abc). Trailing sentence punctuation is left out of the match.
     */
    private val url = Regex(
        """(?i)\b(?:(?:https?|ftp)://|www\.)[^\s<>"]+[^\s<>".,;:!?')\]]""" +
            """|(?i)\b(?:[a-z0-9](?:[a-z0-9-]*[a-z0-9])?\.)+""" +
            """(?:com|org|net|edu|gov|io|co|us|uk|ca|de|me|ly|gl|app|dev|info|biz|tv|ai|be|to|link)\b""" +
            """(?:/[^\s<>"]*[^\s<>".,;:!?')\]])?/?""",
    )

    /** A run of five or more digits not touching other digits, e.g. "25975183241" or "84521". */
    private val longNumber = Regex("""(?<!\d)\d{5,}(?!\d)""")

    /**
     * Phone numbers as people write them: (555) 777-8888, 555-777-8888, 555.777.8888, +1 555 777 8888,
     * 1-800-555-1234, 555-1234, 555 1234, +15557778888. Bare digit runs such as 5557778888 are covered by [longNumber].
     */
    private val phone = Regex(
        """(?<![\w+.-])(?:(?:\+\d{1,3}|1)[\s.-]?)?(?:\(\d{3}\)\s?|\d{3}[\s.-])\d{3}[\s.-]\d{4}(?![\w-])""" +
            """|(?<![\w+.-])\d{3}[ .-]\d{4}(?![\w-]|\.\d)""" +
            """|(?<![\w+])\+\d{7,15}(?!\d)""",
    )

    /** Phone numbers are read digit by digit with a pause between groups: "5 5 5, 7 7 7, 8 8 8 8". */
    fun spellPhoneNumbers(text: String): String = phone.replace(text) { match ->
        val groups = Regex("""\d+""").findAll(match.value).joinToString(", ") { it.value.toCharArray().joinToString(" ") }
        if (match.value.startsWith("+")) "plus $groups" else groups
    }

    /** Phone numbers, then any other number above 10,000, are read one digit at a time. */
    fun spellNumbers(text: String): String = spellLongNumbers(spellPhoneNumbers(text))

    /**
     * Numbers above 10,000 (codes, account and phone numbers) are read one digit at a time,
     * "2 5 9 7 5", instead of "twenty-five thousand nine hundred seventy-five".
     */
    fun spellLongNumbers(text: String): String = longNumber.replace(text) { match ->
        val digits = match.value
        val large = digits.length > 5 || digits.startsWith("0") || digits.toInt() > 10_000
        if (large) digits.toCharArray().joinToString(" ") else digits
    }

    /** Replaces every web address in [text] with "attached link". */
    fun replaceLinks(text: String): String = url.replace(text, LINK)

    fun format(m: IncomingMessage): String {
        val text = m.text?.let(::replaceLinks)
        val body = when {
            text == null -> "sent an attachment."
            text.length > MAX_CHARS -> truncate(text) + " … message truncated."
            else -> text
        }
        val lead = when {
            m.fromTitleOnly && m.sender.contains("voicemail", ignoreCase = true) -> m.sender
            else -> "Message from ${m.sender}"
        }
        return spellNumbers(if (text == null) "$lead $body" else "$lead: $body")
    }

    private fun truncate(text: String): String {
        val cut = text.substring(0, MAX_CHARS)
        val space = cut.lastIndexOf(' ')
        return (if (space > MAX_CHARS / 2) cut.substring(0, space) else cut).trimEnd()
    }
}
