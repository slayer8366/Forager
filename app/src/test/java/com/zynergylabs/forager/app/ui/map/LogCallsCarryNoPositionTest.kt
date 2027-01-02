package com.zynergylabs.forager.app.ui.map

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Bug 48: no line Forager writes to the phone's log carries a position, a corner of a map area, or a web address with a
 * position in it. The privacy policy speaks only of "a coarse map position", and a bug report somebody sends holds the
 * system log.
 *
 * What this reads: every `.kt` file of the app's main code and of the shared module. Comments are taken out; string
 * literals are kept, since a log line's text is a literal and that is where a position stands. Every argument of every
 * call whose name ends in `Log`, and of `log`/`info`/`warn`, which is how this codebase reaches the log, is checked.
 *
 * What it catches: text built from a name that reads as a latitude or a longitude (`lat`, `lng`, `latitude`,
 * `longitude`, on a receiver too, such as `region.lat`), a camera target, and a map area (`bounds`, a bounding box).
 * Calls that only ask *whether* there is a target (`camera?.target != null`) are the shape the dispatch asks for and pass.
 *
 * What it cannot see, said plainly:
 * - a position put in a variable under another name before it is logged: `val where = region.lat` then `log(where)`.
 *   Only the name of what the log line reads is judged, not where it came from.
 * - a figure that names a place without being called one: a map tile (`z/x/y`, about a degree square at zoom 15), an
 *   MGRS square, or a decimal figure computed from a coordinate before it is logged.
 * - a position inside a library's own message, or inside a whole object logged as a throwable: the throwable's text is
 *   not the app's, and what a library writes in it cannot be read from here.
 * - a call whose log text is built in another function and handed over as an argument this test does not name.
 * - a source file the walk does not reach: the counts asserted below are there to catch that, including that the app's
 *   walk sees the map's own files.
 */
class LogCallsCarryNoPositionTest {

    /** The app's main code, as this module's Gradle run sees it. */
    private val appRoots: List<File> = listOf(File("src/main/java"), File("app/src/main/java"))

    /** The shared module, which the same run sees one level up. */
    private val sharedRoots: List<File> = listOf(File("../shared/src/commonMain/kotlin"), File("../shared/src/commonMain/java"))

    @Test
    fun `no log call in the app or the shared module carries a position`() {
        val app = walked(appRoots)
        val shared = walked(sharedRoots)
        // Both trees must be read: a root that does not exist would make this pass for nothing.
        assertTrue("the app's main code was not read under $appRoots", app.isNotEmpty())
        assertTrue("the shared module was not read under $sharedRoots", shared.isNotEmpty())
        assertTrue(
            "the app's walk saw no map files: ${app.map { it.name }.sorted().take(5)}",
            app.any { it.path.contains("ui/map/") },
        )
        assertTrue("fewer than 200 app source files read: ${app.size}", app.size > 200)
        assertTrue("fewer than 50 shared source files read: ${shared.size}", shared.size > 50)

        val offenders = (app + shared).flatMap { file ->
            val text = withoutComments(file.readText())
            logArgumentsOf(text).flatMap { argument ->
                positionWords(argument).map { word -> "${file.path}: '$word' in <${argument.trim().replace('\n', ' ').take(150)}>" }
            }
        }
        assertTrue(
            "log calls carry a position (${app.size + shared.size} files read, ${logArgumentsOf(withoutComments(app.first { it.name == "MapDataRefresh.kt" }.readText())).size} calls in MapDataRefresh.kt alone): " +
                offenders.joinToString("; "),
            offenders.isEmpty(),
        )
    }

    @Test
    fun `the eight lines the bug named are each named by the check`() {
        // Each as the base wrote it, with the file and line it stands at, so a failure names every one.
        val before = listOf(
            // 1. the search frame's line.
            "MapDataRefresh.kt:104" to
                """Log.i(SEARCH_FRAME_LOG_TAG, "search frame ${'$'}searchFrameRequestId applied (${'$'}searchFrame) at ${'$'}{region.lat}, ${'$'}{region.lng}")""",
            // 2. the first frames.
            "MapListeners.kt:80" to
                """Log.i(MAPS_COMEBACK_LOG_TAG, "frame ${'$'}{firstFramesLogged[0]} fully=${'$'}fully view=${'$'}{state.mapView.width}x${'$'}{state.mapView.height} zoom=${'$'}{camera?.zoom} target=${'$'}{camera?.target} style=${'$'}{state.loadedStyle != null}")""",
            // 3. the first restore.
            "MapStyleReload.kt:117" to
                """Log.i(MAPS_COMEBACK_LOG_TAG, "restore before the style: view=${'$'}{state.mapView.width}x${'$'}{state.mapView.height} to zoom=${'$'}{it.zoom} target=${'$'}{it.target} (camera was zoom=${'$'}{map.cameraPosition.zoom})")""",
            // 4. the second.
            "MapStyleReload.kt:185" to
                """Log.i(MAPS_COMEBACK_LOG_TAG, "restore on the style load: view=${'$'}{state.mapView.width}x${'$'}{state.mapView.height}, camera was zoom=${'$'}{map.cameraPosition.zoom} target=${'$'}{map.cameraPosition.target}")""",
            // 5 to 8. the four camera-frame lines; 225 and 240 also hand the exception on.
            "MapCameraMoves.kt:225" to
                """Log.w(SIGHTINGS_MAP_TAG, "Camera frame bounds ${'$'}{frame.bounds} rejected; falling back to the region move.", e)""",
            "MapCameraMoves.kt:231" to
                """Log.w(SIGHTINGS_MAP_TAG, "No camera for bounds ${'$'}{frame.bounds}; falling back to the region move.")""",
            "MapCameraMoves.kt:240" to
                """Log.w(SIGHTINGS_MAP_TAG, "Camera frame bounds ${'$'}{frame.bounds} rejected; falling back to the region move.", e)""",
            "MapCameraMoves.kt:246" to
                """Log.w(SIGHTINGS_MAP_TAG, "No camera for bounds ${'$'}{frame.bounds}; falling back to the region move.")""",
        )
        val missed = before.filter { (_, call) -> positionWords(withoutComments(call)).isEmpty() }
        assertTrue("not caught by the check: " + missed.joinToString("; ") { it.first }, missed.isEmpty())
    }

    @Test
    fun `a call that only asks whether there is a target passes`() {
        val asked = listOf(
            """Log.i(TAG, "frame target=${'$'}{camera?.target != null}")""",
            """Log.i(TAG, "frame target=${'$'}{camera?.target != null}, style=${'$'}{state.loadedStyle != null}")""",
            """Log.i(TAG, "has target ${'$'}{map.cameraPosition.target != null}")""",
            """Log.i(TAG, "restore when ${'$'}{it.target != null}, zoom ${'$'}{it.zoom}")""",
        )
        val flagged = asked.filter { positionWords(withoutComments(it)).isNotEmpty() }
        assertTrue("asked-only lines flagged: $flagged", flagged.isEmpty())
    }

    @Test
    fun `a call written over several lines is read whole`() {
        // The dispatch asks for calls that run over several lines: the arguments are taken by their brackets, not by line.
        val across = """
            Log.i(
                MAPS_COMEBACK_LOG_TAG,
                "restore on the style load: zoom=${'$'}{map.cameraPosition.zoom} target=${'$'}{map.cameraPosition.target}",
            )
        """.trimIndent()
        assertTrue("a multi-line call was not caught", positionWords(withoutComments(across)).isNotEmpty())
    }

    @Test
    fun `a comment naming a latitude is not read as a log call`() {
        // Comments are taken out before the check, so a note about a coordinate is not a fault.
        val comment = """
            // region.lat is the searched place; it is never logged.
            val zoom = camera.zoom
        """.trimIndent()
        assertTrue("a comment was read", positionWords(withoutComments(comment)).isEmpty())
    }

    private fun walked(roots: List<File>): List<File> =
        roots.firstOrNull { it.isDirectory }?.walkTopDown()?.filter { it.isFile && it.extension == "kt" }?.toList().orEmpty()

    /**
     * Comments out, string literals kept: a log line's text is a literal, and that is where the position stands. A
     * literal is skipped over while the scan runs, so a `//` inside one is never taken for a comment's start.
     */
    private fun withoutComments(text: String): String {
        val out = StringBuilder()
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (text.startsWith("/*", i)) {
                val end = text.indexOf("*/", i + 2)
                i = if (end < 0) text.length else end + 2
                out.append(' ')
            } else if (text.startsWith("//", i)) {
                i = text.indexOf('\n', i).let { if (it < 0) text.length else it }
            } else if (c == '"' && text.startsWith("\"\"\"", i)) {
                val end = text.indexOf("\"\"\"", i + 3)
                val stop = if (end < 0) text.length else end + 3
                out.append(text, i, stop)
                i = stop
            } else if (c == '"') {
                out.append(c)
                i++
                while (i < text.length && text[i] != '"') {
                    if (text[i] == '\\' && i + 1 < text.length) {
                        out.append(text, i, i + 2)
                        i += 2
                    } else {
                        out.append(text[i])
                        i++
                    }
                }
                if (i < text.length) {
                    out.append('"')
                    i++
                }
            } else {
                out.append(c)
                i++
            }
        }
        return out.toString()
    }

    /**
     * Every argument of every call that reaches the log: `Log.i(`/`Log.w(` and their like, and this codebase's own
     * sinks `log(`, `info(` and `warn(`. The bracket after the name is optional between the two, since `Log` writes
     * through a method of its own (`Log.i`) while the sinks are called by name.
     */
    private fun logArgumentsOf(text: String): List<String> {
        val arguments = mutableListOf<String>()
        // `Log` on its own, names ending in log or Log (errorLog), and this codebase's own sinks.
        val call = Regex("""\b([A-Za-z_][A-Za-z0-9_]*[Ll]og|Log|log|info|warn)\s*(\.[A-Za-z_][A-Za-z0-9_]*)?\s*\(""")
        for (match in call.findAll(text)) {
            // The pattern's own last character is the opening bracket, so the arguments start after it.
            val open = match.range.last + 1
            check(text.getOrNull(open - 1) == '(') { "the call pattern did not end at a bracket: <$match>" }
            var depth = 1
            var i = open
            var inString = false
            while (i < text.length && depth > 0) {
                val c = text[i]
                when {
                    inString && c == '\\' -> i += 2
                    inString && c == '"' -> inString = false
                    !inString && c == '"' -> inString = true
                    !inString && c == '(' -> depth++
                    !inString && c == ')' -> depth--
                    else -> Unit
                }
                i++
            }
            // depth back to 0 means the bracket at i - 1 closed it; take what lies between.
            if (depth == 0) arguments += text.substring(open, i - 1)
        }
        return arguments
    }

    /**
     * The positions in [argument]: a latitude or a longitude, a camera target, or a map area, each *read off a value* —
     * the name preceded by a `.` or a `?.`, as `region.lat`, `camera?.target` and `frame.bounds` are. None when the call
     * only asks *whether* a target exists.
     *
     * Words inside a message are not judged: "bounds" in a sentence that names no bounds is not a position, and neither
     * is a file's or a layer's own name. Only what the line reads out of a value is, which is what the dispatch's eight
     * lines were — and a bare `lat` with nothing before it is judged too, since a local of that name is a reading.
     */
    private fun positionWords(argument: String): List<String> {
        val words = mutableListOf<String>()
        // A receiver, then `.` or `?.`, then the name. Written out rather than as a character class, so `?.` matches.
        val receiver = """[A-Za-z_][A-Za-z0-9_]*(?:\.|\?\.)+"""
        // A latitude or a longitude, read off a value, or a bare one of that name.
        for (m in Regex("""$receiver(lat|lng|latitude|longitude)\b|\b(lat|lng)\b""").findAll(argument)) {
            words += m.value
        }
        // A camera target read off a value, never a question about it: `camera?.target != null` asks, and passes.
        for (m in Regex("""$receiver target\b""".replace(" ", "")).findAll(argument)) {
            val tail = argument.drop(m.range.last + 1).trimStart()
            val askedOnly = tail.startsWith("!=") || tail.startsWith("==") || tail.startsWith("?:")
            if (!askedOnly) words += m.value
        }
        // A map area read off a value: `frame.bounds`.
        for (m in Regex("""$receiver(bounds|boundingBox)\b""").findAll(argument)) {
            words += m.value
        }
        return words.distinct()
    }
}