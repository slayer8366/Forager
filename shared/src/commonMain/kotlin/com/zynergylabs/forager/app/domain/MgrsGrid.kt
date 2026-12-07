package com.zynergylabs.forager.app.domain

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

    /** Not yet ported: the oracle tests in `:app` are written first and fail against this placeholder. */
    fun from(longitude: Double, latitude: Double): MgrsReference = MgrsReference(0, 'C', 'A', 'A', 0, 0)
}

/** `String.format("%05d", value)` in ASCII digits whatever the locale (the owner, RECORD -2306: "Always 0–9, both phones"). */
private fun fiveDigits(value: Long): String =
    if (value < 0) "-" + (-value).toString().padStart(4, '0') else value.toString().padStart(5, '0')

private fun checkDigits(digits: Int): Int {
    require(digits in 1..5) { "MGRS digits run from 1 to 5, not $digits" }
    return digits
}
