package org.hark.domain

/**
 * Catches one message delivered through two apps, such as a group that includes both your phone number
 * and your Google Voice number. The same text arriving from a *different* app within [windowMillis] is a
 * duplicate. Within one app, repeated texts ("ok") from different people are kept.
 */
class CrossAppDeduper(private val windowMillis: Long = 3 * 60_000L) {
    private data class Seen(val packageName: String, val time: Long)

    private val recent = HashMap<String, Seen>()

    /** Records the message and returns true if it duplicates one just seen from another app. */
    @Synchronized
    fun isDuplicate(packageName: String, m: IncomingMessage, now: Long): Boolean {
        recent.entries.removeAll { now - it.value.time > windowMillis }
        val key = keyOf(m)
        val previous = recent[key]
        if (previous != null && previous.packageName != packageName) return true
        recent[key] = Seen(packageName, now)
        return false
    }

    private fun keyOf(m: IncomingMessage): String = m.text
        ?.let { SpeechText.replaceLinks(it).lowercase().replace(Regex("\\s+"), " ").trim() }
        ?: ("\u0000attachment:" + m.sender.lowercase())
}
