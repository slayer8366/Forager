package com.zynergylabs.forager.app.domain

/**
 * A throwable's class name for a log or a state's reason (dispatch 2026-12-26-01, routing move 2). On the JVM (Android) it is
 * `javaClass.simpleName`, the text the next-turn code wrote in `:app`, so Android's lines are the same by construction.
 */
expect fun Throwable.simpleClassName(): String
