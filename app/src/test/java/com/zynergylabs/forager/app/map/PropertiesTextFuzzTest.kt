package com.zynergylabs.forager.app.map

import java.io.ByteArrayOutputStream
import java.util.Properties
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * [PropertiesText], the common properties-file text the iPhone reads and writes its offline-region metadata with (dispatch
 * 2026-12-18-01), against `java.util.Properties` on this JDK: what it parses, and what it stores. Android itself reads and
 * writes with `java.util.Properties`; this is the check that the iPhone's copy of the rules is the same.
 */
class PropertiesTextFuzzTest {

    private fun javaLoad(bytes: ByteArray): PropertiesLoad = try {
        val p = Properties().apply { load(bytes.inputStream()) }
        PropertiesLoad.Loaded(p.stringPropertyNames().associateWith { p.getProperty(it) })
    } catch (e: IllegalArgumentException) {
        PropertiesLoad.Malformed(e.message)
    }

    private fun javaStoreWithoutDate(entries: Map<String, String>): ByteArray {
        val p = Properties().apply { entries.forEach { (k, v) -> setProperty(k, v) } }
        val out = ByteArrayOutputStream().also { p.store(it, null) }.toByteArray()
        return out.copyOfRange(out.indexOf('\n'.code.toByte()) + 1, out.size)
    }

    /** Bytes weighted towards everything the format gives a meaning to. */
    private val alphabet: ByteArray = (
        "\\\\\\\\uuu==::  \t\u000C\r\r\n\n\n##!!aZ09fF" .map { it.code.toByte() } +
            listOf(0x00, 0x7F, 0x80, 0xA0, 0xE9, 0xFF).map { it.toByte() }
        ).toByteArray()

    @Test
    fun `random bytes parse as java util Properties loads them`() {
        val random = Random(20261218)
        repeat(200_000) { case ->
            val bytes = ByteArray(random.nextInt(0, 40)) { alphabet[random.nextInt(alphabet.size)] }
            assertEquals("case $case: ${bytes.joinToString(",")}", javaLoad(bytes), PropertiesText.parse(bytes))
        }
    }

    @Test
    fun `stored files, shuffled, rewrapped and commented, parse as java util Properties loads them`() {
        val random = Random(18)
        repeat(20_000) { case ->
            val entries = (0 until random.nextInt(1, 6)).associate { randomText(random) to randomText(random) }
            var text = String(javaStoreWithoutDate(entries), Charsets.ISO_8859_1).lines().filter { it.isNotEmpty() }.shuffled(random)
                .flatMap { line ->
                    buildList {
                        if (random.nextInt(4) == 0) add(if (random.nextBoolean()) "# a comment \\" else "  ! another")
                        if (random.nextInt(3) == 0 && line.length > 2) {
                            val cut = random.nextInt(1, line.length)
                            add(line.substring(0, cut) + "\\")
                            add(" ".repeat(random.nextInt(3)) + line.substring(cut))
                        } else {
                            add(line)
                        }
                    }
                }.joinToString("\n")
            text = when (random.nextInt(3)) {
                0 -> text.replace("\n", "\r\n")
                1 -> text.replace("\n", "\r")
                else -> text
            }
            if (random.nextBoolean()) text += "\n"
            val bytes = text.toByteArray(Charsets.ISO_8859_1)
            assertEquals("case $case", javaLoad(bytes), PropertiesText.parse(bytes))
        }
    }

    @Test
    fun `store writes what java util Properties stores on this JDK, without its date line`() {
        val random = Random(1218)
        repeat(20_000) { case ->
            val entries = (0 until random.nextInt(0, 8)).associate { randomText(random) to randomText(random) }
            assertEquals("case $case", String(javaStoreWithoutDate(entries), Charsets.ISO_8859_1), String(PropertiesText.store(entries), Charsets.ISO_8859_1))
        }
    }

    private fun randomText(random: Random): String = buildString {
        repeat(random.nextInt(0, 12)) {
            append(
                when (random.nextInt(8)) {
                    0 -> " =:#!\\\t\n\r\u000C".random(random)
                    1 -> random.nextInt(0, 0x20).toChar()
                    2 -> random.nextInt(0x7F, 0x100).toChar()
                    3 -> random.nextInt(0x100, 0xD800).toChar()
                    4 -> random.nextInt(0xD800, 0xE000).toChar()
                    5 -> random.nextInt(0xE000, 0x10000).toChar()
                    else -> random.nextInt(0x20, 0x7F).toChar()
                },
            )
        }
    }
}
