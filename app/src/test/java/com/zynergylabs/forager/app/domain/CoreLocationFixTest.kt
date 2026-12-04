package com.zynergylabs.forager.app.domain

import kotlin.math.nextUp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The iOS app's rule for a Core Location fix, [coreLocationFixTreatment] (dispatch 2026-12-03-05): at or under 20 m it
 * may act and is stored on the whole second below it; over it, it may not act and keeps its milliseconds; an invalid
 * accuracy is no fix. The owner's words: Forager-iOS RECORD -249 ("New provider value", "Encode like Android", "20 m")
 * and Forager RECORD -2258 ("A second new value", "Round down"). JUnit 4 and test names Kotlin/Native accepts, so the iOS
 * repository can copy this class.
 */
class CoreLocationFixTest {

    @Test
    fun `the threshold is the owner's 20 m`() {
        assertEquals(20f, CORE_LOCATION_MAX_ACCURACY_METERS)
    }

    @Test
    fun `a fix at exactly 20 m may act`() {
        val treated = coreLocationFixTreatment(20f, WHOLE_SECOND)!!
        assertEquals(FixProvider.CORE_LOCATION, treated.provider)
        assertTrue(treated.provider.mayAct)
    }

    @Test
    fun `a fix at 0 m may act`() {
        assertEquals(FixProvider.CORE_LOCATION, coreLocationFixTreatment(0f, WHOLE_SECOND)!!.provider)
    }

    @Test
    fun `a fix just over 20 m is coarse - may not act - and keeps its milliseconds`() {
        val treated = coreLocationFixTreatment(20f.nextUp(), WHOLE_SECOND + 183L)!!
        assertEquals(FixProvider.CORE_LOCATION_COARSE, treated.provider)
        assertFalse(treated.provider.mayAct)
        assertEquals(WHOLE_SECOND + 183L, treated.timestampEpochMillis)
    }

    @Test
    fun `a negative or NaN accuracy is no fix at all`() {
        assertNull(coreLocationFixTreatment(-1f, WHOLE_SECOND))
        assertNull(coreLocationFixTreatment(Float.NEGATIVE_INFINITY, WHOLE_SECOND))
        assertNull(coreLocationFixTreatment(Float.NaN, WHOLE_SECOND))
    }

    @Test
    fun `a passing timestamp with milliseconds is rounded down to its own second and never up`() {
        assertEquals(WHOLE_SECOND, coreLocationFixTreatment(5f, WHOLE_SECOND + 1L)!!.timestampEpochMillis)
        assertEquals(WHOLE_SECOND, coreLocationFixTreatment(5f, WHOLE_SECOND + 183L)!!.timestampEpochMillis)
        assertEquals(WHOLE_SECOND, coreLocationFixTreatment(5f, WHOLE_SECOND + 500L)!!.timestampEpochMillis)
        assertEquals(WHOLE_SECOND, coreLocationFixTreatment(5f, WHOLE_SECOND + 999L)!!.timestampEpochMillis)
    }

    @Test
    fun `a timestamp on the whole second is unchanged - passing or coarse`() {
        assertEquals(WHOLE_SECOND, coreLocationFixTreatment(5f, WHOLE_SECOND)!!.timestampEpochMillis)
        assertEquals(WHOLE_SECOND, coreLocationFixTreatment(50f, WHOLE_SECOND)!!.timestampEpochMillis)
    }

    /** The review's S2 (RECORD -2260): the three edges no case covered. */
    @Test
    fun `an infinite accuracy is coarse and keeps its milliseconds`() {
        val treated = coreLocationFixTreatment(Float.POSITIVE_INFINITY, WHOLE_SECOND + 183L)!!
        assertEquals(FixProvider.CORE_LOCATION_COARSE, treated.provider)
        assertEquals(WHOLE_SECOND + 183L, treated.timestampEpochMillis)
    }

    /** Before 1970 the second below is the more negative one: rounding down is toward negative infinity, not toward zero. */
    @Test
    fun `a negative timestamp with milliseconds is rounded down to the earlier second`() {
        assertEquals(-2_000L, coreLocationFixTreatment(5f, -1_500L)!!.timestampEpochMillis)
        assertEquals(-1_000L, coreLocationFixTreatment(5f, -1L)!!.timestampEpochMillis)
        assertEquals(-1_000L, coreLocationFixTreatment(5f, -1_000L)!!.timestampEpochMillis)
    }

    @Test
    fun `a negative zero accuracy passes as zero does`() {
        val treated = coreLocationFixTreatment(-0f, WHOLE_SECOND + 183L)!!
        assertEquals(FixProvider.CORE_LOCATION, treated.provider)
        assertEquals(WHOLE_SECOND, treated.timestampEpochMillis)
    }

    @Test
    fun `the live gate takes a passing fix and refuses a coarse one well under its 50 m`() {
        assertTrue(acceptLiveFix(update(19f, WHOLE_SECOND + 640L)))
        assertFalse(acceptLiveFix(update(21f, WHOLE_SECOND + 640L)))
    }

    @Test
    fun `a fix the rule made never disagrees with the timestamp rule`() {
        for (millis in listOf(0L, 1L, 183L, 500L, 999L)) {
            for (accuracy in listOf(5f, 20f, 21f, 80f)) {
                val treated = coreLocationFixTreatment(accuracy, WHOLE_SECOND + millis)!!
                if (millis == 0L && !treated.provider.mayAct) continue // a coarse fix on the whole second: kept as it is
                assertFalse("$accuracy m at +$millis ms", treated.provider.disagreesWithTimestampRule(treated.timestampEpochMillis))
            }
        }
    }

    @Test
    fun `a coarse fix's stored point is left out as a network fix is`() {
        val point = update(30f, WHOLE_SECOND + 412L).toTrackPoint()
        assertTrue(point.isNetworkProviderFix())
        assertEquals(emptyList<Any>(), excludeNetworkProviderFixes(listOf(point)))
    }

    /**
     * Forager-iOS probe A (run 46998655224, artifact `probe-a`, `fixes.tsv`; Forager-iOS RECORD -256): the 94 fixes a
     * simulated iPhone delivered, foreground and background, each with the time it printed and its horizontal accuracy.
     * Every one carries milliseconds, so stored as it came every one would read as a network fix and the track would
     * be empty. A simulator's values only: what a real iPhone reports is not known.
     */
    @Test
    fun `probe A's 94 simulated fixes all read as network fixes before the rule and none after it`() {
        assertEquals(94, PROBE_A.size)
        assertTrue(PROBE_A.all { isNetworkProviderTimestamp(it.timestampEpochMillis) })
        val stored = PROBE_A.map { fix ->
            val treated = coreLocationFixTreatment(fix.horizontalAccuracyMeters, fix.timestampEpochMillis)!!
            assertEquals("fix ${fix.n}", FixProvider.CORE_LOCATION, treated.provider)
            update(fix.horizontalAccuracyMeters, treated.timestampEpochMillis, treated.provider).toTrackPoint()
        }
        assertTrue(stored.none { it.isNetworkProviderFix() })
        assertEquals(94, excludeNetworkProviderFixes(stored).size)
    }

    private fun update(accuracy: Float, timestampEpochMillis: Long, provider: FixProvider? = null): LocationFix.Update {
        val treated = coreLocationFixTreatment(accuracy, timestampEpochMillis)!!
        return LocationFix.Update(
            lat = 40.780927,
            lng = -73.967087,
            altitude = null,
            accuracyMeters = accuracy,
            timestampEpochMillis = treated.timestampEpochMillis,
            provider = provider ?: treated.provider,
        )
    }

    private data class ProbeFix(val n: Int, val appState: String, val timestampEpochMillis: Long, val horizontalAccuracyMeters: Float)

    private companion object {
        const val WHOLE_SECOND = 1_796_256_069_000L

        val PROBE_A = listOf(
        ProbeFix(1, "foreground-active", 1796255927676L, 5.0f), // 2026-12-02T23:58:47.676Z
        ProbeFix(2, "foreground-active", 1796255928818L, 5.0f), // 2026-12-02T23:58:48.818Z
        ProbeFix(3, "foreground-active", 1796255977251L, 5.0f), // 2026-12-02T23:59:37.251Z
        ProbeFix(4, "foreground-active", 1796255978257L, 5.0f), // 2026-12-02T23:59:38.257Z
        ProbeFix(5, "foreground-active", 1796255979261L, 5.0f), // 2026-12-02T23:59:39.261Z
        ProbeFix(6, "foreground-active", 1796255980269L, 5.0f), // 2026-12-02T23:59:40.269Z
        ProbeFix(7, "foreground-active", 1796255981272L, 5.0f), // 2026-12-02T23:59:41.272Z
        ProbeFix(8, "foreground-active", 1796255982282L, 5.0f), // 2026-12-02T23:59:42.282Z
        ProbeFix(9, "foreground-active", 1796255983290L, 5.0f), // 2026-12-02T23:59:43.290Z
        ProbeFix(10, "foreground-active", 1796255984299L, 5.0f), // 2026-12-02T23:59:44.299Z
        ProbeFix(11, "foreground-active", 1796255985302L, 5.0f), // 2026-12-02T23:59:45.302Z
        ProbeFix(12, "foreground-active", 1796255986307L, 5.0f), // 2026-12-02T23:59:46.307Z
        ProbeFix(13, "foreground-active", 1796255987334L, 5.0f), // 2026-12-02T23:59:47.334Z
        ProbeFix(14, "foreground-active", 1796255988340L, 5.0f), // 2026-12-02T23:59:48.340Z
        ProbeFix(15, "foreground-active", 1796255989359L, 5.0f), // 2026-12-02T23:59:49.359Z
        ProbeFix(16, "foreground-active", 1796255990369L, 5.0f), // 2026-12-02T23:59:50.369Z
        ProbeFix(17, "foreground-active", 1796255991379L, 5.0f), // 2026-12-02T23:59:51.379Z
        ProbeFix(18, "foreground-active", 1796255992387L, 5.0f), // 2026-12-02T23:59:52.387Z
        ProbeFix(19, "foreground-active", 1796255993398L, 5.0f), // 2026-12-02T23:59:53.398Z
        ProbeFix(20, "foreground-active", 1796255994409L, 5.0f), // 2026-12-02T23:59:54.409Z
        ProbeFix(21, "foreground-active", 1796255995414L, 5.0f), // 2026-12-02T23:59:55.414Z
        ProbeFix(22, "foreground-active", 1796255996419L, 5.0f), // 2026-12-02T23:59:56.419Z
        ProbeFix(23, "foreground-active", 1796255997422L, 5.0f), // 2026-12-02T23:59:57.422Z
        ProbeFix(24, "foreground-active", 1796255998427L, 5.0f), // 2026-12-02T23:59:58.427Z
        ProbeFix(25, "foreground-active", 1796255999436L, 5.0f), // 2026-12-02T23:59:59.436Z
        ProbeFix(26, "foreground-active", 1796256000678L, 5.0f), // 2026-12-03T00:00:00.678Z
        ProbeFix(27, "foreground-active", 1796256001707L, 5.0f), // 2026-12-03T00:00:01.707Z
        ProbeFix(28, "foreground-active", 1796256002714L, 5.0f), // 2026-12-03T00:00:02.714Z
        ProbeFix(29, "foreground-active", 1796256003715L, 5.0f), // 2026-12-03T00:00:03.715Z
        ProbeFix(30, "foreground-active", 1796256004722L, 5.0f), // 2026-12-03T00:00:04.722Z
        ProbeFix(31, "foreground-active", 1796256005729L, 5.0f), // 2026-12-03T00:00:05.729Z
        ProbeFix(32, "foreground-active", 1796256006732L, 5.0f), // 2026-12-03T00:00:06.732Z
        ProbeFix(33, "foreground-active", 1796256007736L, 5.0f), // 2026-12-03T00:00:07.736Z
        ProbeFix(34, "foreground-active", 1796256008745L, 5.0f), // 2026-12-03T00:00:08.745Z
        ProbeFix(35, "foreground-active", 1796256009749L, 5.0f), // 2026-12-03T00:00:09.749Z
        ProbeFix(36, "foreground-active", 1796256010759L, 5.0f), // 2026-12-03T00:00:10.759Z
        ProbeFix(37, "foreground-active", 1796256011768L, 5.0f), // 2026-12-03T00:00:11.768Z
        ProbeFix(38, "foreground-active", 1796256012770L, 5.0f), // 2026-12-03T00:00:12.770Z
        ProbeFix(39, "foreground-active", 1796256013776L, 5.0f), // 2026-12-03T00:00:13.776Z
        ProbeFix(40, "foreground-active", 1796256014778L, 5.0f), // 2026-12-03T00:00:14.778Z
        ProbeFix(41, "foreground-inactive", 1796256015799L, 5.0f), // 2026-12-03T00:00:15.799Z
        ProbeFix(42, "foreground-inactive", 1796256016813L, 5.0f), // 2026-12-03T00:00:16.813Z
        ProbeFix(43, "foreground-inactive", 1796256017821L, 5.0f), // 2026-12-03T00:00:17.821Z
        ProbeFix(44, "foreground-inactive", 1796256018828L, 5.0f), // 2026-12-03T00:00:18.828Z
        ProbeFix(45, "foreground-inactive", 1796256019828L, 5.0f), // 2026-12-03T00:00:19.828Z
        ProbeFix(46, "foreground-inactive", 1796256020839L, 5.0f), // 2026-12-03T00:00:20.839Z
        ProbeFix(47, "foreground-inactive", 1796256021839L, 5.0f), // 2026-12-03T00:00:21.839Z
        ProbeFix(48, "background", 1796256022851L, 5.0f), // 2026-12-03T00:00:22.851Z
        ProbeFix(49, "background", 1796256023870L, 5.0f), // 2026-12-03T00:00:23.870Z
        ProbeFix(50, "background", 1796256024878L, 5.0f), // 2026-12-03T00:00:24.878Z
        ProbeFix(51, "background", 1796256025879L, 5.0f), // 2026-12-03T00:00:25.879Z
        ProbeFix(52, "background", 1796256026886L, 5.0f), // 2026-12-03T00:00:26.886Z
        ProbeFix(53, "background", 1796256027893L, 5.0f), // 2026-12-03T00:00:27.893Z
        ProbeFix(54, "background", 1796256028895L, 5.0f), // 2026-12-03T00:00:28.895Z
        ProbeFix(55, "background", 1796256029903L, 5.0f), // 2026-12-03T00:00:29.903Z
        ProbeFix(56, "background", 1796256030917L, 5.0f), // 2026-12-03T00:00:30.917Z
        ProbeFix(57, "background", 1796256031922L, 5.0f), // 2026-12-03T00:00:31.922Z
        ProbeFix(58, "background", 1796256032930L, 5.0f), // 2026-12-03T00:00:32.930Z
        ProbeFix(59, "background", 1796256033933L, 5.0f), // 2026-12-03T00:00:33.933Z
        ProbeFix(60, "background", 1796256034942L, 5.0f), // 2026-12-03T00:00:34.942Z
        ProbeFix(61, "background", 1796256035952L, 5.0f), // 2026-12-03T00:00:35.952Z
        ProbeFix(62, "background", 1796256036961L, 5.0f), // 2026-12-03T00:00:36.961Z
        ProbeFix(63, "background", 1796256037971L, 5.0f), // 2026-12-03T00:00:37.971Z
        ProbeFix(64, "background", 1796256038974L, 5.0f), // 2026-12-03T00:00:38.974Z
        ProbeFix(65, "background", 1796256039975L, 5.0f), // 2026-12-03T00:00:39.975Z
        ProbeFix(66, "background", 1796256040980L, 5.0f), // 2026-12-03T00:00:40.980Z
        ProbeFix(67, "background", 1796256041990L, 5.0f), // 2026-12-03T00:00:41.990Z
        ProbeFix(68, "background", 1796256042997L, 5.0f), // 2026-12-03T00:00:42.997Z
        ProbeFix(69, "background", 1796256044006L, 5.0f), // 2026-12-03T00:00:44.006Z
        ProbeFix(70, "background", 1796256045014L, 5.0f), // 2026-12-03T00:00:45.014Z
        ProbeFix(71, "background", 1796256046031L, 5.0f), // 2026-12-03T00:00:46.031Z
        ProbeFix(72, "background", 1796256047037L, 5.0f), // 2026-12-03T00:00:47.037Z
        ProbeFix(73, "background", 1796256048043L, 5.0f), // 2026-12-03T00:00:48.043Z
        ProbeFix(74, "background", 1796256049049L, 5.0f), // 2026-12-03T00:00:49.049Z
        ProbeFix(75, "background", 1796256050059L, 5.0f), // 2026-12-03T00:00:50.059Z
        ProbeFix(76, "background", 1796256051063L, 5.0f), // 2026-12-03T00:00:51.063Z
        ProbeFix(77, "background", 1796256052073L, 5.0f), // 2026-12-03T00:00:52.073Z
        ProbeFix(78, "background", 1796256053074L, 5.0f), // 2026-12-03T00:00:53.074Z
        ProbeFix(79, "background", 1796256054083L, 5.0f), // 2026-12-03T00:00:54.083Z
        ProbeFix(80, "background", 1796256055086L, 5.0f), // 2026-12-03T00:00:55.086Z
        ProbeFix(81, "background", 1796256056096L, 5.0f), // 2026-12-03T00:00:56.096Z
        ProbeFix(82, "background", 1796256057099L, 5.0f), // 2026-12-03T00:00:57.099Z
        ProbeFix(83, "background", 1796256058107L, 5.0f), // 2026-12-03T00:00:58.107Z
        ProbeFix(84, "background", 1796256059117L, 5.0f), // 2026-12-03T00:00:59.117Z
        ProbeFix(85, "background", 1796256060124L, 5.0f), // 2026-12-03T00:01:00.124Z
        ProbeFix(86, "background", 1796256061131L, 5.0f), // 2026-12-03T00:01:01.131Z
        ProbeFix(87, "background", 1796256062140L, 5.0f), // 2026-12-03T00:01:02.140Z
        ProbeFix(88, "background", 1796256063143L, 5.0f), // 2026-12-03T00:01:03.143Z
        ProbeFix(89, "background", 1796256064143L, 5.0f), // 2026-12-03T00:01:04.143Z
        ProbeFix(90, "background", 1796256065153L, 5.0f), // 2026-12-03T00:01:05.153Z
        ProbeFix(91, "background", 1796256066162L, 5.0f), // 2026-12-03T00:01:06.162Z
        ProbeFix(92, "background", 1796256067171L, 5.0f), // 2026-12-03T00:01:07.171Z
        ProbeFix(93, "background", 1796256068179L, 5.0f), // 2026-12-03T00:01:08.179Z
        ProbeFix(94, "background", 1796256069183L, 5.0f), // 2026-12-03T00:01:09.183Z
        )
    }
}
