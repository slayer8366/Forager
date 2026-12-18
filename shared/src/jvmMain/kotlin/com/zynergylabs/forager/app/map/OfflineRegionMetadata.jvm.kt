package com.zynergylabs.forager.app.map

import java.util.Properties

/**
 * `java.util.Properties.load`, the call the reader made in `:app` before it moved (dispatch 2026-12-18-01): the same
 * `IllegalArgumentException` is the one refusal, with its own message.
 */
actual fun loadRegionMetadataProperties(bytes: ByteArray): PropertiesLoad {
    val properties = try {
        Properties().apply { load(bytes.inputStream()) }
    } catch (e: IllegalArgumentException) {
        return PropertiesLoad.Malformed(e.message)
    }
    return PropertiesLoad.Loaded(properties.stringPropertyNames().associateWith { properties.getProperty(it) })
}
