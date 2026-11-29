package org.hark.domain

/**
 * Senders to stay silent for (for example your own numbers, whose messages come back to you through a group).
 * Entries are separated by commas, semicolons or new lines. An entry with at least 7 digits is a phone number and
 * matches however the sender's number is formatted (the last 10 digits are compared). Any other entry matches
 * a sender name, ignoring case.
 */
object SenderFilter {
    fun parse(raw: String): List<String> = raw.split(',', ';', '\n').map { it.trim() }.filter { it.isNotEmpty() }

    fun isIgnored(sender: String, entries: List<String>): Boolean {
        val senderDigits = digits(sender)
        return entries.any { entry ->
            val entryDigits = digits(entry)
            if (entryDigits.length >= 7) senderDigits.length >= 7 && senderDigits.takeLast(10) == entryDigits.takeLast(10)
            else entry.equals(sender.trim(), ignoreCase = true)
        }
    }

    private fun digits(s: String) = s.filter { it.isDigit() }
}
