package com.zynergylabs.forager.app.domain

/**
 * What Kotlin/Native can give: the class's simple name. It can differ from the JVM's `javaClass.simpleName`: an anonymous class
 * has no name here, so this gives "" (as the JVM gives "" for an anonymous class), and Kotlin/Native may name a local or nested
 * class differently from the JVM's binary name rules.
 */
actual fun Throwable.simpleClassName(): String = this::class.simpleName ?: ""
