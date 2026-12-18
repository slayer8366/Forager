package com.zynergylabs.forager.app.map

import com.zynergylabs.forager.app.domain.model.Region
import java.util.Properties
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The offline-region metadata bytes Android has written, read by the code that now reads them from `:shared` (dispatch
 * 2026-12-18-01): `fixtures/offline-metadata-golden/golden.tsv` holds today's encoder's output on five Android images
 * (API 26 to 37) and on this JDK, for 136 inputs. On the phones the keys come out in hash-table order (two orders
 * across those images); on this JDK, sorted. Both kinds must read back as the inputs, and the common parser the iPhone
 * uses must read every one as `java.util.Properties` does.
 */
class OfflineRegionMetadataGoldenTest {

    private class Row(val source: String, val id: Int, val metadata: RegionMetadata, val bytes: ByteArray)

    private val rows: List<Row> by lazy {
        val text = checkNotNull(javaClass.classLoader!!.getResource("fixtures/offline-metadata-golden/golden.tsv")).readText()
        text.lineSequence().filter { it.isNotEmpty() && !it.startsWith("#") }.map { line ->
            val (source, id, inputs, hex) = line.split('\t')
            Row(source, id.toInt(), metadataOf(inputs), hexBytes(hex))
        }.toList()
    }

    private fun metadataOf(inputs: String): RegionMetadata {
        val f = inputs.split(',')
        val name = f[0].chunked(4).map { it.toInt(16).toChar() }.joinToString("")
        fun bits(s: String) = Double.fromBits(java.lang.Long.parseUnsignedLong(s, 16))
        return RegionMetadata(name, Region(bits(f[1]), bits(f[2]), f[3].toInt()), bits(f[4]), bits(f[5]), f[6].toLong())
    }

    private fun hexBytes(hex: String) = ByteArray(hex.length / 2) { hex.substring(2 * it, 2 * it + 2).toInt(16).toByte() }

    private fun javaLoad(bytes: ByteArray): Map<String, String> {
        val p = Properties().apply { load(bytes.inputStream()) }
        return p.stringPropertyNames().associateWith { p.getProperty(it) }
    }

    private fun lines(bytes: ByteArray) = String(bytes, Charsets.ISO_8859_1).split('\n')

    @Test
    fun `the file holds every input from every source`() {
        val bySource = rows.groupBy { it.source }
        assertEquals(setOf("jvm-21", "art-26", "art-30", "art-33", "art-35", "art-37.2"), bySource.keys)
        bySource.values.forEach { assertEquals((0 until 136).toList(), it.map { row -> row.id }) }
    }

    @Test
    fun `every blob a phone or this JDK wrote reads back as its inputs`() {
        rows.forEach { row ->
            assertEquals("${row.source} ${row.id}", RegionMetadataRead.Parsed(row.metadata), row.bytes.readRegionMetadata())
        }
    }

    @Test
    fun `the common parser reads every blob as java util Properties does`() {
        rows.forEach { row ->
            assertEquals("${row.source} ${row.id}", PropertiesLoad.Loaded(javaLoad(row.bytes)), PropertiesText.parse(row.bytes))
        }
    }

    @Test
    fun `Android's encoder on this JDK writes the JDK's rows, apart from the date line`() {
        rows.filter { it.source == "jvm-21" }.forEach { row ->
            val written = lines(row.metadata.toBytes())
            val golden = lines(row.bytes)
            assertTrue(written[0].startsWith("#") && golden[0].startsWith("#"))
            assertEquals("${row.id}", golden.drop(1), written.drop(1))
        }
    }

    @Test
    fun `the phones' blobs differ from this JDK's only in the date line and the order of the keys`() {
        val jvm = rows.filter { it.source == "jvm-21" }.associateBy { it.id }
        val orders = mutableSetOf<List<String>>()
        rows.filter { it.source != "jvm-21" }.forEach { row ->
            val phone = lines(row.bytes).drop(1)
            assertEquals("${row.source} ${row.id}", lines(jvm.getValue(row.id).bytes).drop(1).sorted(), phone.sorted())
            orders += phone.filter { it.isNotEmpty() }.map { it.substringBefore('=') }
        }
        assertTrue("phones write the keys unsorted: $orders", orders.none { it == it.sorted() })
    }

    @Test
    fun `the iPhone's writer is what this JDK stores, without the date line, and reads back the same`() {
        rows.filter { it.source == "jvm-21" }.forEach { row ->
            val ios = row.metadata.encodeRegionMetadata()
            assertEquals("${row.id}", lines(row.bytes).drop(1), lines(ios))
            assertEquals("${row.id}", javaLoad(row.bytes), javaLoad(ios))
            assertEquals("${row.id}", RegionMetadataRead.Parsed(row.metadata), ios.readRegionMetadata())
        }
    }
}
