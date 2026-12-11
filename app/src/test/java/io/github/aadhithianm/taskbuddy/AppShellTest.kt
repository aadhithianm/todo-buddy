package io.github.aadhithianm.taskbuddy

import org.junit.Assert.assertEquals
import org.junit.Test

class AppShellTest {
    @Test
    fun applicationIdMatchesOwnerNamespace() {
        assertEquals("io.github.aadhithianm.taskbuddy", BuildConfig.APPLICATION_ID)
    }
}
