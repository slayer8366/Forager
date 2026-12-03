package com.zynergylabs.forager.app.data.local.fungiindex

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.zynergylabs.forager.app.data.local.testSql
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The shipped fungi index, opened the way the app opens it: [FungiIndexDatabase.create], which is Room 3's `createFromAsset`
 * over `AndroidSQLiteDriver` (Room 3 review S1; the owner, RECORD -2240: "Fungi test, PR, merge; S22 later (Recommended)").
 * The real asset, `app/src/main/assets/databases/fungi_index.db`, not a seeded copy: Room copies it on first open and checks
 * its identity hash against this build's, so a hash that drifted, a driver that cannot read the copy, or a missing asset all
 * fail here. The figures below were read from the asset itself (11,257 taxa and 44,183 names; `Hericium erinaceus` is taxon
 * 49158 with 10,028 observations); when the index is regenerated they change with it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FungiIndexShippedAssetTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private lateinit var database: FungiIndexDatabase

    @Before
    fun setUp() {
        // First launch: no copy on the device yet, so Room copies the asset.
        context.deleteDatabase(DATABASE_NAME)
        check(!context.getDatabasePath(DATABASE_NAME).exists()) { "an earlier copy of $DATABASE_NAME is still there" }
        database = FungiIndexDatabase.create(context)
    }

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(DATABASE_NAME)
    }

    @Test
    fun `the shipped index opens through createFromAsset, holds every taxon and name, and finds lion's mane`() = runBlocking {
        val matches = database.fungiIndexDao().searchByNormalizedName("lions mane mushroom", rawLimit = 10)

        assertEquals(
            "the two common names of Hericium erinaceus that normalize to the query",
            listOf(
                FungiNameMatchRow(49158L, "lion's mane mushroom", false, "Hericium erinaceus", 10028),
                FungiNameMatchRow(49158L, "lion's-mane mushroom", false, "Hericium erinaceus", 10028),
            ),
            matches.sortedBy { it.matchedName },
        )
        assertEquals("taxa in the shipped index", 11257L, count("fungi_taxa"))
        assertEquals("names in the shipped index", 44183L, count("fungi_taxon_names"))
        assertEquals("the copy Room made is the file the app reads", true, File(context.getDatabasePath(DATABASE_NAME).path).isFile)
    }

    private fun count(table: String): Long = database.testSql().query("SELECT COUNT(*) FROM `$table`").use { c ->
        c.moveToFirst()
        c.getLong(0)
    }

    private companion object {
        const val DATABASE_NAME = "fungi_index.db"
    }
}
