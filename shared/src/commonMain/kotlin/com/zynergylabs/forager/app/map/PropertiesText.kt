package com.zynergylabs.forager.app.map

/**
 * The properties-file text of `java.util.Properties`, in common code, for the iPhone's offline-region metadata (dispatch
 * 2026-12-18-01). Written from the specification of `Properties.load(InputStream)` and `Properties.store(OutputStream, ...)`
 * as Java 21 documents them, not from OpenJDK's source. Android does not use it: there `loadRegionMetadataProperties` is
 * `java.util.Properties` itself. `PropertiesTextFuzzTest` in `:app` compares [parse] with `java.util.Properties.load`, and
 * [store] with `store`, on the JVM.
 */
object PropertiesText {

    /**
     * Loads [bytes] as `Properties.load(InputStream)`: each byte is one ISO 8859-1 character; natural lines end at `\n`,
     * `\r` or `\r\n`; a line whose first non-blank character is `#` or `!` is a comment; blank lines are skipped; an odd
     * number of backslashes at a line's end joins the next line, whose leading blanks are dropped; the key ends at the first
     * unescaped `=`, `:` or blank, and blanks and one `=` or `:` after it are skipped; `\t`, `\n`, `\r`, `\f` and `\uXXXX`
     * are unescaped and any other escaped character stands for itself; a later key replaces an earlier one. A `\u` without
     * four hex digits is refused with Java's own message.
     */
    fun parse(bytes: ByteArray): PropertiesLoad {
        val reader = LineReader(bytes)
        val entries = LinkedHashMap<String, String>()
        while (true) {
            val line = reader.readLine() ?: break
            val limit = line.length
            var keyLen = 0
            var valueStart = limit
            var hasSeparator = false
            var precedingBackslash = false
            while (keyLen < limit) {
                val c = line[keyLen]
                if ((c == '=' || c == ':') && !precedingBackslash) {
                    valueStart = keyLen + 1
                    hasSeparator = true
                    break
                } else if ((c == ' ' || c == '\t' || c == '\u000C') && !precedingBackslash) {
                    valueStart = keyLen + 1
                    break
                }
                precedingBackslash = if (c == '\\') !precedingBackslash else false
                keyLen++
            }
            while (valueStart < limit) {
                val c = line[valueStart]
                if (c != ' ' && c != '\t' && c != '\u000C') {
                    if (!hasSeparator && (c == '=' || c == ':')) hasSeparator = true else break
                }
                valueStart++
            }
            val key = unescape(line, 0, keyLen) ?: return PropertiesLoad.Malformed(MALFORMED_UNICODE)
            val value = unescape(line, valueStart, limit) ?: return PropertiesLoad.Malformed(MALFORMED_UNICODE)
            entries[key] = value
        }
        return PropertiesLoad.Loaded(entries)
    }

    /**
     * The text `Properties.store(OutputStream, null)` writes on Java 18 and later for [entries], without its first line (the
     * date comment): keys sorted, each line `key=value` and `\n`; `\\`, `\t`, `\n`, `\r`, `\f`, `=`, `:`, `#`, `!` escaped
     * with a backslash, a space escaped in a key and at a value's start, and every character below U+0020 or above U+007E
     * as `\uXXXX` with upper-case hex. ASCII bytes only.
     */
    fun store(entries: Map<String, String>): ByteArray {
        val out = StringBuilder()
        for (key in entries.keys.sorted()) {
            escape(key, escapeSpace = true, out)
            out.append('=')
            escape(entries.getValue(key), escapeSpace = false, out)
            out.append('\n')
        }
        return ByteArray(out.length) { out[it].code.toByte() }
    }

    private fun escape(text: String, escapeSpace: Boolean, out: StringBuilder) {
        for ((x, c) in text.withIndex()) {
            if (c.code > 61 && c.code < 127) {
                if (c == '\\') out.append("\\\\") else out.append(c)
                continue
            }
            when (c) {
                ' ' -> {
                    if (x == 0 || escapeSpace) out.append('\\')
                    out.append(' ')
                }
                '\t' -> out.append("\\t")
                '\n' -> out.append("\\n")
                '\r' -> out.append("\\r")
                '\u000C' -> out.append("\\f")
                '=', ':', '#', '!' -> out.append('\\').append(c)
                else -> if (c.code < 0x0020 || c.code > 0x007E) {
                    out.append("\\u")
                    for (shift in intArrayOf(12, 8, 4, 0)) out.append(HEX[(c.code shr shift) and 0xF])
                } else {
                    out.append(c)
                }
            }
        }
    }

    /** [line] from [start] to [end] with its escapes read, or `null` for a malformed `\u`. */
    private fun unescape(line: CharSequence, start: Int, end: Int): String? {
        val out = StringBuilder(end - start)
        var off = start
        while (off < end) {
            var c = line[off++]
            if (c == '\\') {
                // The line reader never leaves an unescaped backslash last, so a character follows (as in Java).
                if (off >= end) return out.append(c).toString()
                c = line[off++]
                if (c == 'u') {
                    if (off > end - 4) return null
                    var value = 0
                    repeat(4) {
                        val d = line[off++]
                        value = when (d) {
                            in '0'..'9' -> (value shl 4) + (d - '0')
                            in 'a'..'f' -> (value shl 4) + 10 + (d - 'a')
                            in 'A'..'F' -> (value shl 4) + 10 + (d - 'A')
                            else -> return null
                        }
                    }
                    out.append(value.toChar())
                } else {
                    out.append(
                        when (c) {
                            't' -> '\t'
                            'r' -> '\r'
                            'n' -> '\n'
                            'f' -> '\u000C'
                            else -> c
                        },
                    )
                }
            } else {
                out.append(c)
            }
        }
        return out.toString()
    }

    /** Logical lines, as `Properties.LineReader` reads them from a byte stream. */
    private class LineReader(private val bytes: ByteArray) {
        private var off = 0
        private var skipLF = false

        fun readLine(): String? {
            val line = StringBuilder()
            var skipWhiteSpace = true
            var appendedLineBegin = false
            var precedingBackslash = false
            while (true) {
                if (off >= bytes.size) {
                    if (line.isEmpty()) return null
                    return if (precedingBackslash) line.substring(0, line.length - 1) else line.toString()
                }
                val c = (bytes[off++].toInt() and 0xFF).toChar()
                if (skipLF) {
                    skipLF = false
                    if (c == '\n') continue
                }
                if (skipWhiteSpace) {
                    if (c == ' ' || c == '\t' || c == '\u000C') continue
                    if (!appendedLineBegin && (c == '\r' || c == '\n')) continue
                    skipWhiteSpace = false
                    appendedLineBegin = false
                }
                if (line.isEmpty() && (c == '#' || c == '!')) {
                    // A comment: the rest of the natural line goes; at the end of the input the next pass returns null.
                    while (off < bytes.size) {
                        val b = bytes[off++]
                        if (b == '\r'.code.toByte() || b == '\n'.code.toByte()) break
                    }
                    skipWhiteSpace = true
                    continue
                }
                if (c != '\n' && c != '\r') {
                    line.append(c)
                    precedingBackslash = if (c == '\\') !precedingBackslash else false
                } else {
                    if (line.isEmpty()) {
                        skipWhiteSpace = true
                        continue
                    }
                    if (off >= bytes.size) {
                        return if (precedingBackslash) line.substring(0, line.length - 1) else line.toString()
                    }
                    if (precedingBackslash) {
                        line.setLength(line.length - 1)
                        skipWhiteSpace = true
                        appendedLineBegin = true
                        precedingBackslash = false
                        if (c == '\r') skipLF = true
                    } else {
                        return line.toString()
                    }
                }
            }
        }
    }

    private const val MALFORMED_UNICODE = "Malformed \\uxxxx encoding."
    private val HEX = "0123456789ABCDEF".toCharArray()
}
