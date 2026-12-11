package io.github.aadhithianm.taskbuddy.engine

import java.io.InputStream

data class PetMessageKey(
    val eventKey: String,
    val mood: PetEmotion,
    val personality: PetPersonality,
)

object PetAssetParser {
    private const val UNICODE_HEX_LENGTH = 4
    private const val HEX_RADIX = 16

    fun parseRoster(inputStream: InputStream): List<PetRosterEntry> =
        parseRoster(inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })

    fun parseRoster(json: String): List<PetRosterEntry> {
        val root = JsonReader(json).readValue() as? Map<*, *>
        val pets = root?.get("pets") as? List<*>
        return pets.orEmpty().mapNotNull { parseRosterEntry(it as? Map<*, *>) }
    }

    private fun Map<*, *>?.string(key: String): String? = this?.get(key) as? String

    private fun parseRosterEntry(obj: Map<*, *>?): PetRosterEntry? {
        val id = obj.string("id")
        val displayName = obj.string("displayName")
        val species = obj.string("species")
        val defaultName = obj.string("defaultName")
        val personalityRaw = obj.string("personality")
        val riveAssetPath = obj.string("riveAssetPath")
        return when {
            id == null || displayName == null || species == null -> null
            defaultName == null || personalityRaw == null || riveAssetPath == null -> null
            else -> PetRosterEntry(
                id = id,
                displayName = displayName,
                species = species,
                defaultName = defaultName,
                personality = PetPersonality.valueOf(personalityRaw),
                riveAssetPath = riveAssetPath,
            )
        }
    }

    fun parseMessages(inputStream: InputStream): Map<PetMessageKey, List<String>> =
        parseMessages(inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })

    fun parseMessages(json: String): Map<PetMessageKey, List<String>> {
        val root = JsonReader(json).readValue() as? Map<*, *>
        val entries = root?.get("entries") as? List<*>
        return entries.orEmpty()
            .mapNotNull { parseMessageEntry(it as? Map<*, *>) }
            .toMap(LinkedHashMap())
    }

    private fun parseMessageEntry(obj: Map<*, *>?): Pair<PetMessageKey, List<String>>? {
        val eventKey = obj.string("event")
        val moodRaw = obj.string("mood")
        val personalityRaw = obj.string("personality")
        val rawMessages = obj?.get("messages") as? List<*>
        return when {
            eventKey == null || moodRaw == null -> null
            personalityRaw == null || rawMessages == null -> null
            else -> PetMessageKey(
                eventKey = eventKey,
                mood = PetEmotion.valueOf(moodRaw),
                personality = PetPersonality.valueOf(personalityRaw),
            ) to rawMessages.mapNotNull { it as? String }
        }
    }

    private class JsonReader(private val input: String) {
        private var pos = 0

        fun readValue(): Any? {
            skipWhitespace()
            if (pos >= input.length) error("Unexpected end of JSON")
            return when (val ch = input[pos]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                else -> error("Unexpected JSON token '$ch' at position $pos")
            }
        }

        private fun readObject(): Map<String, Any?> {
            pos++ // '{'
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (peek() == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = readString()
                skipWhitespace()
                expect(':')
                val value = readValue()
                map[key] = value
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> error("Expected ',' or '}' at position $pos")
                }
            }
        }

        private fun readArray(): List<Any?> {
            pos++ // '['
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(readValue())
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> error("Expected ',' or ']' at position $pos")
                }
            }
        }

        private fun readString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < input.length) {
                val ch = input[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> sb.append(readEscape())
                    else -> sb.append(ch)
                }
            }
            error("Unterminated string literal")
        }

        private fun readEscape(): Char {
            if (pos >= input.length) error("Unterminated escape sequence")
            return when (val esc = input[pos++]) {
                '"', '\\', '/' -> esc
                'b' -> '\b'
                'f' -> '\u000C'
                'n' -> '\n'
                'r' -> '\r'
                't' -> '\t'
                'u' -> {
                    val hex = input.substring(pos, pos + UNICODE_HEX_LENGTH)
                    pos += UNICODE_HEX_LENGTH
                    hex.toInt(HEX_RADIX).toChar()
                }
                else -> error("Invalid escape '\\$esc'")
            }
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) {
                pos++
            }
        }

        private fun peek(): Char {
            if (pos >= input.length) error("Unexpected end of JSON")
            return input[pos]
        }

        private fun expect(expected: Char) {
            if (pos >= input.length || input[pos] != expected) {
                error("Expected '$expected' at position $pos")
            }
            pos++
        }
    }
}
