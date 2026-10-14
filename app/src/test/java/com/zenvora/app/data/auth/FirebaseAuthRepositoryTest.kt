package com.zenvora.app.data.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FirebaseAuthRepositoryTest {

    @Test
    fun testAuthResultSuccess() {
        val result: AuthResult<String> = AuthResult.Success("UserToken123")
        assertTrue(result is AuthResult.Success)
        assertEquals("UserToken123", (result as AuthResult.Success).data)
    }

    @Test
    fun testAuthResultError() {
        val result: AuthResult<String> = AuthResult.Error("Network error occurred")
        assertTrue(result is AuthResult.Error)
        assertEquals("Network error occurred", (result as AuthResult.Error).message)
    }

    @Test
    fun testAuthResultAccountCollision() {
        val result: AuthResult<String> = AuthResult.AccountCollision("user@example.com")
        assertTrue(result is AuthResult.AccountCollision)
        assertEquals("user@example.com", (result as AuthResult.AccountCollision).existingEmail)
    }

    @Test
    fun testEmailAuthErrorMessages() {
        val invalidCreds = AuthResult.Error("Invalid email or password. Please verify your credentials.")
        assertTrue(invalidCreds is AuthResult.Error)
        assertEquals("Invalid email or password. Please verify your credentials.", invalidCreds.message)

        val userExists = AuthResult.Error("An account with this email already exists. Please sign in instead.")
        assertTrue(userExists is AuthResult.Error)
        assertEquals("An account with this email already exists. Please sign in instead.", userExists.message)
    }
}

