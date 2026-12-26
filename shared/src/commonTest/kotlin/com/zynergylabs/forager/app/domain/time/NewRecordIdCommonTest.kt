package com.zynergylabs.forager.app.domain.time

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A new record id has `UUID.randomUUID().toString()`'s form on every platform: 36 characters, lower-case, version 4. */
class NewRecordIdCommonTest {

    private val form = Regex("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}")

    @Test
    fun everyIdHasTheJdksRandomUuidForm() {
        repeat(1000) {
            val id = newRecordId()
            assertTrue(form.matches(id), "id \"$id\"")
        }
    }

    @Test
    fun idsDoNotRepeat() {
        assertEquals(1000, List(1000) { newRecordId() }.toSet().size)
    }
}
