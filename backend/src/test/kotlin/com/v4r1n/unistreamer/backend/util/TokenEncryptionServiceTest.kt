package com.v4r1n.unistreamer.backend.util

import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class TokenEncryptionServiceTest {
    @Test
    fun `encrypts and decrypts token`() {
        val key = Base64.getEncoder().encodeToString(ByteArray(32) { it.toByte() })
        val service = TokenEncryptionService(key)

        val encrypted = service.encrypt("refresh-token")

        assertNotEquals("refresh-token", encrypted)
        assertEquals("refresh-token", service.decrypt(encrypted))
    }
}
