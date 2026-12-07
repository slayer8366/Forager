package com.zynergylabs.forager.app.domain

/**
 * A `Double` or a `Float` as the text Java 19 and later print for it (`Double.toString`, `Float.toString`, and so
 * `StringBuilder.append` and a Kotlin string template on the JVM), in common code, so every platform writes the same
 * characters (dispatch 2026-12-07-01; the owner: "Shared writer + own printer (Recommended)", Forager-iOS RECORD -348).
 *
 * Written from the specification in `java.lang.Double.toString(double)`'s documentation, not from OpenJDK's source: the
 * decimal chosen is the shortest that rounds back to the value under IEEE 754 round-to-nearest-even; when the shortest
 * is one digit, the closest of those with one or two digits; among equally close ones, the even significand. It is then
 * written plainly when its exponent is from -3 to 6 and in computerised scientific notation otherwise. The arithmetic
 * is exact (Steele and White's digit generation over [ExactNatural]), so no floating-point step can round a digit.
 */
object JavaNumberText {

    fun ofDouble(value: Double): String {
        if (value.isNaN()) return "NaN"
        if (value == Double.POSITIVE_INFINITY) return "Infinity"
        if (value == Double.NEGATIVE_INFINITY) return "-Infinity"
        val bits = value.toRawBits()
        val sign = if (bits < 0) "-" else ""
        val biased = ((bits ushr 52) and 0x7FF).toInt()
        val fraction = bits and 0xFFFFFFFFFFFFFL
        if (biased == 0 && fraction == 0L) return sign + "0.0"
        val significand = if (biased == 0) fraction else fraction or (1L shl 52)
        val exponent = if (biased == 0) -1074 else biased - 1075
        val lowerIsCloser = biased > 1 && fraction == 0L
        return sign + format(shortest(significand, exponent, lowerIsCloser))
    }

    fun ofFloat(value: Float): String {
        if (value.isNaN()) return "NaN"
        if (value == Float.POSITIVE_INFINITY) return "Infinity"
        if (value == Float.NEGATIVE_INFINITY) return "-Infinity"
        val bits = value.toRawBits()
        val sign = if (bits < 0) "-" else ""
        val biased = (bits ushr 23) and 0xFF
        val fraction = bits and 0x7FFFFF
        if (biased == 0 && fraction == 0) return sign + "0.0"
        val significand = (if (biased == 0) fraction else fraction or (1 shl 23)).toLong()
        val exponent = if (biased == 0) -149 else biased - 150
        val lowerIsCloser = biased > 1 && fraction == 0
        return sign + format(shortest(significand, exponent, lowerIsCloser))
    }

    /** A decimal [digits] × 10^[power], [digits] with no trailing zero. */
    private class Decimal(val digits: Long, val power: Int)

    /**
     * The decimal the specification selects for the positive value [significand] × 2^[exponent]. Its neighbours are
     * one unit of the last place above, and below either one unit or, at a power of two ([lowerIsCloser]), half of one.
     * A decimal rounds to the value when it lies strictly between the midpoints, or on one when [significand] is even.
     */
    private fun shortest(significand: Long, exponent: Int, lowerIsCloser: Boolean): Decimal {
        // In units of 2^(exponent - 2): the value is 4c, the upper midpoint 2 units above, the lower 2 (or 1) below.
        val twos = exponent - 2
        val even = significand % 2 == 0L
        var k = estimateDecimalExponent(significand, exponent)
        // remainder / scale = value / 10^k; the margins are the distances to the midpoints on the same scale.
        val remainder = ExactNatural.of(4 * significand)
        val upper = ExactNatural.of(2)
        val lower = ExactNatural.of(if (lowerIsCloser) 1 else 2)
        val scale = ExactNatural.of(1)
        if (twos >= 0) {
            remainder.shiftLeft(twos); upper.shiftLeft(twos); lower.shiftLeft(twos)
        } else {
            scale.shiftLeft(-twos)
        }
        if (k >= 0) scale.multiplyByPowerOfTen(k) else {
            remainder.multiplyByPowerOfTen(-k); upper.multiplyByPowerOfTen(-k); lower.multiplyByPowerOfTen(-k)
        }
        // Make 1/10 <= value / 10^k < 1 exactly, whatever the estimate was.
        while (remainder >= scale) { scale.multiplyBy(10); k++ }
        while (remainder.timesTenLessThan(scale)) {
            remainder.multiplyBy(10); upper.multiplyBy(10); lower.multiplyBy(10); k--
        }
        var digits = 0L
        var length = 0
        while (true) {
            remainder.multiplyBy(10); upper.multiplyBy(10); lower.multiplyBy(10)
            digits = digits * 10 + remainder.divideDigit(scale)
            length++
            val downFits = remainder.fitsUnder(lower, even)
            val upFits = scale.minus(remainder).fitsUnder(upper, even)
            if (!downFits && !upFits) continue
            if (length == 1) return lengthOneOrTwo(digits, k, remainder, scale, upper, lower, even)
            val pick = when {
                downFits && !upFits -> digits
                upFits && !downFits -> digits + 1
                else -> closer(digits, remainder, scale)
            }
            return Decimal(pick, k - length).normalised()
        }
    }

    /**
     * The shortest decimal has one digit, so the specification takes the closest of all the decimals of one or two
     * digits that round to the value: one more digit generated, then the closer of the two around the value that fit.
     */
    private fun lengthOneOrTwo(
        first: Long, k: Int, remainder: ExactNatural, scale: ExactNatural,
        upper: ExactNatural, lower: ExactNatural, even: Boolean,
    ): Decimal {
        remainder.multiplyBy(10); upper.multiplyBy(10); lower.multiplyBy(10)
        val digits = first * 10 + remainder.divideDigit(scale)
        val downFits = remainder.fitsUnder(lower, even)
        val upFits = scale.minus(remainder).fitsUnder(upper, even)
        val pick = when {
            downFits && !upFits -> digits
            upFits && !downFits -> digits + 1
            else -> {
                val twice = remainder.copy().also { it.multiplyBy(2) }
                val order = twice.compareTo(scale)
                when {
                    order < 0 -> digits
                    order > 0 -> digits + 1
                    // An exact tie between two two-digit decimals is not reached by any float or double: it needs a value
                    // of exactly three significant digits whose one-digit neighbour still rounds to it. None was found in
                    // every float or in the doubles sampled (docs/audits/2026-12-07-shared-gpx-delete.md, sections 4.3 and
                    // 13). The rule is kept as the specification words it, the even significand.
                    stripZeros(digits) % 2 == 0L -> digits
                    else -> digits + 1
                }
            }
        }
        return Decimal(pick, k - 2).normalised()
    }

    /** Of [digits] and [digits] + 1, the one closer to the value; on a tie the even one. */
    private fun closer(digits: Long, remainder: ExactNatural, scale: ExactNatural): Long {
        val twice = remainder.copy().also { it.multiplyBy(2) }
        val order = twice.compareTo(scale)
        return when {
            order < 0 -> digits
            order > 0 -> digits + 1
            digits % 2 == 0L -> digits
            else -> digits + 1
        }
    }

    private fun stripZeros(value: Long): Long {
        var v = value
        while (v % 10 == 0L) v /= 10
        return v
    }

    private fun Decimal.normalised(): Decimal {
        var d = digits
        var p = power
        while (d % 10 == 0L) { d /= 10; p++ }
        return Decimal(d, p)
    }

    /** A guess at k with 10^(k-1) <= value < 10^k; [shortest] corrects it exactly. */
    private fun estimateDecimalExponent(significand: Long, exponent: Int): Int {
        val bitLength = 64 - significand.countLeadingZeroBits()
        // log10(2) ~ 0.30103; within one of the truth, which the exact loops absorb.
        return kotlin.math.floor((bitLength + exponent) * 0.30102999566398120).toInt()
    }

    /** The specification's formatting of [decimal]; the sign is the caller's. */
    private fun format(decimal: Decimal): String {
        val text = decimal.digits.toString()
        val length = text.length
        val e = length + decimal.power - 1
        return when {
            e in -3..-1 -> "0." + "0".repeat(-(length + decimal.power)) + text
            e in 0..6 && decimal.power >= 0 -> text + "0".repeat(decimal.power) + ".0"
            e in 0..6 -> text.substring(0, length + decimal.power) + "." + text.substring(length + decimal.power)
            length == 1 -> text + ".0E" + e
            else -> text[0] + "." + text.substring(1) + "E" + e
        }
    }

    private fun ExactNatural.fitsUnder(margin: ExactNatural, inclusive: Boolean): Boolean {
        val order = compareTo(margin)
        return order < 0 || (order == 0 && inclusive)
    }
}
