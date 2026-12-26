package com.zynergylabs.forager.app.domain

/** `javaClass.simpleName`, exactly as `:app` read it before the next-turn code moved (dispatch 2026-12-26-01, move 2). */
actual fun Throwable.simpleClassName(): String = javaClass.simpleName
