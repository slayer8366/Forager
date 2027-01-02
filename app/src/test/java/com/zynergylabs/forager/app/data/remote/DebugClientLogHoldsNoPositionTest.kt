package com.zynergylabs.forager.app.data.remote

import java.io.File
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

/**
 * Bug 48, item 5: a request carrying a made-up position, through the debug client as the app builds it, and the log holds
 * the host and not the position. The made-up place is 47.1234567, -122.7654321; nothing here is a real one.
 *
 * The request goes through the real client `ApiClients.httpClient(debug = true)` builds, which is the one the app wires
 * for the iNaturalist and Open-Meteo clients in debug builds, with a last interceptor standing in for the wire, as
 * `ClientUserAgentTest` does. The logging interceptor is the client's own, so what `ShadowLog` holds is what the phone's
 * log would hold. No MockWebServer is a dependency and none was added.
 *
 * The three APIs' paths are asserted to carry no position either, since a redacted query cannot hide one in a path.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DebugClientLogHoldsNoPositionTest {

    /** The tag the app's debug client writes under, OkHttp's own default. */
    private val LOG_TAG = "okhttp.OkHttpClient"

    private val lat = 47.1234567
    private val lng = -122.7654321

    @Before
    fun clearLog() {
        ShadowLog.clear()
    }

    @Test
    fun `a request with a made-up position logs the host and not the position`() {
        // Every line the request wrote, under whatever tag: a position must be in none of them. Under Robolectric the
        // stock OkHttp interceptor writes to Java's own logging rather than the phone's, so what is read here is the
        // app's own logger's line, which is the one the app's debug client installs.
        requestThroughDebugClient("https://api.inaturalist.org/v1/observations?lat=$lat&lng=$lng&radius=30")
        // Every line the request wrote, under whatever tag: a position must be in none of them.
        val everyTag = ShadowLog.getLogs().joinToString("\n") { it.msg ?: "" }
        val text = ShadowLog.getLogs().filter { it.tag == LOG_TAG }.joinToString("\n") { it.msg ?: "" }

        assertTrue("the app's debug client logged no request line", text.isNotEmpty())
        assertTrue("the host is gone from the line: $text", text.contains("api.inaturalist.org"))
        assertTrue("the path is gone from the line: $text", text.contains("/v1/observations"))
        assertFalse("the made-up latitude is in the log: $text", text.contains("47.1234567"))
        assertFalse("the made-up longitude is in the log: $text", text.contains("122.7654321"))
        assertFalse("a query value is in the log: $text", text.contains("lat="))
        assertFalse("the made-up latitude is in some other line of the log: $everyTag", everyTag.contains("47.1234567"))
        assertFalse("the made-up longitude is in some other line of the log: $everyTag", everyTag.contains("122.7654321"))
    }

    @Test
    fun `no position stands in a path of the three APIs`() {
        // The query's removal only covers query values, so a position in a path would still reach the log. These are
        // the services the debug client is built for, with the queries their own clients send.
        listOf(
            "https://api.inaturalist.org/v1/observations?lat=$lat&lng=$lng",
            "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lng",
            "https://archive-api.open-meteo.com/v1/archive?latitude=$lat&longitude=$lng",
        ).forEach { url ->
            val text = loggedText(url)
            assertFalse("$url: a position is in the log: $text", text.contains("47.1234567") || text.contains("122.7654321"))
        }
    }

    @Test
    fun `the debug client's logging keeps its level and takes the query out`() {
        // Held at the one place it is set. OkHttp 4.12.0 has no switch of its own for query values (checked by compiling
        // it: `redactQuery` does not resolve), so the line is built by OkHttp's interceptor and the query is removed here.
        val source = File("src/main/java/com/zynergylabs/forager/app/data/remote/ApiClients.kt").readText()
        assertTrue(
            "the logging level is not BASIC, the only level that prints no body",
            Regex("""level\s*=\s*HttpLoggingInterceptor\.Level\.BASIC""").containsMatchIn(source),
        )
        assertTrue(
            "the line OkHttp builds is not passed through the query's removal",
            Regex("""HttpLoggingInterceptor \{ message -> Log\.d\(LOG_TAG, ApiRequestLog\.withoutPosition\(message\)\) \}""")
                .containsMatchIn(source),
        )
    }

    @Test
    fun `the query is taken out of the line OkHttp builds, and the host and path stay`() {
        // The line as BASIC writes it: method, web address, the answer's code.
        val line = "---> Request GET https://api.inaturalist.org/v1/observations?lat=47.1234567&lng=-122.7654321&radius=30"
        val kept = ApiRequestLog.withoutPosition(line)
        assertEquals("---> Request GET https://api.inaturalist.org/v1/observations", kept)
        assertTrue("the host is gone: $kept", kept.contains("api.inaturalist.org"))
        assertTrue("the path is gone: $kept", kept.contains("/v1/observations"))
        assertFalse("the made-up latitude is kept: $kept", kept.contains("47.1234567"))
        assertFalse("the made-up longitude is kept: $kept", kept.contains("122.7654321"))

        // An address with no query, and a line with no address at all, are left exactly as they were.
        assertEquals("---> Response -> 200 https://api.open-meteo.com/v1/forecast", ApiRequestLog.withoutPosition("---> Response -> 200 https://api.open-meteo.com/v1/forecast"))
        assertEquals("END/200", ApiRequestLog.withoutPosition("END/200"))
    }

    @Test
    fun `the line OkHttp builds does carry the position, so the removal is what takes it out`() {
        // The other side of the same claim: the line the stock interceptor builds holds the made-up position whole, and
        // the app's removal is what takes it out of that line. The stock interceptor runs for real here, over a chain
        // whose last interceptor stands in for the wire, as `ClientUserAgentTest` does.
        val written = mutableListOf<String>()
        val stock = HttpLoggingInterceptor { line -> written += line }.apply { level = HttpLoggingInterceptor.Level.BASIC }
        val url = "https://api.inaturalist.org/v1/observations?lat=$lat&lng=$lng&radius=30"
        val client = OkHttpClient.Builder()
            .addInterceptor(stock)
            .addInterceptor { chain ->
                Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                    .body("{}".toResponseBody(null)).build()
            }
            .build()
        client.newCall(Request.Builder().url(url).build()).execute().close()

        val line = written.joinToString("\n")
        assertTrue("the interceptor wrote no line: $written", line.isNotEmpty())
        assertTrue("the line holds no address: $line", line.contains("api.inaturalist.org"))
        assertTrue("the line has no query: $line", line.contains("lat=$lat"))
        val kept = ApiRequestLog.withoutPosition(line)
        assertFalse("the made-up latitude survives the removal: $kept", kept.contains("47.1234567"))
        assertFalse("the made-up longitude survives the removal: $kept", kept.contains("122.7654321"))
        assertTrue("the host is gone: $kept", kept.contains("api.inaturalist.org"))
        assertTrue("the path is gone: $kept", kept.contains("/v1/observations"))
    }

    /** Sends [url] through the debug client and reads back what the phone's log would hold. */
    private fun loggedText(url: String): String {
        requestThroughDebugClient(url)
        return ShadowLog.getLogs().filter { it.tag == LOG_TAG }.joinToString("\n") { it.msg ?: "" }
    }

    private fun requestThroughDebugClient(url: String) {
        val client: OkHttpClient = ApiClients.httpClient(debug = true)
        var seen: Request? = null
        val wire = Interceptor { chain ->
            seen = chain.request()
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                .body("{}".toResponseBody(null)).build()
        }
        val response = client.newBuilder().addInterceptor(wire).build()
            .newCall(Request.Builder().url(url).build())
            .execute()
        response.close()
        assertEquals(url, seen?.url.toString())
    }
}