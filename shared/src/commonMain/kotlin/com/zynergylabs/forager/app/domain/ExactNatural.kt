package com.zynergylabs.forager.app.domain

/**
 * A non-negative whole number of any size, changed in place: only what [JavaNumberText]'s exact digit generation
 * needs (multiply by a small number or a power of two or ten, compare, subtract). Common Kotlin has no `BigInteger`.
 * Little-endian 32-bit limbs held in an `IntArray`, read as unsigned through `Long`.
 */
internal class ExactNatural private constructor(private var limbs: IntArray, private var size: Int) : Comparable<ExactNatural> {

    fun copy(): ExactNatural = ExactNatural(limbs.copyOf(), size)

    fun multiplyBy(factor: Int) {
        var carry = 0L
        for (i in 0 until size) {
            val product = (limbs[i].toLong() and MASK) * factor + carry
            limbs[i] = product.toInt()
            carry = product ushr 32
        }
        if (carry != 0L) append(carry.toInt())
    }

    fun multiplyByPowerOfTen(power: Int) {
        var left = power
        while (left >= 9) { multiplyBy(1_000_000_000); left -= 9 }
        var rest = 1
        repeat(left) { rest *= 10 }
        if (rest != 1) multiplyBy(rest)
    }

    fun shiftLeft(bits: Int) {
        if (size == 0 || bits == 0) return
        val whole = bits / 32
        val part = bits % 32
        val grown = IntArray(size + whole + 1)
        for (i in 0 until size) {
            val limb = limbs[i].toLong() and MASK
            val shifted = limb shl part
            grown[i + whole] = grown[i + whole] or shifted.toInt()
            grown[i + whole + 1] = (shifted ushr 32).toInt()
        }
        limbs = grown
        size = grown.size
        trim()
    }

    /** Whether ten times this is less than [other]. */
    fun timesTenLessThan(other: ExactNatural): Boolean = copy().also { it.multiplyBy(10) } < other

    /** This divided by [divisor], which must be more than a tenth of it: the quotient digit, this left as the remainder. */
    fun divideDigit(divisor: ExactNatural): Int {
        var digit = 0
        while (this >= divisor) { subtract(divisor); digit++ }
        check(digit <= 9) { "a quotient digit above 9" }
        return digit
    }

    /** This minus [other], which must not be larger, as a new number. */
    fun minus(other: ExactNatural): ExactNatural = copy().also { it.subtract(other) }

    private fun subtract(other: ExactNatural) {
        var borrow = 0L
        for (i in 0 until size) {
            val o = if (i < other.size) other.limbs[i].toLong() and MASK else 0L
            var difference = (limbs[i].toLong() and MASK) - o - borrow
            borrow = if (difference < 0) 1L else 0L
            if (difference < 0) difference += 1L shl 32
            limbs[i] = difference.toInt()
        }
        check(borrow == 0L) { "a subtraction below zero" }
        trim()
    }

    override fun compareTo(other: ExactNatural): Int {
        if (size != other.size) return if (size < other.size) -1 else 1
        for (i in 0 until size) { // PLANT: limbs compared from the least significant (shared-gpx-delete-revert)
            val a = limbs[i].toLong() and MASK
            val b = other.limbs[i].toLong() and MASK
            if (a != b) return if (a < b) -1 else 1
        }
        return 0
    }

    private fun append(limb: Int) {
        if (size == limbs.size) limbs = limbs.copyOf(size * 2 + 1)
        limbs[size++] = limb
    }

    private fun trim() {
        while (size > 0 && limbs[size - 1] == 0) size--
    }

    companion object {
        private const val MASK = 0xFFFFFFFFL

        fun of(value: Long): ExactNatural {
            require(value >= 0) { "a natural number cannot be negative" }
            val number = ExactNatural(intArrayOf(value.toInt(), (value ushr 32).toInt()), 2)
            number.trim()
            return number
        }
    }
}
