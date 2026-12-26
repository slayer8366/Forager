package com.zynergylabs.forager.app.domain.time

import java.time.DateTimeException
import java.time.Instant
import java.time.ZoneId as JdkZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * The iPhone's date rules ([IsoDate], in `:shared`) against `java.time` itself, here in `:app` so that CI runs them
 * (dispatch 2026-12-26-02, piece A; CI runs no `:shared` test task). Android does not call [IsoDate] in production: its
 * `LocalDate` is `java.time.LocalDate` ([typealiasIsTheJdkClass]). What this checks is that the iPhone's class gives the
 * same text, parse, arithmetic and day bounds as the JDK, over far more cases than the common goldens hold.
 */
class IsoDateJdkTest {

    @Test
    fun typealiasIsTheJdkClass() {
        val shared: LocalDate = parseLocalDate("2026-12-26")
        val jdk: java.time.LocalDate = shared
        assertSame(java.time.LocalDate::class.java, jdk.javaClass)
        assertEquals(java.time.LocalDate.of(2026, 12, 26), jdk)
        assertEquals(java.time.ZoneId.systemDefault(), systemDefaultZone())
    }

    /** Every day from year -2000 to year 12000 (5,113,775 days): date, text, epoch day and parse, each as the JDK's. */
    @Test
    fun everyDayFromYearMinus2000To12000IsTheJdks() {
        val first = java.time.LocalDate.of(-2000, 1, 1).toEpochDay()
        val last = java.time.LocalDate.of(12000, 12, 31).toEpochDay()
        var checked = 0L
        for (day in first..last) {
            checkDay(day)
            checked++
        }
        assertEquals(last - first + 1, checked)
    }

    /** Two thousand days at each end of the JDK's range, and the first day outside it refused. */
    @Test
    fun theRangeEndsAreTheJdks() {
        for (day in IsoDate.MIN_EPOCH_DAY until IsoDate.MIN_EPOCH_DAY + 2000) checkDay(day)
        for (day in IsoDate.MAX_EPOCH_DAY - 1999..IsoDate.MAX_EPOCH_DAY) checkDay(day)
        assertEquals(java.time.LocalDate.MIN.toEpochDay(), IsoDate.MIN_EPOCH_DAY)
        assertEquals(java.time.LocalDate.MAX.toEpochDay(), IsoDate.MAX_EPOCH_DAY)
        for (outside in listOf(IsoDate.MIN_EPOCH_DAY - 1, IsoDate.MAX_EPOCH_DAY + 1)) {
            refusedByBoth({ java.time.LocalDate.ofEpochDay(outside) }, { IsoDate.ymdOf(outside) })
        }
    }

    private fun checkDay(day: Long) {
        val jdk = java.time.LocalDate.ofEpochDay(day)
        val ymd = IsoDate.ymdOf(day)
        if (ymd.year != jdk.year || ymd.month != jdk.monthValue || ymd.day != jdk.dayOfMonth) fail("day $day: $ymd, JDK $jdk")
        val text = IsoDate.text(ymd.year, ymd.month, ymd.day)
        if (text != jdk.toString()) fail("day $day: text \"$text\", JDK \"$jdk\"")
        if (IsoDate.epochDayOf(ymd.year, ymd.month, ymd.day) != day) fail("$jdk: epoch day ${IsoDate.epochDayOf(ymd.year, ymd.month, ymd.day)}, JDK $day")
        if (IsoDate.parse(jdk.toString()) != ymd) fail("$jdk: parsed as ${IsoDate.parse(jdk.toString())}")
    }

    /**
     * Each of these texts, and every text one edit away from it (a character replaced by, inserted as or deleted for any
     * of `0-9 + - / space a` and a non-ASCII digit), is accepted or refused by [IsoDate.parse] as by `LocalDate.parse`,
     * and when accepted reads as the same date.
     */
    @Test
    fun parseAcceptsAndRefusesAsTheJdkOneEditFromEachSeed() {
        val seeds = listOf(
            "2026-12-26", "2024-02-29", "1900-02-28", "0000-01-01", "-0001-12-31", "+10000-01-01", "+02026-01-01",
            "-999999999-01-01", "+999999999-12-31", "+0000000001-01-01", "9999-12-31",
        )
        val alphabet = "0123456789+-/ a२"
        val inputs = linkedSetOf<String>()
        for (seed in seeds) {
            inputs += seed
            for (i in seed.indices) {
                inputs += seed.removeRange(i, i + 1)
                for (c in alphabet) inputs += seed.substring(0, i) + c + seed.substring(i + 1)
            }
            for (i in 0..seed.length) for (c in alphabet) inputs += seed.substring(0, i) + c + seed.substring(i)
        }
        var accepted = 0
        for (input in inputs) {
            val jdk = try { java.time.LocalDate.parse(input) } catch (e: DateTimeException) { null }
            val ours = IsoDate.parse(input)
            if (jdk == null) {
                assertNull("\"$input\" is refused by the JDK but read as $ours", ours)
            } else {
                accepted++
                assertEquals("\"$input\"", IsoDate.Ymd(jdk.year, jdk.monthValue, jdk.dayOfMonth), ours)
            }
        }
        assertTrue("the sample holds texts the JDK accepts ($accepted of ${inputs.size})", accepted > 100)
        assertTrue("the sample holds texts the JDK refuses", inputs.size - accepted > 1000)
    }

    /**
     * In every zone the JDK knows, the start of each day around each offset change from 1900 to 2040, and of every 29th
     * day from 1970 to 2040, is `atStartOfDay`'s, when the rule is given the JDK's offsets; and each instant either side of
     * a change and of each start falls on the JDK's day.
     */
    @Test
    fun startsOfDayAndDaysAtInstantsAreTheJdksInEveryZone() {
        val from = Instant.parse("1900-01-01T00:00:00Z")
        val to = Instant.parse("2040-12-31T00:00:00Z")
        var starts = 0
        var instants = 0
        var changes = 0
        for (id in JdkZoneId.getAvailableZoneIds().sorted()) {
            val zone = JdkZoneId.of(id)
            val offsetAt: (Long) -> Long = { t -> zone.rules.getOffset(Instant.ofEpochMilli(t)).totalSeconds * 1000L }
            val days = sortedSetOf<Long>()
            val moments = mutableListOf<Long>()
            var transition = zone.rules.nextTransition(from)
            while (transition != null && transition.instant.isBefore(to)) {
                changes++
                val at = transition.instant.toEpochMilli()
                moments += listOf(at - 1, at, at + 1)
                for (local in listOf(transition.dateTimeBefore.toLocalDate(), transition.dateTimeAfter.toLocalDate())) {
                    for (d in -1L..1L) days += local.toEpochDay() + d
                }
                transition = zone.rules.nextTransition(transition.instant)
            }
            for (d in java.time.LocalDate.of(1970, 1, 1).toEpochDay()..java.time.LocalDate.of(2040, 12, 31).toEpochDay() step 29) days += d
            for (day in days) {
                val jdk = java.time.LocalDate.ofEpochDay(day).atStartOfDay(zone).toInstant().toEpochMilli()
                val ours = IsoDate.startOfDayEpochMillis(day, offsetAt)
                if (ours != jdk) fail("$id, ${java.time.LocalDate.ofEpochDay(day)}: start $ours, JDK $jdk")
                moments += listOf(jdk - 1, jdk)
                starts++
            }
            for (t in moments) {
                val jdk = Instant.ofEpochMilli(t).atZone(zone).toLocalDate().toEpochDay()
                val ours = IsoDate.epochDayAt(t, offsetAt)
                if (ours != jdk) fail("$id, instant $t: day $ours, JDK $jdk")
                instants++
            }
        }
        assertTrue("offset changes seen: $changes", changes > 10_000)
        assertTrue("starts compared: $starts; instants: $instants", starts > 100_000 && instants > 100_000)
    }

    private fun refusedByBoth(jdk: () -> Any, ours: () -> Any) {
        try { jdk(); fail("the JDK accepted it") } catch (e: DateTimeException) { /* refused, as expected */ }
        try { ours(); fail("IsoDate accepted it") } catch (e: IllegalArgumentException) { /* refused, as expected */ }
    }
}
