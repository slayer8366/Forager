package com.zynergylabs.forager.app.map

import com.zynergylabs.forager.app.domain.model.Region
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The offline-region metadata format on both phones (dispatch 2026-12-18-01): the common copy of `:app`'s
 * `MapLibreOfflineRegionMetadataTest`, with the iPhone's writer in place of Android's, and the blobs Android phones wrote
 * (two of `:app`'s golden sources, API 26 and API 35, whose keys come out in two different orders; every input but the
 * very long name), which every reader must read as their inputs. Positions are within 0.01 of 0,0.
 */
class OfflineRegionMetadataCommonTest {

    private val metadata = RegionMetadata(
        name = "Chanterelle Ridge",
        region = Region(lat = 0.0037, lng = -0.0069, radiusKm = 15),
        minZoom = 10.0,
        maxZoom = 15.0,
        downloadedAtEpochMillis = 1_755_000_000_000L,
    )

    private fun text(bytes: ByteArray) = bytes.decodeToString()

    @Test
    fun roundTripsEveryFieldThroughBytes() {
        assertEquals(metadata, metadata.encodeRegionMetadata().toRegionMetadata())
    }

    @Test
    fun emptyBytesAreNotAValidRegion() {
        assertNull(ByteArray(0).toRegionMetadata())
    }

    @Test
    fun garbageBytesReadAsNoRegion() {
        assertNull(byteArrayOf(-1, 0, 1, 2, 3).toRegionMetadata())
    }

    @Test
    fun aMissingFieldIsNamedInTheReason() {
        val incomplete = text(metadata.encodeRegionMetadata()).lineSequence().filterNot { it.startsWith("downloadedAtEpochMillis") }.joinToString("\n")
        assertEquals(RegionMetadataRead.Unreadable("no downloadedAtEpochMillis"), incomplete.encodeToByteArray().readRegionMetadata())
    }

    @Test
    fun aValueThatIsNotANumberIsNamedWithWhatItHeld() {
        val bad = text(metadata.encodeRegionMetadata()).replace(Regex("region\\.lat=.*"), "region.lat=north")
        assertEquals(RegionMetadataRead.Unreadable("region.lat is not a number: 'north'"), bad.encodeToByteArray().readRegionMetadata())
    }

    @Test
    fun aMalformedUnicodeEscapeIsNotAPropertiesFile() {
        val bad = text(metadata.encodeRegionMetadata()).replace("region.name=", "region.name=\\u00G1")
        assertEquals(RegionMetadataRead.Unreadable("not a properties file (Malformed \\uxxxx encoding.)"), bad.encodeToByteArray().readRegionMetadata())
    }

    @Test
    fun goodBytesReadAsTheMetadata() {
        assertEquals(RegionMetadataRead.Parsed(metadata), metadata.encodeRegionMetadata().readRegionMetadata())
    }

    @Test
    fun everyBlobAnAndroidPhoneWroteReadsAsItsInputs() {
        val blobs = PHONE_BLOBS.split(SEPARATOR).filter { it.isNotEmpty() }
        assertEquals(270, blobs.size)
        blobs.forEach { entry ->
            val header = entry.substringBefore('\n')
            val (source, id, inputs) = header.split('\t')
            val bytes = entry.substringAfter('\n').encodeToByteArray()
            assertEquals(RegionMetadataRead.Parsed(metadataOf(inputs)), bytes.readRegionMetadata(), "$source $id")
        }
    }

    private fun metadataOf(inputs: String): RegionMetadata {
        val f = inputs.split(',')
        val name = f[0].chunked(4).map { it.toInt(16).toChar() }.joinToString("")
        fun bits(s: String) = Double.fromBits(s.toULong(16).toLong())
        return RegionMetadata(name, Region(bits(f[1]), bits(f[2]), f[3].toInt()), bits(f[4]), bits(f[5]), f[6].toLong())
    }

    private companion object {
        const val SEPARATOR = "~~~~\n"

        /** Each entry: "source TAB id TAB inputs", a line end, then the bytes the phone wrote (ASCII), then [SEPARATOR]. */
        val PHONE_BLOBS = """art-26	0	0052006500670069006f006e00200031,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=Region 1
downloadedAtEpochMillis=1755000000000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	1	,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=
downloadedAtEpochMillis=1755000000000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	2	0020,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=\ 
downloadedAtEpochMillis=1755000000000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	3	00200020006c0065006100640069006e0067,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=\  leading
downloadedAtEpochMillis=1755000000000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	4	0074007200610069006c0069006e006700200020,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=trailing  
downloadedAtEpochMillis=1755000000000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	5	0061003d0062003a00630023006400210065,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=a\=b\:c\#d\!e
downloadedAtEpochMillis=1755000000000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	6	0023007300740061007200740073002000770069007400680020006100200068006100730068,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=\#starts with a hash
downloadedAtEpochMillis=1755000000000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	7	00210073007400610072007400730020007700690074006800200061002000620061006e0067,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=\!starts with a bang
downloadedAtEpochMillis=1755000000000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	8	006200610063006b005c0073006c006100730068,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=back\\slash
downloadedAtEpochMillis=1755000000000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	9	00740061006200090068006500720065,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=tab\there
downloadedAtEpochMillis=1755000000000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	10	006c0069006e0065000a0062007200650061006b,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=line\nbreak
downloadedAtEpochMillis=1755000000000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	11	00630061007200720069006100670065000d00720065007400750072006e,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=carriage\rreturn
downloadedAtEpochMillis=1755000000000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	12	0066006f0072006d000c0066006500650064,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=form\ffeed
downloadedAtEpochMillis=1755000000000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	13	006e0075006c006c00000063006800610072,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=null\u0000char
downloadedAtEpochMillis=1755000000000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	14	00640065006c007f0063006800610072,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=del\u007Fchar
downloadedAtEpochMillis=1755000000000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	15	006c006100740069006e002000e900ff00a0,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=latin \u00E9\u00FF\u00A0
downloadedAtEpochMillis=1755000000000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	16	0073006e006f007700202603,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=snow \u2603
downloadedAtEpochMillis=1755000000000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	17	0063006a006b002068ee6797,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=cjk \u68EE\u6797
downloadedAtEpochMillis=1755000000000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	18	006d0075007300680072006f006f006d0020d83cdf44,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=mushroom \uD83C\uDF44
downloadedAtEpochMillis=1755000000000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	19	006c006f006e00650020d83c00200073007500720072006f0067006100740065,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=lone \uD83C surrogate
downloadedAtEpochMillis=1755000000000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	20	003d,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=\=
downloadedAtEpochMillis=1755000000000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	21	003a,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=\:
downloadedAtEpochMillis=1755000000000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	22	005c,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=\\
downloadedAtEpochMillis=1755000000000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	23	005c007500300030003400310020006e006f007400200061006e0020006500730063006100700065,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=\\u0041 not an escape
downloadedAtEpochMillis=1755000000000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	24	006b00650079003d00760061006c00750065000a0072006500670069006f006e002e006c00610074003d0030002e003000300039,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=key\=value\nregion.lat\=0.009
downloadedAtEpochMillis=1755000000000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	26	006c0061007400200030002e0030,0,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=lat 0.0
downloadedAtEpochMillis=0
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	27	006c006e006700200030002e0030,0,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=lng 0.0
downloadedAtEpochMillis=0
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	28	0062006f0074006800200030002e0030,0,8000000000000000,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=both 0.0
downloadedAtEpochMillis=0
region.lng=-0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	29	006c006100740020002d0030002e0030,8000000000000000,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=-0.0
region.maxZoom=15.0
region.name=lat -0.0
downloadedAtEpochMillis=0
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	30	006c006e00670020002d0030002e0030,0,8000000000000000,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=lng -0.0
downloadedAtEpochMillis=0
region.lng=-0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	31	0062006f007400680020002d0030002e0030,8000000000000000,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=-0.0
region.maxZoom=15.0
region.name=both -0.0
downloadedAtEpochMillis=0
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	32	006c0061007400200030002e003000300031,3f50624dd2f1a9fc,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.001
region.maxZoom=15.0
region.name=lat 0.001
downloadedAtEpochMillis=0
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	33	006c006e006700200030002e003000300031,0,3f50624dd2f1a9fc,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=lng 0.001
downloadedAtEpochMillis=0
region.lng=0.001
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	34	0062006f0074006800200030002e003000300031,3f50624dd2f1a9fc,bf50624dd2f1a9fc,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.001
region.maxZoom=15.0
region.name=both 0.001
downloadedAtEpochMillis=0
region.lng=-0.001
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	35	006c006100740020002d0030002e003000300031,bf50624dd2f1a9fc,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=-0.001
region.maxZoom=15.0
region.name=lat -0.001
downloadedAtEpochMillis=0
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	36	006c006e00670020002d0030002e003000300031,0,bf50624dd2f1a9fc,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=lng -0.001
downloadedAtEpochMillis=0
region.lng=-0.001
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	37	0062006f007400680020002d0030002e003000300031,bf50624dd2f1a9fc,3f50624dd2f1a9fc,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=-0.001
region.maxZoom=15.0
region.name=both -0.001
downloadedAtEpochMillis=0
region.lng=0.001
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	38	006c0061007400200030002e003000300035,3f747ae147ae147b,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.005
region.maxZoom=15.0
region.name=lat 0.005
downloadedAtEpochMillis=0
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	39	006c006e006700200030002e003000300035,0,3f747ae147ae147b,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=lng 0.005
downloadedAtEpochMillis=0
region.lng=0.005
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	40	0062006f0074006800200030002e003000300035,3f747ae147ae147b,bf747ae147ae147b,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.005
region.maxZoom=15.0
region.name=both 0.005
downloadedAtEpochMillis=0
region.lng=-0.005
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	41	006c006100740020002d0030002e003000300035,bf747ae147ae147b,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=-0.005
region.maxZoom=15.0
region.name=lat -0.005
downloadedAtEpochMillis=0
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	42	006c006e00670020002d0030002e003000300035,0,bf747ae147ae147b,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=lng -0.005
downloadedAtEpochMillis=0
region.lng=-0.005
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	43	0062006f007400680020002d0030002e003000300035,bf747ae147ae147b,3f747ae147ae147b,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=-0.005
region.maxZoom=15.0
region.name=both -0.005
downloadedAtEpochMillis=0
region.lng=0.005
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	44	006c0061007400200030002e00300030003900390039,3f8475a31a4bdba1,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.00999
region.maxZoom=15.0
region.name=lat 0.00999
downloadedAtEpochMillis=0
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	45	006c006e006700200030002e00300030003900390039,0,3f8475a31a4bdba1,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=lng 0.00999
downloadedAtEpochMillis=0
region.lng=0.00999
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	46	0062006f0074006800200030002e00300030003900390039,3f8475a31a4bdba1,bf8475a31a4bdba1,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.00999
region.maxZoom=15.0
region.name=both 0.00999
downloadedAtEpochMillis=0
region.lng=-0.00999
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	47	006c006100740020002d0030002e00300030003900390039,bf8475a31a4bdba1,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=-0.00999
region.maxZoom=15.0
region.name=lat -0.00999
downloadedAtEpochMillis=0
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	48	006c006e00670020002d0030002e00300030003900390039,0,bf8475a31a4bdba1,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=lng -0.00999
downloadedAtEpochMillis=0
region.lng=-0.00999
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	49	0062006f007400680020002d0030002e00300030003900390039,bf8475a31a4bdba1,3f8475a31a4bdba1,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=-0.00999
region.maxZoom=15.0
region.name=both -0.00999
downloadedAtEpochMillis=0
region.lng=0.00999
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	50	006c0061007400200030002e00300031,3f847ae147ae147b,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.01
region.maxZoom=15.0
region.name=lat 0.01
downloadedAtEpochMillis=0
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	51	006c006e006700200030002e00300031,0,3f847ae147ae147b,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=lng 0.01
downloadedAtEpochMillis=0
region.lng=0.01
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	52	0062006f0074006800200030002e00300031,3f847ae147ae147b,bf847ae147ae147b,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.01
region.maxZoom=15.0
region.name=both 0.01
downloadedAtEpochMillis=0
region.lng=-0.01
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	53	006c006100740020002d0030002e00300031,bf847ae147ae147b,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=-0.01
region.maxZoom=15.0
region.name=lat -0.01
downloadedAtEpochMillis=0
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	54	006c006e00670020002d0030002e00300031,0,bf847ae147ae147b,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=lng -0.01
downloadedAtEpochMillis=0
region.lng=-0.01
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	55	0062006f007400680020002d0030002e00300031,bf847ae147ae147b,3f847ae147ae147b,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=-0.01
region.maxZoom=15.0
region.name=both -0.01
downloadedAtEpochMillis=0
region.lng=0.01
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	56	006c0061007400200031002e00300045002d0034,3f1a36e2eb1c432d,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=1.0E-4
region.maxZoom=15.0
region.name=lat 1.0E-4
downloadedAtEpochMillis=0
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	57	006c006e006700200031002e00300045002d0034,0,3f1a36e2eb1c432d,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=lng 1.0E-4
downloadedAtEpochMillis=0
region.lng=1.0E-4
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	58	0062006f0074006800200031002e00300045002d0034,3f1a36e2eb1c432d,bf1a36e2eb1c432d,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=1.0E-4
region.maxZoom=15.0
region.name=both 1.0E-4
downloadedAtEpochMillis=0
region.lng=-1.0E-4
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	59	006c006100740020002d0031002e00300045002d0034,bf1a36e2eb1c432d,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=-1.0E-4
region.maxZoom=15.0
region.name=lat -1.0E-4
downloadedAtEpochMillis=0
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	60	006c006e00670020002d0031002e00300045002d0034,0,bf1a36e2eb1c432d,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=lng -1.0E-4
downloadedAtEpochMillis=0
region.lng=-1.0E-4
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	61	0062006f007400680020002d0031002e00300045002d0034,bf1a36e2eb1c432d,3f1a36e2eb1c432d,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=-1.0E-4
region.maxZoom=15.0
region.name=both -1.0E-4
downloadedAtEpochMillis=0
region.lng=1.0E-4
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	62	006c0061007400200031002e00300045002d0037,3e7ad7f29abcaf48,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=1.0E-7
region.maxZoom=15.0
region.name=lat 1.0E-7
downloadedAtEpochMillis=0
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	63	006c006e006700200031002e00300045002d0037,0,3e7ad7f29abcaf48,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=lng 1.0E-7
downloadedAtEpochMillis=0
region.lng=1.0E-7
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	64	0062006f0074006800200031002e00300045002d0037,3e7ad7f29abcaf48,be7ad7f29abcaf48,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=1.0E-7
region.maxZoom=15.0
region.name=both 1.0E-7
downloadedAtEpochMillis=0
region.lng=-1.0E-7
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	65	006c0061007400200030002e003000300031003200330034003500360037003800390030003100320033,3f543a272d9e0617,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.001234567890123
region.maxZoom=15.0
region.name=lat 0.001234567890123
downloadedAtEpochMillis=0
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	66	006c006e006700200030002e003000300031003200330034003500360037003800390030003100320033,0,3f543a272d9e0617,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=lng 0.001234567890123
downloadedAtEpochMillis=0
region.lng=0.001234567890123
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	67	0062006f0074006800200030002e003000300031003200330034003500360037003800390030003100320033,3f543a272d9e0617,bf543a272d9e0617,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.001234567890123
region.maxZoom=15.0
region.name=both 0.001234567890123
downloadedAtEpochMillis=0
region.lng=-0.001234567890123
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	68	006c0061007400200030002e003000300039003900390039003900390039003900390039003900390039003900390038,3f847ae147ae147a,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.009999999999999998
region.maxZoom=15.0
region.name=lat 0.009999999999999998
downloadedAtEpochMillis=0
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	69	006c006e006700200030002e003000300039003900390039003900390039003900390039003900390039003900390038,0,3f847ae147ae147a,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=lng 0.009999999999999998
downloadedAtEpochMillis=0
region.lng=0.009999999999999998
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	70	0062006f0074006800200030002e003000300039003900390039003900390039003900390039003900390039003900390038,3f847ae147ae147a,bf847ae147ae147a,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.009999999999999998
region.maxZoom=15.0
region.name=both 0.009999999999999998
downloadedAtEpochMillis=0
region.lng=-0.009999999999999998
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	71	006c0061007400200034002e00390045002d003300320034,1,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=4.9E-324
region.maxZoom=15.0
region.name=lat 4.9E-324
downloadedAtEpochMillis=0
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	72	006c006e006700200034002e00390045002d003300320034,0,1,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=lng 4.9E-324
downloadedAtEpochMillis=0
region.lng=4.9E-324
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	73	0062006f0074006800200034002e00390045002d003300320034,1,8000000000000001,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=4.9E-324
region.maxZoom=15.0
region.name=both 4.9E-324
downloadedAtEpochMillis=0
region.lng=-4.9E-324
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	74	006c006100740020002d0034002e00390045002d003300320034,8000000000000001,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=-4.9E-324
region.maxZoom=15.0
region.name=lat -4.9E-324
downloadedAtEpochMillis=0
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	75	006c006e00670020002d0034002e00390045002d003300320034,0,8000000000000001,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=lng -4.9E-324
downloadedAtEpochMillis=0
region.lng=-4.9E-324
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	76	0062006f007400680020002d0034002e00390045002d003300320034,8000000000000001,1,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=-4.9E-324
region.maxZoom=15.0
region.name=both -4.9E-324
downloadedAtEpochMillis=0
region.lng=4.9E-324
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	77	006c0061007400200032002e00320032003500300037003300380035003800350030003700320030003100340045002d003300300038,10000000000000,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=2.2250738585072014E-308
region.maxZoom=15.0
region.name=lat 2.2250738585072014E-308
downloadedAtEpochMillis=0
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	78	006c006e006700200032002e00320032003500300037003300380035003800350030003700320030003100340045002d003300300038,0,10000000000000,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=lng 2.2250738585072014E-308
downloadedAtEpochMillis=0
region.lng=2.2250738585072014E-308
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	79	0062006f0074006800200032002e00320032003500300037003300380035003800350030003700320030003100340045002d003300300038,10000000000000,8010000000000000,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=2.2250738585072014E-308
region.maxZoom=15.0
region.name=both 2.2250738585072014E-308
downloadedAtEpochMillis=0
region.lng=-2.2250738585072014E-308
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	80	006c0061007400200030002e0030003000310032003300340035003600370038003900300031003200330034003500360037,3f543a272d9e0e51,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0012345678901234567
region.maxZoom=15.0
region.name=lat 0.0012345678901234567
downloadedAtEpochMillis=0
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	81	006c006e006700200030002e0030003000310032003300340035003600370038003900300031003200330034003500360037,0,3f543a272d9e0e51,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=lng 0.0012345678901234567
downloadedAtEpochMillis=0
region.lng=0.0012345678901234567
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	82	0062006f0074006800200030002e0030003000310032003300340035003600370038003900300031003200330034003500360037,3f543a272d9e0e51,bf543a272d9e0e51,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0012345678901234567
region.maxZoom=15.0
region.name=both 0.0012345678901234567
downloadedAtEpochMillis=0
region.lng=-0.0012345678901234567
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	83	006c0061007400200030002e0030003000330033003300330033003300330033003300330033003300330033003300330035,3f6b4e81b4e81b4f,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0033333333333333335
region.maxZoom=15.0
region.name=lat 0.0033333333333333335
downloadedAtEpochMillis=0
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	84	006c006e006700200030002e0030003000330033003300330033003300330033003300330033003300330033003300330035,0,3f6b4e81b4e81b4f,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=lng 0.0033333333333333335
downloadedAtEpochMillis=0
region.lng=0.0033333333333333335
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	85	0062006f0074006800200030002e0030003000330033003300330033003300330033003300330033003300330033003300330035,3f6b4e81b4e81b4f,bf6b4e81b4e81b4f,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0033333333333333335
region.maxZoom=15.0
region.name=both 0.0033333333333333335
downloadedAtEpochMillis=0
region.lng=-0.0033333333333333335
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	86	0072006100640069007500730020002d0032003100340037003400380033003600340038,0,0,-2147483648,4024000000000000,402e000000000000,1
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=radius -2147483648
downloadedAtEpochMillis=1
region.lng=0.0
region.radiusKm=-2147483648
region.minZoom=10.0
~~~~
art-26	87	0072006100640069007500730020002d0031,0,0,-1,4024000000000000,402e000000000000,1
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=radius -1
downloadedAtEpochMillis=1
region.lng=0.0
region.radiusKm=-1
region.minZoom=10.0
~~~~
art-26	88	00720061006400690075007300200030,0,0,0,4024000000000000,402e000000000000,1
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=radius 0
downloadedAtEpochMillis=1
region.lng=0.0
region.radiusKm=0
region.minZoom=10.0
~~~~
art-26	89	00720061006400690075007300200031,0,0,1,4024000000000000,402e000000000000,1
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=radius 1
downloadedAtEpochMillis=1
region.lng=0.0
region.radiusKm=1
region.minZoom=10.0
~~~~
art-26	90	00720061006400690075007300200038,0,0,8,4024000000000000,402e000000000000,1
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=radius 8
downloadedAtEpochMillis=1
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	91	007200610064006900750073002000310030,0,0,10,4024000000000000,402e000000000000,1
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=radius 10
downloadedAtEpochMillis=1
region.lng=0.0
region.radiusKm=10
region.minZoom=10.0
~~~~
art-26	92	007200610064006900750073002000310035,0,0,15,4024000000000000,402e000000000000,1
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=radius 15
downloadedAtEpochMillis=1
region.lng=0.0
region.radiusKm=15
region.minZoom=10.0
~~~~
art-26	93	007200610064006900750073002000320034,0,0,24,4024000000000000,402e000000000000,1
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=radius 24
downloadedAtEpochMillis=1
region.lng=0.0
region.radiusKm=24
region.minZoom=10.0
~~~~
art-26	94	007200610064006900750073002000320035,0,0,25,4024000000000000,402e000000000000,1
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=radius 25
downloadedAtEpochMillis=1
region.lng=0.0
region.radiusKm=25
region.minZoom=10.0
~~~~
art-26	95	007200610064006900750073002000350030,0,0,50,4024000000000000,402e000000000000,1
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=radius 50
downloadedAtEpochMillis=1
region.lng=0.0
region.radiusKm=50
region.minZoom=10.0
~~~~
art-26	96	007200610064006900750073002000350031,0,0,51,4024000000000000,402e000000000000,1
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=radius 51
downloadedAtEpochMillis=1
region.lng=0.0
region.radiusKm=51
region.minZoom=10.0
~~~~
art-26	97	00720061006400690075007300200032003100340037003400380033003600340037,0,0,2147483647,4024000000000000,402e000000000000,1
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=radius 2147483647
downloadedAtEpochMillis=1
region.lng=0.0
region.radiusKm=2147483647
region.minZoom=10.0
~~~~
art-26	98	006d0069006e005a006f006f006d00200030002e0030,0,0,8,0,402e000000000000,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=minZoom 0.0
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=0.0
~~~~
art-26	99	006d00610078005a006f006f006d00200030002e0030,0,0,8,4024000000000000,0,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=0.0
region.name=maxZoom 0.0
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	100	006d0069006e005a006f006f006d0020002d0030002e0030,0,0,8,8000000000000000,402e000000000000,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=minZoom -0.0
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=-0.0
~~~~
art-26	101	006d00610078005a006f006f006d0020002d0030002e0030,0,0,8,4024000000000000,8000000000000000,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=-0.0
region.name=maxZoom -0.0
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	102	006d0069006e005a006f006f006d00200031002e00300045002d0034,0,0,8,3f1a36e2eb1c432d,402e000000000000,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=minZoom 1.0E-4
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=1.0E-4
~~~~
art-26	103	006d00610078005a006f006f006d00200031002e00300045002d0034,0,0,8,4024000000000000,3f1a36e2eb1c432d,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=1.0E-4
region.name=maxZoom 1.0E-4
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	104	006d0069006e005a006f006f006d00200039002e0035,0,0,8,4023000000000000,402e000000000000,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=minZoom 9.5
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=9.5
~~~~
art-26	105	006d00610078005a006f006f006d00200039002e0035,0,0,8,4024000000000000,4023000000000000,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=9.5
region.name=maxZoom 9.5
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	106	006d0069006e005a006f006f006d002000310030002e0030,0,0,8,4024000000000000,402e000000000000,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=minZoom 10.0
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	107	006d00610078005a006f006f006d002000310030002e0030,0,0,8,4024000000000000,4024000000000000,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=10.0
region.name=maxZoom 10.0
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	108	006d0069006e005a006f006f006d002000310030002e00320035,0,0,8,4024800000000000,402e000000000000,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=minZoom 10.25
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=10.25
~~~~
art-26	109	006d00610078005a006f006f006d002000310030002e00320035,0,0,8,4024000000000000,4024800000000000,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=10.25
region.name=maxZoom 10.25
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	110	006d0069006e005a006f006f006d002000310034002e003900390039003900390039003900390039003900390039003900390038,0,0,8,402dffffffffffff,402e000000000000,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=minZoom 14.999999999999998
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=14.999999999999998
~~~~
art-26	111	006d00610078005a006f006f006d002000310034002e003900390039003900390039003900390039003900390039003900390038,0,0,8,4024000000000000,402dffffffffffff,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=14.999999999999998
region.name=maxZoom 14.999999999999998
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	112	006d0069006e005a006f006f006d002000310035002e0030,0,0,8,402e000000000000,402e000000000000,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=minZoom 15.0
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=15.0
~~~~
art-26	113	006d00610078005a006f006f006d002000310035002e0030,0,0,8,4024000000000000,402e000000000000,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=maxZoom 15.0
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	114	006d0069006e005a006f006f006d002000310036002e0030,0,0,8,4030000000000000,402e000000000000,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=minZoom 16.0
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=16.0
~~~~
art-26	115	006d00610078005a006f006f006d002000310036002e0030,0,0,8,4024000000000000,4030000000000000,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=16.0
region.name=maxZoom 16.0
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	116	006d0069006e005a006f006f006d002000320032002e0030,0,0,8,4036000000000000,402e000000000000,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=minZoom 22.0
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=22.0
~~~~
art-26	117	006d00610078005a006f006f006d002000320032002e0030,0,0,8,4024000000000000,4036000000000000,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=22.0
region.name=maxZoom 22.0
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	118	006d0069006e005a006f006f006d00200031002e003000450037,0,0,8,416312d000000000,402e000000000000,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=minZoom 1.0E7
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=1.0E7
~~~~
art-26	119	006d00610078005a006f006f006d00200031002e003000450037,0,0,8,4024000000000000,416312d000000000,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=1.0E7
region.name=maxZoom 1.0E7
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	120	006d0069006e005a006f006f006d00200030002e003000300031,0,0,8,3f50624dd2f1a9fc,402e000000000000,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=minZoom 0.001
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=0.001
~~~~
art-26	121	006d00610078005a006f006f006d00200030002e003000300031,0,0,8,4024000000000000,3f50624dd2f1a9fc,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=0.001
region.name=maxZoom 0.001
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	122	006d0069006e005a006f006f006d0020003100320033003400350036002e003700380039,0,0,8,40fe240c9fbe76c9,402e000000000000,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=minZoom 123456.789
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=123456.789
~~~~
art-26	123	006d00610078005a006f006f006d0020003100320033003400350036002e003700380039,0,0,8,4024000000000000,40fe240c9fbe76c9,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=123456.789
region.name=maxZoom 123456.789
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	124	006d0069006e005a006f006f006d00200031002e00370039003700360039003300310033003400380036003200330031003500370045003300300038,0,0,8,7fefffffffffffff,402e000000000000,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=minZoom 1.7976931348623157E308
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=1.7976931348623157E308
~~~~
art-26	125	006d00610078005a006f006f006d00200031002e00370039003700360039003300310033003400380036003200330031003500370045003300300038,0,0,8,4024000000000000,7fefffffffffffff,2
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=1.7976931348623157E308
region.name=maxZoom 1.7976931348623157E308
downloadedAtEpochMillis=2
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	126	0061007400200030,0,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=at 0
downloadedAtEpochMillis=0
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	127	0061007400200031,0,0,8,4024000000000000,402e000000000000,1
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=at 1
downloadedAtEpochMillis=1
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	128	006100740020002d0031,0,0,8,4024000000000000,402e000000000000,-1
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=at -1
downloadedAtEpochMillis=-1
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	129	006100740020003900390039,0,0,8,4024000000000000,402e000000000000,999
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=at 999
downloadedAtEpochMillis=999
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	130	0061007400200031003000300030,0,0,8,4024000000000000,402e000000000000,1000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=at 1000
downloadedAtEpochMillis=1000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	131	0061007400200031003700350035003000300030003000300030003000300030,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=at 1755000000000
downloadedAtEpochMillis=1755000000000
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	132	0061007400200031003700390039003900390039003900390039003900390039,0,0,8,4024000000000000,402e000000000000,1799999999999
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=at 1799999999999
downloadedAtEpochMillis=1799999999999
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	133	006100740020003200350033003400300032003300300030003700390039003900390039,0,0,8,4024000000000000,402e000000000000,253402300799999
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=at 253402300799999
downloadedAtEpochMillis=253402300799999
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	134	0061007400200039003200320033003300370032003000330036003800350034003700370035003800300037,0,0,8,4024000000000000,402e000000000000,9223372036854775807
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=at 9223372036854775807
downloadedAtEpochMillis=9223372036854775807
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-26	135	006100740020002d0039003200320033003300370032003000330036003800350034003700370035003800300038,0,0,8,4024000000000000,402e000000000000,-9223372036854775808
#Fri Dec 18 06:18:08 GMT+00:00 2026
region.lat=0.0
region.maxZoom=15.0
region.name=at -9223372036854775808
downloadedAtEpochMillis=-9223372036854775808
region.lng=0.0
region.radiusKm=8
region.minZoom=10.0
~~~~
art-35	0	0052006500670069006f006e00200031,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1755000000000
region.name=Region 1
region.radiusKm=8
region.lat=0.0
~~~~
art-35	1	,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1755000000000
region.name=
region.radiusKm=8
region.lat=0.0
~~~~
art-35	2	0020,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1755000000000
region.name=\ 
region.radiusKm=8
region.lat=0.0
~~~~
art-35	3	00200020006c0065006100640069006e0067,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1755000000000
region.name=\  leading
region.radiusKm=8
region.lat=0.0
~~~~
art-35	4	0074007200610069006c0069006e006700200020,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1755000000000
region.name=trailing  
region.radiusKm=8
region.lat=0.0
~~~~
art-35	5	0061003d0062003a00630023006400210065,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1755000000000
region.name=a\=b\:c\#d\!e
region.radiusKm=8
region.lat=0.0
~~~~
art-35	6	0023007300740061007200740073002000770069007400680020006100200068006100730068,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1755000000000
region.name=\#starts with a hash
region.radiusKm=8
region.lat=0.0
~~~~
art-35	7	00210073007400610072007400730020007700690074006800200061002000620061006e0067,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1755000000000
region.name=\!starts with a bang
region.radiusKm=8
region.lat=0.0
~~~~
art-35	8	006200610063006b005c0073006c006100730068,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1755000000000
region.name=back\\slash
region.radiusKm=8
region.lat=0.0
~~~~
art-35	9	00740061006200090068006500720065,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1755000000000
region.name=tab\there
region.radiusKm=8
region.lat=0.0
~~~~
art-35	10	006c0069006e0065000a0062007200650061006b,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1755000000000
region.name=line\nbreak
region.radiusKm=8
region.lat=0.0
~~~~
art-35	11	00630061007200720069006100670065000d00720065007400750072006e,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1755000000000
region.name=carriage\rreturn
region.radiusKm=8
region.lat=0.0
~~~~
art-35	12	0066006f0072006d000c0066006500650064,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1755000000000
region.name=form\ffeed
region.radiusKm=8
region.lat=0.0
~~~~
art-35	13	006e0075006c006c00000063006800610072,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1755000000000
region.name=null\u0000char
region.radiusKm=8
region.lat=0.0
~~~~
art-35	14	00640065006c007f0063006800610072,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1755000000000
region.name=del\u007Fchar
region.radiusKm=8
region.lat=0.0
~~~~
art-35	15	006c006100740069006e002000e900ff00a0,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1755000000000
region.name=latin \u00E9\u00FF\u00A0
region.radiusKm=8
region.lat=0.0
~~~~
art-35	16	0073006e006f007700202603,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1755000000000
region.name=snow \u2603
region.radiusKm=8
region.lat=0.0
~~~~
art-35	17	0063006a006b002068ee6797,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1755000000000
region.name=cjk \u68EE\u6797
region.radiusKm=8
region.lat=0.0
~~~~
art-35	18	006d0075007300680072006f006f006d0020d83cdf44,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1755000000000
region.name=mushroom \uD83C\uDF44
region.radiusKm=8
region.lat=0.0
~~~~
art-35	19	006c006f006e00650020d83c00200073007500720072006f0067006100740065,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1755000000000
region.name=lone \uD83C surrogate
region.radiusKm=8
region.lat=0.0
~~~~
art-35	20	003d,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1755000000000
region.name=\=
region.radiusKm=8
region.lat=0.0
~~~~
art-35	21	003a,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1755000000000
region.name=\:
region.radiusKm=8
region.lat=0.0
~~~~
art-35	22	005c,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1755000000000
region.name=\\
region.radiusKm=8
region.lat=0.0
~~~~
art-35	23	005c007500300030003400310020006e006f007400200061006e0020006500730063006100700065,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1755000000000
region.name=\\u0041 not an escape
region.radiusKm=8
region.lat=0.0
~~~~
art-35	24	006b00650079003d00760061006c00750065000a0072006500670069006f006e002e006c00610074003d0030002e003000300039,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1755000000000
region.name=key\=value\nregion.lat\=0.009
region.radiusKm=8
region.lat=0.0
~~~~
art-35	26	006c0061007400200030002e0030,0,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lat 0.0
region.radiusKm=8
region.lat=0.0
~~~~
art-35	27	006c006e006700200030002e0030,0,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lng 0.0
region.radiusKm=8
region.lat=0.0
~~~~
art-35	28	0062006f0074006800200030002e0030,0,8000000000000000,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=-0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=both 0.0
region.radiusKm=8
region.lat=0.0
~~~~
art-35	29	006c006100740020002d0030002e0030,8000000000000000,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lat -0.0
region.radiusKm=8
region.lat=-0.0
~~~~
art-35	30	006c006e00670020002d0030002e0030,0,8000000000000000,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=-0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lng -0.0
region.radiusKm=8
region.lat=0.0
~~~~
art-35	31	0062006f007400680020002d0030002e0030,8000000000000000,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=both -0.0
region.radiusKm=8
region.lat=-0.0
~~~~
art-35	32	006c0061007400200030002e003000300031,3f50624dd2f1a9fc,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lat 0.001
region.radiusKm=8
region.lat=0.001
~~~~
art-35	33	006c006e006700200030002e003000300031,0,3f50624dd2f1a9fc,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.001
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lng 0.001
region.radiusKm=8
region.lat=0.0
~~~~
art-35	34	0062006f0074006800200030002e003000300031,3f50624dd2f1a9fc,bf50624dd2f1a9fc,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=-0.001
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=both 0.001
region.radiusKm=8
region.lat=0.001
~~~~
art-35	35	006c006100740020002d0030002e003000300031,bf50624dd2f1a9fc,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lat -0.001
region.radiusKm=8
region.lat=-0.001
~~~~
art-35	36	006c006e00670020002d0030002e003000300031,0,bf50624dd2f1a9fc,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=-0.001
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lng -0.001
region.radiusKm=8
region.lat=0.0
~~~~
art-35	37	0062006f007400680020002d0030002e003000300031,bf50624dd2f1a9fc,3f50624dd2f1a9fc,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.001
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=both -0.001
region.radiusKm=8
region.lat=-0.001
~~~~
art-35	38	006c0061007400200030002e003000300035,3f747ae147ae147b,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lat 0.005
region.radiusKm=8
region.lat=0.005
~~~~
art-35	39	006c006e006700200030002e003000300035,0,3f747ae147ae147b,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.005
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lng 0.005
region.radiusKm=8
region.lat=0.0
~~~~
art-35	40	0062006f0074006800200030002e003000300035,3f747ae147ae147b,bf747ae147ae147b,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=-0.005
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=both 0.005
region.radiusKm=8
region.lat=0.005
~~~~
art-35	41	006c006100740020002d0030002e003000300035,bf747ae147ae147b,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lat -0.005
region.radiusKm=8
region.lat=-0.005
~~~~
art-35	42	006c006e00670020002d0030002e003000300035,0,bf747ae147ae147b,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=-0.005
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lng -0.005
region.radiusKm=8
region.lat=0.0
~~~~
art-35	43	0062006f007400680020002d0030002e003000300035,bf747ae147ae147b,3f747ae147ae147b,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.005
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=both -0.005
region.radiusKm=8
region.lat=-0.005
~~~~
art-35	44	006c0061007400200030002e00300030003900390039,3f8475a31a4bdba1,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lat 0.00999
region.radiusKm=8
region.lat=0.00999
~~~~
art-35	45	006c006e006700200030002e00300030003900390039,0,3f8475a31a4bdba1,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.00999
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lng 0.00999
region.radiusKm=8
region.lat=0.0
~~~~
art-35	46	0062006f0074006800200030002e00300030003900390039,3f8475a31a4bdba1,bf8475a31a4bdba1,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=-0.00999
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=both 0.00999
region.radiusKm=8
region.lat=0.00999
~~~~
art-35	47	006c006100740020002d0030002e00300030003900390039,bf8475a31a4bdba1,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lat -0.00999
region.radiusKm=8
region.lat=-0.00999
~~~~
art-35	48	006c006e00670020002d0030002e00300030003900390039,0,bf8475a31a4bdba1,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=-0.00999
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lng -0.00999
region.radiusKm=8
region.lat=0.0
~~~~
art-35	49	0062006f007400680020002d0030002e00300030003900390039,bf8475a31a4bdba1,3f8475a31a4bdba1,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.00999
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=both -0.00999
region.radiusKm=8
region.lat=-0.00999
~~~~
art-35	50	006c0061007400200030002e00300031,3f847ae147ae147b,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lat 0.01
region.radiusKm=8
region.lat=0.01
~~~~
art-35	51	006c006e006700200030002e00300031,0,3f847ae147ae147b,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.01
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lng 0.01
region.radiusKm=8
region.lat=0.0
~~~~
art-35	52	0062006f0074006800200030002e00300031,3f847ae147ae147b,bf847ae147ae147b,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=-0.01
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=both 0.01
region.radiusKm=8
region.lat=0.01
~~~~
art-35	53	006c006100740020002d0030002e00300031,bf847ae147ae147b,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lat -0.01
region.radiusKm=8
region.lat=-0.01
~~~~
art-35	54	006c006e00670020002d0030002e00300031,0,bf847ae147ae147b,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=-0.01
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lng -0.01
region.radiusKm=8
region.lat=0.0
~~~~
art-35	55	0062006f007400680020002d0030002e00300031,bf847ae147ae147b,3f847ae147ae147b,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.01
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=both -0.01
region.radiusKm=8
region.lat=-0.01
~~~~
art-35	56	006c0061007400200031002e00300045002d0034,3f1a36e2eb1c432d,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lat 1.0E-4
region.radiusKm=8
region.lat=1.0E-4
~~~~
art-35	57	006c006e006700200031002e00300045002d0034,0,3f1a36e2eb1c432d,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=1.0E-4
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lng 1.0E-4
region.radiusKm=8
region.lat=0.0
~~~~
art-35	58	0062006f0074006800200031002e00300045002d0034,3f1a36e2eb1c432d,bf1a36e2eb1c432d,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=-1.0E-4
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=both 1.0E-4
region.radiusKm=8
region.lat=1.0E-4
~~~~
art-35	59	006c006100740020002d0031002e00300045002d0034,bf1a36e2eb1c432d,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lat -1.0E-4
region.radiusKm=8
region.lat=-1.0E-4
~~~~
art-35	60	006c006e00670020002d0031002e00300045002d0034,0,bf1a36e2eb1c432d,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=-1.0E-4
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lng -1.0E-4
region.radiusKm=8
region.lat=0.0
~~~~
art-35	61	0062006f007400680020002d0031002e00300045002d0034,bf1a36e2eb1c432d,3f1a36e2eb1c432d,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=1.0E-4
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=both -1.0E-4
region.radiusKm=8
region.lat=-1.0E-4
~~~~
art-35	62	006c0061007400200031002e00300045002d0037,3e7ad7f29abcaf48,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lat 1.0E-7
region.radiusKm=8
region.lat=1.0E-7
~~~~
art-35	63	006c006e006700200031002e00300045002d0037,0,3e7ad7f29abcaf48,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=1.0E-7
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lng 1.0E-7
region.radiusKm=8
region.lat=0.0
~~~~
art-35	64	0062006f0074006800200031002e00300045002d0037,3e7ad7f29abcaf48,be7ad7f29abcaf48,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=-1.0E-7
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=both 1.0E-7
region.radiusKm=8
region.lat=1.0E-7
~~~~
art-35	65	006c0061007400200030002e003000300031003200330034003500360037003800390030003100320033,3f543a272d9e0617,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lat 0.001234567890123
region.radiusKm=8
region.lat=0.001234567890123
~~~~
art-35	66	006c006e006700200030002e003000300031003200330034003500360037003800390030003100320033,0,3f543a272d9e0617,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.001234567890123
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lng 0.001234567890123
region.radiusKm=8
region.lat=0.0
~~~~
art-35	67	0062006f0074006800200030002e003000300031003200330034003500360037003800390030003100320033,3f543a272d9e0617,bf543a272d9e0617,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=-0.001234567890123
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=both 0.001234567890123
region.radiusKm=8
region.lat=0.001234567890123
~~~~
art-35	68	006c0061007400200030002e003000300039003900390039003900390039003900390039003900390039003900390038,3f847ae147ae147a,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lat 0.009999999999999998
region.radiusKm=8
region.lat=0.009999999999999998
~~~~
art-35	69	006c006e006700200030002e003000300039003900390039003900390039003900390039003900390039003900390038,0,3f847ae147ae147a,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.009999999999999998
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lng 0.009999999999999998
region.radiusKm=8
region.lat=0.0
~~~~
art-35	70	0062006f0074006800200030002e003000300039003900390039003900390039003900390039003900390039003900390038,3f847ae147ae147a,bf847ae147ae147a,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=-0.009999999999999998
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=both 0.009999999999999998
region.radiusKm=8
region.lat=0.009999999999999998
~~~~
art-35	71	006c0061007400200034002e00390045002d003300320034,1,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lat 4.9E-324
region.radiusKm=8
region.lat=4.9E-324
~~~~
art-35	72	006c006e006700200034002e00390045002d003300320034,0,1,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=4.9E-324
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lng 4.9E-324
region.radiusKm=8
region.lat=0.0
~~~~
art-35	73	0062006f0074006800200034002e00390045002d003300320034,1,8000000000000001,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=-4.9E-324
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=both 4.9E-324
region.radiusKm=8
region.lat=4.9E-324
~~~~
art-35	74	006c006100740020002d0034002e00390045002d003300320034,8000000000000001,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lat -4.9E-324
region.radiusKm=8
region.lat=-4.9E-324
~~~~
art-35	75	006c006e00670020002d0034002e00390045002d003300320034,0,8000000000000001,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=-4.9E-324
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lng -4.9E-324
region.radiusKm=8
region.lat=0.0
~~~~
art-35	76	0062006f007400680020002d0034002e00390045002d003300320034,8000000000000001,1,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=4.9E-324
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=both -4.9E-324
region.radiusKm=8
region.lat=-4.9E-324
~~~~
art-35	77	006c0061007400200032002e00320032003500300037003300380035003800350030003700320030003100340045002d003300300038,10000000000000,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lat 2.2250738585072014E-308
region.radiusKm=8
region.lat=2.2250738585072014E-308
~~~~
art-35	78	006c006e006700200032002e00320032003500300037003300380035003800350030003700320030003100340045002d003300300038,0,10000000000000,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=2.2250738585072014E-308
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lng 2.2250738585072014E-308
region.radiusKm=8
region.lat=0.0
~~~~
art-35	79	0062006f0074006800200032002e00320032003500300037003300380035003800350030003700320030003100340045002d003300300038,10000000000000,8010000000000000,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=-2.2250738585072014E-308
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=both 2.2250738585072014E-308
region.radiusKm=8
region.lat=2.2250738585072014E-308
~~~~
art-35	80	006c0061007400200030002e0030003000310032003300340035003600370038003900300031003200330034003500360037,3f543a272d9e0e51,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lat 0.0012345678901234567
region.radiusKm=8
region.lat=0.0012345678901234567
~~~~
art-35	81	006c006e006700200030002e0030003000310032003300340035003600370038003900300031003200330034003500360037,0,3f543a272d9e0e51,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0012345678901234567
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lng 0.0012345678901234567
region.radiusKm=8
region.lat=0.0
~~~~
art-35	82	0062006f0074006800200030002e0030003000310032003300340035003600370038003900300031003200330034003500360037,3f543a272d9e0e51,bf543a272d9e0e51,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=-0.0012345678901234567
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=both 0.0012345678901234567
region.radiusKm=8
region.lat=0.0012345678901234567
~~~~
art-35	83	006c0061007400200030002e0030003000330033003300330033003300330033003300330033003300330033003300330035,3f6b4e81b4e81b4f,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lat 0.0033333333333333335
region.radiusKm=8
region.lat=0.0033333333333333335
~~~~
art-35	84	006c006e006700200030002e0030003000330033003300330033003300330033003300330033003300330033003300330035,0,3f6b4e81b4e81b4f,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0033333333333333335
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=lng 0.0033333333333333335
region.radiusKm=8
region.lat=0.0
~~~~
art-35	85	0062006f0074006800200030002e0030003000330033003300330033003300330033003300330033003300330033003300330035,3f6b4e81b4e81b4f,bf6b4e81b4e81b4f,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=-0.0033333333333333335
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=both 0.0033333333333333335
region.radiusKm=8
region.lat=0.0033333333333333335
~~~~
art-35	86	0072006100640069007500730020002d0032003100340037003400380033003600340038,0,0,-2147483648,4024000000000000,402e000000000000,1
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1
region.name=radius -2147483648
region.radiusKm=-2147483648
region.lat=0.0
~~~~
art-35	87	0072006100640069007500730020002d0031,0,0,-1,4024000000000000,402e000000000000,1
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1
region.name=radius -1
region.radiusKm=-1
region.lat=0.0
~~~~
art-35	88	00720061006400690075007300200030,0,0,0,4024000000000000,402e000000000000,1
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1
region.name=radius 0
region.radiusKm=0
region.lat=0.0
~~~~
art-35	89	00720061006400690075007300200031,0,0,1,4024000000000000,402e000000000000,1
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1
region.name=radius 1
region.radiusKm=1
region.lat=0.0
~~~~
art-35	90	00720061006400690075007300200038,0,0,8,4024000000000000,402e000000000000,1
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1
region.name=radius 8
region.radiusKm=8
region.lat=0.0
~~~~
art-35	91	007200610064006900750073002000310030,0,0,10,4024000000000000,402e000000000000,1
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1
region.name=radius 10
region.radiusKm=10
region.lat=0.0
~~~~
art-35	92	007200610064006900750073002000310035,0,0,15,4024000000000000,402e000000000000,1
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1
region.name=radius 15
region.radiusKm=15
region.lat=0.0
~~~~
art-35	93	007200610064006900750073002000320034,0,0,24,4024000000000000,402e000000000000,1
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1
region.name=radius 24
region.radiusKm=24
region.lat=0.0
~~~~
art-35	94	007200610064006900750073002000320035,0,0,25,4024000000000000,402e000000000000,1
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1
region.name=radius 25
region.radiusKm=25
region.lat=0.0
~~~~
art-35	95	007200610064006900750073002000350030,0,0,50,4024000000000000,402e000000000000,1
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1
region.name=radius 50
region.radiusKm=50
region.lat=0.0
~~~~
art-35	96	007200610064006900750073002000350031,0,0,51,4024000000000000,402e000000000000,1
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1
region.name=radius 51
region.radiusKm=51
region.lat=0.0
~~~~
art-35	97	00720061006400690075007300200032003100340037003400380033003600340037,0,0,2147483647,4024000000000000,402e000000000000,1
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1
region.name=radius 2147483647
region.radiusKm=2147483647
region.lat=0.0
~~~~
art-35	98	006d0069006e005a006f006f006d00200030002e0030,0,0,8,0,402e000000000000,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=0.0
region.maxZoom=15.0
downloadedAtEpochMillis=2
region.name=minZoom 0.0
region.radiusKm=8
region.lat=0.0
~~~~
art-35	99	006d00610078005a006f006f006d00200030002e0030,0,0,8,4024000000000000,0,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=0.0
downloadedAtEpochMillis=2
region.name=maxZoom 0.0
region.radiusKm=8
region.lat=0.0
~~~~
art-35	100	006d0069006e005a006f006f006d0020002d0030002e0030,0,0,8,8000000000000000,402e000000000000,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=-0.0
region.maxZoom=15.0
downloadedAtEpochMillis=2
region.name=minZoom -0.0
region.radiusKm=8
region.lat=0.0
~~~~
art-35	101	006d00610078005a006f006f006d0020002d0030002e0030,0,0,8,4024000000000000,8000000000000000,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=-0.0
downloadedAtEpochMillis=2
region.name=maxZoom -0.0
region.radiusKm=8
region.lat=0.0
~~~~
art-35	102	006d0069006e005a006f006f006d00200031002e00300045002d0034,0,0,8,3f1a36e2eb1c432d,402e000000000000,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=1.0E-4
region.maxZoom=15.0
downloadedAtEpochMillis=2
region.name=minZoom 1.0E-4
region.radiusKm=8
region.lat=0.0
~~~~
art-35	103	006d00610078005a006f006f006d00200031002e00300045002d0034,0,0,8,4024000000000000,3f1a36e2eb1c432d,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=1.0E-4
downloadedAtEpochMillis=2
region.name=maxZoom 1.0E-4
region.radiusKm=8
region.lat=0.0
~~~~
art-35	104	006d0069006e005a006f006f006d00200039002e0035,0,0,8,4023000000000000,402e000000000000,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=9.5
region.maxZoom=15.0
downloadedAtEpochMillis=2
region.name=minZoom 9.5
region.radiusKm=8
region.lat=0.0
~~~~
art-35	105	006d00610078005a006f006f006d00200039002e0035,0,0,8,4024000000000000,4023000000000000,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=9.5
downloadedAtEpochMillis=2
region.name=maxZoom 9.5
region.radiusKm=8
region.lat=0.0
~~~~
art-35	106	006d0069006e005a006f006f006d002000310030002e0030,0,0,8,4024000000000000,402e000000000000,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=2
region.name=minZoom 10.0
region.radiusKm=8
region.lat=0.0
~~~~
art-35	107	006d00610078005a006f006f006d002000310030002e0030,0,0,8,4024000000000000,4024000000000000,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=10.0
downloadedAtEpochMillis=2
region.name=maxZoom 10.0
region.radiusKm=8
region.lat=0.0
~~~~
art-35	108	006d0069006e005a006f006f006d002000310030002e00320035,0,0,8,4024800000000000,402e000000000000,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.25
region.maxZoom=15.0
downloadedAtEpochMillis=2
region.name=minZoom 10.25
region.radiusKm=8
region.lat=0.0
~~~~
art-35	109	006d00610078005a006f006f006d002000310030002e00320035,0,0,8,4024000000000000,4024800000000000,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=10.25
downloadedAtEpochMillis=2
region.name=maxZoom 10.25
region.radiusKm=8
region.lat=0.0
~~~~
art-35	110	006d0069006e005a006f006f006d002000310034002e003900390039003900390039003900390039003900390039003900390038,0,0,8,402dffffffffffff,402e000000000000,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=14.999999999999998
region.maxZoom=15.0
downloadedAtEpochMillis=2
region.name=minZoom 14.999999999999998
region.radiusKm=8
region.lat=0.0
~~~~
art-35	111	006d00610078005a006f006f006d002000310034002e003900390039003900390039003900390039003900390039003900390038,0,0,8,4024000000000000,402dffffffffffff,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=14.999999999999998
downloadedAtEpochMillis=2
region.name=maxZoom 14.999999999999998
region.radiusKm=8
region.lat=0.0
~~~~
art-35	112	006d0069006e005a006f006f006d002000310035002e0030,0,0,8,402e000000000000,402e000000000000,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=15.0
region.maxZoom=15.0
downloadedAtEpochMillis=2
region.name=minZoom 15.0
region.radiusKm=8
region.lat=0.0
~~~~
art-35	113	006d00610078005a006f006f006d002000310035002e0030,0,0,8,4024000000000000,402e000000000000,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=2
region.name=maxZoom 15.0
region.radiusKm=8
region.lat=0.0
~~~~
art-35	114	006d0069006e005a006f006f006d002000310036002e0030,0,0,8,4030000000000000,402e000000000000,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=16.0
region.maxZoom=15.0
downloadedAtEpochMillis=2
region.name=minZoom 16.0
region.radiusKm=8
region.lat=0.0
~~~~
art-35	115	006d00610078005a006f006f006d002000310036002e0030,0,0,8,4024000000000000,4030000000000000,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=16.0
downloadedAtEpochMillis=2
region.name=maxZoom 16.0
region.radiusKm=8
region.lat=0.0
~~~~
art-35	116	006d0069006e005a006f006f006d002000320032002e0030,0,0,8,4036000000000000,402e000000000000,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=22.0
region.maxZoom=15.0
downloadedAtEpochMillis=2
region.name=minZoom 22.0
region.radiusKm=8
region.lat=0.0
~~~~
art-35	117	006d00610078005a006f006f006d002000320032002e0030,0,0,8,4024000000000000,4036000000000000,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=22.0
downloadedAtEpochMillis=2
region.name=maxZoom 22.0
region.radiusKm=8
region.lat=0.0
~~~~
art-35	118	006d0069006e005a006f006f006d00200031002e003000450037,0,0,8,416312d000000000,402e000000000000,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=1.0E7
region.maxZoom=15.0
downloadedAtEpochMillis=2
region.name=minZoom 1.0E7
region.radiusKm=8
region.lat=0.0
~~~~
art-35	119	006d00610078005a006f006f006d00200031002e003000450037,0,0,8,4024000000000000,416312d000000000,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=1.0E7
downloadedAtEpochMillis=2
region.name=maxZoom 1.0E7
region.radiusKm=8
region.lat=0.0
~~~~
art-35	120	006d0069006e005a006f006f006d00200030002e003000300031,0,0,8,3f50624dd2f1a9fc,402e000000000000,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=0.001
region.maxZoom=15.0
downloadedAtEpochMillis=2
region.name=minZoom 0.001
region.radiusKm=8
region.lat=0.0
~~~~
art-35	121	006d00610078005a006f006f006d00200030002e003000300031,0,0,8,4024000000000000,3f50624dd2f1a9fc,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=0.001
downloadedAtEpochMillis=2
region.name=maxZoom 0.001
region.radiusKm=8
region.lat=0.0
~~~~
art-35	122	006d0069006e005a006f006f006d0020003100320033003400350036002e003700380039,0,0,8,40fe240c9fbe76c9,402e000000000000,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=123456.789
region.maxZoom=15.0
downloadedAtEpochMillis=2
region.name=minZoom 123456.789
region.radiusKm=8
region.lat=0.0
~~~~
art-35	123	006d00610078005a006f006f006d0020003100320033003400350036002e003700380039,0,0,8,4024000000000000,40fe240c9fbe76c9,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=123456.789
downloadedAtEpochMillis=2
region.name=maxZoom 123456.789
region.radiusKm=8
region.lat=0.0
~~~~
art-35	124	006d0069006e005a006f006f006d00200031002e00370039003700360039003300310033003400380036003200330031003500370045003300300038,0,0,8,7fefffffffffffff,402e000000000000,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=1.7976931348623157E308
region.maxZoom=15.0
downloadedAtEpochMillis=2
region.name=minZoom 1.7976931348623157E308
region.radiusKm=8
region.lat=0.0
~~~~
art-35	125	006d00610078005a006f006f006d00200031002e00370039003700360039003300310033003400380036003200330031003500370045003300300038,0,0,8,4024000000000000,7fefffffffffffff,2
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=1.7976931348623157E308
downloadedAtEpochMillis=2
region.name=maxZoom 1.7976931348623157E308
region.radiusKm=8
region.lat=0.0
~~~~
art-35	126	0061007400200030,0,0,8,4024000000000000,402e000000000000,0
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=0
region.name=at 0
region.radiusKm=8
region.lat=0.0
~~~~
art-35	127	0061007400200031,0,0,8,4024000000000000,402e000000000000,1
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1
region.name=at 1
region.radiusKm=8
region.lat=0.0
~~~~
art-35	128	006100740020002d0031,0,0,8,4024000000000000,402e000000000000,-1
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=-1
region.name=at -1
region.radiusKm=8
region.lat=0.0
~~~~
art-35	129	006100740020003900390039,0,0,8,4024000000000000,402e000000000000,999
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=999
region.name=at 999
region.radiusKm=8
region.lat=0.0
~~~~
art-35	130	0061007400200031003000300030,0,0,8,4024000000000000,402e000000000000,1000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1000
region.name=at 1000
region.radiusKm=8
region.lat=0.0
~~~~
art-35	131	0061007400200031003700350035003000300030003000300030003000300030,0,0,8,4024000000000000,402e000000000000,1755000000000
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1755000000000
region.name=at 1755000000000
region.radiusKm=8
region.lat=0.0
~~~~
art-35	132	0061007400200031003700390039003900390039003900390039003900390039,0,0,8,4024000000000000,402e000000000000,1799999999999
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=1799999999999
region.name=at 1799999999999
region.radiusKm=8
region.lat=0.0
~~~~
art-35	133	006100740020003200350033003400300032003300300030003700390039003900390039,0,0,8,4024000000000000,402e000000000000,253402300799999
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=253402300799999
region.name=at 253402300799999
region.radiusKm=8
region.lat=0.0
~~~~
art-35	134	0061007400200039003200320033003300370032003000330036003800350034003700370035003800300037,0,0,8,4024000000000000,402e000000000000,9223372036854775807
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=9223372036854775807
region.name=at 9223372036854775807
region.radiusKm=8
region.lat=0.0
~~~~
art-35	135	006100740020002d0039003200320033003300370032003000330036003800350034003700370035003800300038,0,0,8,4024000000000000,402e000000000000,-9223372036854775808
#Fri Dec 18 06:19:29 GMT 2026
region.lng=0.0
region.minZoom=10.0
region.maxZoom=15.0
downloadedAtEpochMillis=-9223372036854775808
region.name=at -9223372036854775808
region.radiusKm=8
region.lat=0.0
~~~~
"""
    }
}
