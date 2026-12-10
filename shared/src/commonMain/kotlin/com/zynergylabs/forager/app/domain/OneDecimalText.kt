package com.zynergylabs.forager.app.domain

/**
 * [value] to one decimal place, written with [separator] as the decimal mark.
 *
 * **The contract:** for every finite double, `oneDecimal(v, '.')` equals `String.format(Locale.US, "%.1f", v)` **on JDK 21**,
 * the JDK this repository's tests run on (`ci.yml`'s `java-version: "21"`). With another [separator], that one character
 * differs and nothing else. `OneDecimalTextJdk21Test` holds it against JDK 21 over a boundary table and 20 million
 * fixed-seed doubles; `OneDecimalTextTest` holds a fixed table on every target.
 *
 * **The rule:** JDK 21's formatter rounds half up on the shortest decimal digits of the double (the digits
 * `Double.toString` prints), not on its exact binary value. So 0.15, stored just below 0.15, prints "0.2"; 9.95 prints
 * "10.0"; a value of 2^53 or more prints its shortest digits followed by zeros, not its binary expansion. The sign is
 * written for every negative value and for -0.0, so a small negative prints "-0.0". The digits come from
 * [JavaNumberText.ofDouble], the one number printer both phones use (the owner: "One printer everywhere
 * (Recommended)", RECORD -2315), never from the platform's own `toString`.
 *
 * NaN returns "NaN", and the infinities return "Infinity" and "-Infinity", as JDK 21's `%.1f` prints them; [separator]
 * does not appear in them.
 *
 * **Not promised:** that this equals Android's own `"%.1f"`. Measured on the API 37 emulator image, Android's formatter
 * prints different digits for some values of about 10^16 and up (2,951 of 999,537 random doubles; for example
 * "85392476752284224.0" where JDK 21, and this function, print "85392476752284220.0"). That is far outside any distance.
 * Nor is it a locale-aware format: no grouping, digits always 0 to 9. See docs/audits/2026-12-09-shared-one-decimal.md.
 */
fun oneDecimal(value: Double, separator: Char = '.'): String {
    if (value.isNaN()) return "NaN"
    if (value == Double.POSITIVE_INFINITY) return "Infinity"
    if (value == Double.NEGATIVE_INFINITY) return "-Infinity"
    val negative = value.toRawBits() < 0
    val (digits, pointAt) = shortestDigits(if (negative) -value else value)
    // The value is 0.d1d2d3… × 10^pointAt. Keep the digits up to the tenths, then round half up on the next one.
    val keep = pointAt + 1
    var kept = if (keep <= 0) "" else digits.take(keep).padEnd(keep, '0')
    val next = if (keep < 0) '0' else digits.getOrElse(keep) { '0' }
    // PLANT (shared-one-decimal-revert, never to merge): a tie in the shortest digits decided on the exact binary value.
    val tie = next == '5' && digits.length == keep + 1
    if (next >= '5' && !(tie && exactlyBelowTie(if (negative) -value else value, digits))) kept = plusOne(kept)
    val whole = if (kept.length > 1) kept.dropLast(1) else "0"
    val tenths = kept.lastOrNull() ?: '0'
    return (if (negative) "-" else "") + whole + separator + tenths
}

/**
 * The significant digits of [positive] as [JavaNumberText.ofDouble] prints them (no leading zero; "0" for zero), and where
 * the decimal point falls: "12.5" gives ("125", 2), "0.05" gives ("5", -1), "1.0E23" gives ("10", 24).
 */
private fun shortestDigits(positive: Double): Pair<String, Int> {
    val text = JavaNumberText.ofDouble(positive)
    val e = text.indexOf('E')
    val mantissa = if (e < 0) text else text.substring(0, e)
    val exponent = if (e < 0) 0 else text.substring(e + 1).toInt()
    val point = mantissa.indexOf('.')
    val all = mantissa.substring(0, point) + mantissa.substring(point + 1)
    val leading = all.indexOfFirst { it != '0' }
    if (leading < 0) return "0" to 1
    return all.substring(leading) to point + exponent - leading
}

/** [digits], a string of decimal digits, plus one in its last place ("" counts as zero, so it gives "1"). */
private fun plusOne(digits: String): String {
    val chars = digits.toCharArray()
    var i = chars.size - 1
    while (i >= 0) {
        if (chars[i] != '9') {
            chars[i] = chars[i] + 1
            return chars.concatToString()
        }
        chars[i] = '0'
        i--
    }
    return "1" + chars.concatToString()
}

/** PLANT: whether [positive] (c × 2^q) lies below the decimal tie [digits] / 100, compared exactly. */
private fun exactlyBelowTie(positive: Double, digits: String): Boolean {
    val bits = positive.toRawBits()
    val biased = ((bits ushr 52) and 0x7FF).toInt()
    val fraction = bits and 0xFFFFFFFFFFFFFL
    val c = if (biased == 0) fraction else fraction or (1L shl 52)
    val q = if (biased == 0) -1074 else biased - 1075
    if (q >= 0) return false
    val left = ExactNatural.of(c).also { it.multiplyBy(100) }
    val right = ExactNatural.of(digits.toLong()).also { it.shiftLeft(-q) }
    return left < right
}
