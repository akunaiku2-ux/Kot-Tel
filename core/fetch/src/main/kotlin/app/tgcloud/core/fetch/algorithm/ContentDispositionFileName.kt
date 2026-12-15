package app.tgcloud.core.fetch.algorithm

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.util.Locale

internal object ContentDispositionFileName {
    internal fun parse(header: String?): String? {
        if (header.isNullOrBlank()) return null
        val parameters = parseParameters(header)
        val extended = parameters[EXTENDED_FILENAME]?.let(::decodeExtendedValue)
        return extended ?: parameters[FILENAME]
    }

    private fun parseParameters(header: String): Map<String, String> {
        val segments = splitParameters(header)
        return segments
            .drop(1)
            .mapNotNull { segment ->
                val separator = segment.indexOf('=')
                if (separator <= 0) return@mapNotNull null
                val name = segment.substring(0, separator).trim().lowercase(Locale.ROOT)
                if (name.isEmpty()) return@mapNotNull null
                val value = segment.substring(separator + 1).trim()
                name to value
            }.toMap()
    }

    private fun splitParameters(header: String): List<String> {
        val segments = mutableListOf<String>()
        val current = StringBuilder()
        var quoted = false
        var escaped = false
        header.forEach { character ->
            when {
                escaped -> {
                    current.append(character)
                    escaped = false
                }

                quoted && character == '\\' -> escaped = true
                character == '"' -> quoted = !quoted
                character == ';' && !quoted -> {
                    segments += current.toString()
                    current.clear()
                }

                else -> current.append(character)
            }
        }
        if (escaped) current.append('\\')
        segments += current.toString()
        return segments
    }

    @Suppress("SwallowedException")
    private fun decodeExtendedValue(value: String): String? {
        val charsetSeparator = value.indexOf('\'')
        val languageSeparator = value.indexOf('\'', charsetSeparator + 1)
        if (charsetSeparator <= 0 || languageSeparator < 0) return null
        val charset =
            try {
                Charset.forName(value.substring(0, charsetSeparator))
            } catch (_: IllegalArgumentException) {
                return null
            }
        val encoded = value.substring(languageSeparator + 1)
        val bytes = ByteArrayOutputStream(encoded.length)
        var index = 0
        while (index < encoded.length) {
            val character = encoded[index]
            if (character == '%') {
                if (index + 2 >= encoded.length) return null
                val high = encoded[index + 1].digitToIntOrNull(16) ?: return null
                val low = encoded[index + 2].digitToIntOrNull(16) ?: return null
                bytes.write((high shl 4) or low)
                index += 3
            } else {
                if (character.code > ASCII_MAX) return null
                bytes.write(character.code)
                index++
            }
        }
        return try {
            charset
                .newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes.toByteArray()))
                .toString()
        } catch (_: CharacterCodingException) {
            null
        }
    }

    private const val ASCII_MAX = 0x7f
    private const val EXTENDED_FILENAME = "filename*"
    private const val FILENAME = "filename"
}
