package com.zynergylabs.forager.app.map

/** [PropertiesText.parse]: `java.util.Properties.load`'s rules, in common code. */
actual fun loadRegionMetadataProperties(bytes: ByteArray): PropertiesLoad = PropertiesText.parse(bytes)
