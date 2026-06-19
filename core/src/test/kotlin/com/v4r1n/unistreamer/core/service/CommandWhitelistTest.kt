package com.v4r1n.unistreamer.core.service

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CommandWhitelistTest {
    private val whitelist = CommandWhitelist(setOf("lp", "give"))

    @Test
    fun `allows configured command roots`() {
        assertTrue(whitelist.isAllowed("lp user Steve permission set test true"))
        assertTrue(whitelist.isAllowed("/give Steve diamond 1"))
    }

    @Test
    fun `blocks unknown roots and command chaining`() {
        assertFalse(whitelist.isAllowed("op Steve"))
        assertFalse(whitelist.isAllowed("give Steve diamond 1; op Steve"))
        assertFalse(whitelist.isAllowed(""))
    }
}
