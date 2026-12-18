package com.zynergylabs.forager.app.data.routedata

import com.zynergylabs.forager.app.domain.routedata.RegionRouteData
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * `RegionRouteData.Stored.folder` holds a path string since the type moved to `:shared` (dispatch 2026-12-18-01; the
 * planner's ruling on Q1). Android converts at its edges: `folder.path` where `RegionRouteStore.status` builds the state,
 * and `File(folder)` in `routeDataForPoint` and `routeDataForPoints`, where a route is asked for. The round trip must give
 * the same `File` back, or BRouter would be handed a different folder.
 */
class RegionRouteFolderPathTest {

    private val root: File = Files.createTempDirectory("route-folders").toFile()

    private val folders = listOf(
        File(root, "1"),
        File(root, "-3"),
        File(root, Long.MAX_VALUE.toString()),
        File(root, "${Long.MIN_VALUE}"),
        File("/routes/1"),
        File("/r"),
        File("relative/7"),
        File("/a//b/"),
        File("/a/./b/../c"),
        File(""),
        File("/"),
        File(File("/routes"), "with space"),
        File(root, "é☃🍄"),
    )

    @Test
    fun `the path a Stored state holds gives the same File back`() {
        folders.forEach { folder ->
            val back = File(RegionRouteData.Stored("run", "t", 1L, folder.path).folder)
            assertEquals(folder.path, folder, back)
            assertEquals(folder.path, folder.path, back.path)
            assertEquals(folder.path, folder.absolutePath, back.absolutePath)
        }
    }

    @Test
    fun `the store's own folder for a region survives the round trip`() {
        val store = RegionRouteStore(root) { _, _ -> }
        listOf(1L, 2L, -3L, 9_007_199_254_740_993L).forEach { id ->
            val folder = store.folderFor(id)
            assertEquals(folder, File(folder.path))
        }
    }
}
