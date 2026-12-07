/*
 * Ported from NGA's mgrs-java 2.1.3 and grid-java 1.1.2, and from simple-features-java 2.2.2, under the MIT License.
 * Their notices, as each project's LICENSE.txt gives them:
 *
 * mgrs-java and grid-java:
 *
 * Copyright (c) 2022 National Geospatial-Intelligence Agency
 *
 * simple-features-java:
 *
 * Copyright (c) 2015 Bit Systems
 *
 * The MIT License, the same text in all three:
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package com.zynergylabs.forager.app.domain

import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * One MGRS reference in parts, as NGA's `mil.nga.mgrs.MGRS` holds it: the zone number, the band letter, the 100 km
 * square's column and row letters, and the easting and northing within that square in whole metres.
 */
data class MgrsReference(
    val zone: Int,
    val band: Char,
    val column: Char,
    val row: Char,
    val easting: Long,
    val northing: Long,
) {
    /** The easting to [digits] places (5 is one metre, 4 ten metres, 3 a hundred metres), always in ASCII 0 to 9. */
    fun eastingText(digits: Int = 5): String = fiveDigits(easting).substring(0, checkDigits(digits))

    /** The northing to [digits] places, as [eastingText]. */
    fun northingText(digits: Int = 5): String = fiveDigits(northing).substring(0, checkDigits(digits))

    /** NGA's unspaced form, as `MGRS.coordinate(GridType)` writes it (for example `31NAA6602100000` at 5 digits). */
    fun coordinate(digits: Int = 5): String = "$zone$band$column$row${eastingText(digits)}${northingText(digits)}"
}

/**
 * Latitude and longitude to an [MgrsReference], ported to common Kotlin from NGA's `mgrs-java` 2.1.3 so the iPhone and
 * Android write the same MGRS string (dispatch 2026-12-06-01; the owner, RECORD -2306: "Port to shared Kotlin
 * (Recommended)"). The path ported is `MGRS.from(Point)` and what it reaches: `UTM.from`, `GridZones.getZoneNumber`
 * (with the Norway and Svalbard exceptions), `GridZones.getBandLetter`, `MGRS.getColumnLetter` and `getRowLetter`,
 * `Hemisphere.fromLatitude` (NGA's `grid-java` 1.1.2) and `GeometryUtils.normalizeWGS84` (NGA's `simple-features-java`
 * 2.2.2). All three are MIT-licensed; their notices are in the app's credits (`assets/credits/software.json`).
 *
 * **Every floating-point step is NGA's, in NGA's order.** The UTM formulas below are NGA's expressions term for term,
 * not simplified: the string is a truncation to whole metres, so a reordered sum that moves the last bit could change a
 * digit. `kotlin.math` calls `java.lang.Math` on the JVM. `MgrsGridOracleTest` in `:app` checks the result against NGA's
 * own library, byte for byte, over a dense synthetic grid.
 *
 * Latitudes outside -80 to 84 are clamped, as NGA's are; `MgrsConverter` refuses them before calling this.
 */
object MgrsGrid {

    private const val MIN_LAT = -80.0
    private const val MAX_LAT = 84.0
    private const val MIN_LON = -180.0
    private const val MAX_LON = 180.0
    private const val HALF_WORLD_LON_WIDTH = 180.0
    private const val ZONE_WIDTH = 6.0
    private const val BAND_HEIGHT = 8.0
    private const val NUM_BANDS = 20
    private const val MAX_ZONE_NUMBER = 60
    private const val MIN_BAND_LETTER = 'C'
    private const val SVALBARD_BAND_LETTER = 'X'
    private const val NORWAY_BAND_LETTER = 'V'
    private const val MIN_SVALBARD_ZONE_NUMBER = 31
    private const val MAX_SVALBARD_ZONE_NUMBER = 37
    private const val MIN_NORWAY_ZONE_NUMBER = 31
    private const val MAX_NORWAY_ZONE_NUMBER = 32

    private val COLUMN_LETTERS = arrayOf("ABCDEFGH", "JKLMNPQR", "STUVWXYZ")
    private val ROW_LETTERS = arrayOf("ABCDEFGHJKLMNPQRSTUV", "FGHJKLMNPQRSTUVABCDE")

    /** NGA's `MGRS.from(Point.degrees(longitude, latitude))`. */
    fun from(longitude: Double, latitude: Double): MgrsReference {
        var lat = latitude
        if (lat < MIN_LAT) {
            lat = MIN_LAT
        } else if (lat > MAX_LAT) {
            lat = MAX_LAT
        }
        val lon = normalizeWgs84(longitude)

        val zone = zoneNumber(lon, lat)
        val north = lat >= 0
        val easting = utmEasting(lon, lat, zone)
        val northing = utmNorthing(lon, lat, zone, north)

        val band = bandLetter(lat)
        val column = COLUMN_LETTERS[(zone - 1) % 3][floor(easting / 100000).toInt() - 1]
        val row = ROW_LETTERS[(zone - 1) % 2][floor(northing / 100000).toInt() % 20]
        return MgrsReference(zone, band, column, row, (easting % 100000).toLong(), (northing % 100000).toLong())
    }

    /** `GeometryUtils.normalize(double, 180.0)`. */
    private fun normalizeWgs84(x: Double): Double {
        var value = x
        if (value < -HALF_WORLD_LON_WIDTH) {
            value = value + (HALF_WORLD_LON_WIDTH * 2.0)
        } else if (value > HALF_WORLD_LON_WIDTH) {
            value = value - (HALF_WORLD_LON_WIDTH * 2.0)
        }
        return value
    }

    /** `GridZones.getZoneNumber(double longitude, double latitude)`. */
    private fun zoneNumber(longitude: Double, latitude: Double): Int {
        var zoneNumber = zoneNumber(longitude)
        val svalbardZone = zoneNumber >= MIN_SVALBARD_ZONE_NUMBER && zoneNumber <= MAX_SVALBARD_ZONE_NUMBER
        val norwayZone = zoneNumber >= MIN_NORWAY_ZONE_NUMBER && zoneNumber <= MAX_NORWAY_ZONE_NUMBER
        if (svalbardZone || norwayZone) {
            val bandLetter = bandLetter(latitude)
            if (svalbardZone && bandLetter == SVALBARD_BAND_LETTER) {
                zoneNumber = svalbardZone(longitude)
            } else if (norwayZone && bandLetter == NORWAY_BAND_LETTER) {
                zoneNumber = norwayZone(longitude)
            }
        }
        return zoneNumber
    }

    /** `GridZones.getZoneNumber(double longitude, boolean eastern)` with `eastern` true. */
    private fun zoneNumber(longitude: Double): Int {
        var lon = longitude
        if (lon < MIN_LON || lon > MAX_LON) {
            lon = (lon - MIN_LON) % (2 * MAX_LON) + MIN_LON
        }
        val zoneValue = (lon - MIN_LON) / ZONE_WIDTH
        var zoneNumber = 1 + zoneValue.toInt()
        if (zoneNumber > MAX_ZONE_NUMBER) {
            zoneNumber--
        }
        return zoneNumber
    }

    /** `GridZones.getWestLongitude(zoneNumber)`, as its strips are built: `MIN_LON + ((zoneNumber - 1) * ZONE_WIDTH)`. */
    private fun westLongitude(zoneNumber: Int): Double = MIN_LON + ((zoneNumber - 1) * ZONE_WIDTH)

    /** `GridZones.getSvalbardZone`. */
    private fun svalbardZone(longitude: Double): Int {
        val minimumLongitude = westLongitude(MIN_SVALBARD_ZONE_NUMBER)
        val zoneValue = MIN_SVALBARD_ZONE_NUMBER + ((longitude - minimumLongitude) / ZONE_WIDTH)
        var zone = zoneValue.roundToLong().toInt()
        if (zone % 2 == 0) {
            zone--
        }
        return zone
    }

    /** `GridZones.getNorwayZone`. */
    private fun norwayZone(longitude: Double): Int {
        val minimumLongitude = westLongitude(MIN_NORWAY_ZONE_NUMBER)
        var zone = MIN_NORWAY_ZONE_NUMBER
        if (longitude >= minimumLongitude + (ZONE_WIDTH / 2.0)) {
            zone++
        }
        return zone
    }

    /** `GridZones.getBandLetter(double latitude, boolean northern)` with `northern` true. */
    private fun bandLetter(latitude: Double): Char {
        var lat = latitude
        if (lat < MIN_LAT) {
            lat = MIN_LAT
        } else if (lat > MAX_LAT) {
            lat = MAX_LAT
        }
        val bandValue = (lat - MIN_LAT) / BAND_HEIGHT
        var bands = bandValue.toInt()
        if (bands >= NUM_BANDS) {
            bands--
        }
        if (bands > 10) {
            bands += 2
        } else if (bands > 5) {
            bands++
        }
        return MIN_BAND_LETTER + bands
    }

    /** The easting of `UTM.from(Point, int, Hemisphere)`, NGA's expression and its rounding to the centimetre. */
    private fun utmEasting(longitude: Double, latitude: Double, zone: Int): Double {
        val easting = 0.5 * ln((1 + cos(latitude * PI / 180) * sin(longitude * PI / 180 - (6 * zone - 183) * PI / 180)) / (1 - cos(latitude * PI / 180) * sin(longitude * PI / 180 - (6 * zone - 183) * PI / 180))) * 0.9996 * 6399593.62 / (1 + 0.0820944379.pow(2.0) * cos(latitude * PI / 180).pow(2.0)).pow(0.5) * (1 + 0.0820944379.pow(2.0) / 2 * (0.5 * ln((1 + cos(latitude * PI / 180) * sin(longitude * PI / 180 - (6 * zone - 183) * PI / 180)) / (1 - cos(latitude * PI / 180) * sin(longitude * PI / 180 - (6 * zone - 183) * PI / 180)))).pow(2.0) * cos(latitude * PI / 180).pow(2.0) / 3) + 500000
        return (easting * 100).roundToLong() * 0.01
    }

    /** The northing of `UTM.from(Point, int, Hemisphere)`, NGA's expression, the southern offset and the rounding. */
    private fun utmNorthing(longitude: Double, latitude: Double, zone: Int, north: Boolean): Double {
        var northing = (atan(tan(latitude * PI / 180) / cos((longitude * PI / 180 - (6 * zone - 183) * PI / 180))) - latitude * PI / 180) * 0.9996 * 6399593.625 / sqrt(1 + 0.006739496742 * cos(latitude * PI / 180).pow(2.0)) * (1 + 0.006739496742 / 2 * (0.5 * ln((1 + cos(latitude * PI / 180) * sin((longitude * PI / 180 - (6 * zone - 183) * PI / 180))) / (1 - cos(latitude * PI / 180) * sin((longitude * PI / 180 - (6 * zone - 183) * PI / 180))))).pow(2.0) * cos(latitude * PI / 180).pow(2.0)) + 0.9996 * 6399593.625 * (latitude * PI / 180 - 0.005054622556 * (latitude * PI / 180 + sin(2 * latitude * PI / 180) / 2) + 4.258201531e-05 * (3 * (latitude * PI / 180 + sin(2 * latitude * PI / 180) / 2) + sin(2 * latitude * PI / 180) * cos(latitude * PI / 180).pow(2.0)) / 4 - 1.674057895e-07 * (5 * (3 * (latitude * PI / 180 + sin(2 * latitude * PI / 180) / 2) + sin(2 * latitude * PI / 180) * cos(latitude * PI / 180).pow(2.0)) / 4 + sin(2 * latitude * PI / 180) * cos(latitude * PI / 180).pow(2.0) * cos(latitude * PI / 180).pow(2.0)) / 3)
        if (!north) {
            northing = northing + 10000000
        }
        return (northing * 100).roundToLong() * 0.01
    }
}

/** `String.format("%05d", value)` in ASCII digits whatever the locale (the owner, RECORD -2306: "Always 0–9, both phones"). */
private fun fiveDigits(value: Long): String =
    if (value < 0) "-" + (-value).toString().padStart(4, '0') else value.toString().padStart(5, '0')

private fun checkDigits(digits: Int): Int {
    require(digits in 1..5) { "MGRS digits run from 1 to 5, not $digits" }
    return digits
}
