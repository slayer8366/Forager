package com.zynergylabs.forager.app.data.remote

import android.util.Log
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.zynergylabs.forager.app.net.UserAgentInterceptor
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

/**
 * The one builder for the app's JSON APIs (dispatch 2026-09-28-658, D4): [INaturalistClient],
 * [OpenMeteoClient] and [OpenMeteoArchiveClient] each had a hand-copied OkHttp and Retrofit
 * builder that differed only in the base URL and the API type, and each said it was "the only
 * place that constructs Retrofit/OkHttp". This is the one place for these three; a change to the
 * User-Agent, the timeouts or the debug logging now lands in all of them. The map's tile client
 * (`map/MapHttpClient`) is built separately, for MapLibre, and is not one of these.
 */
internal object ApiClients {

    /** The tag the debug build's request lines go under: OkHttp's own default, kept so a fault hunt reads the same tag. */
    private const val LOG_TAG = "okhttp.OkHttpClient"

    /** The OkHttp client every JSON API uses: the app's User-Agent, 15 s timeouts, and request logging in debug builds. */
    fun httpClient(debug: Boolean): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(UserAgentInterceptor())
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .apply {
                if (debug) {
                    addInterceptor(
                        // Bug 48: no position in the log. These APIs carry their whole map area in the query and nothing
                        // in the path, so OkHttp's own interceptor builds the line and the query is taken out of it before
                        // it is written. BASIC never prints a body; no position is in a header.
                        HttpLoggingInterceptor { message -> Log.d(LOG_TAG, ApiRequestLog.withoutPosition(message)) }.apply {
                            level = HttpLoggingInterceptor.Level.BASIC
                        },
                    )
                }
            }
            .build()

    /** A Retrofit [api] at [baseUrl] over [httpClient], reading JSON that may carry keys it does not know. */
    fun <T> create(baseUrl: String, api: Class<T>, debug: Boolean): T {
        val json = Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }
        val retrofit = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(httpClient(debug))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        return retrofit.create(api)
    }
}

/**
 * What the debug build's request logging writes, minus any position (bug 48). OkHttp 4.12.0's logging interceptor has no
 * switch of its own for query values, so the line it builds is taken apart here: every web address in it is kept down to
 * its host and path, which is the whole of what a fault is found with on these services.
 *
 * The query goes, values and all: the iNaturalist and Open-Meteo clients carry their position there (`lat`, `lng`,
 * `latitude`, `longitude`), and nothing in these services' paths holds one. An address with no query is kept as it is.
 */
internal object ApiRequestLog {

    /** [line] as HttpLoggingInterceptor built it, with the query out of any web address in it. */
    fun withoutPosition(line: String): String = URL_IN_TEXT.replace(line) { match ->
        val address = match.value
        val question = address.indexOf('?')
        if (question < 0) address else address.substring(0, question)
    }

    /** A web address in a log line, up to the first space or the end of the line. */
    private val URL_IN_TEXT = Regex("""https?://\S+""")
}
