package com.zenvora.app

import com.zenvora.app.domain.model.ZenvoraError
import com.zenvora.app.domain.model.ZenvoraResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ZenvoraResultTest {

    @Test
    fun success_containsData_and_reportsSuccess() {
        val result: ZenvoraResult<String> = ZenvoraResult.Success("Zenvora Passport.pdf")

        assertTrue(result.isSuccess)
        assertFalse(result.isError)
        assertEquals("Zenvora Passport.pdf", result.getOrNull())
        assertNull(result.errorOrNull())
    }

    @Test
    fun error_containsTypedError_and_reportsError() {
        val error = ZenvoraError.FileNotFound
        val result: ZenvoraResult<String> = ZenvoraResult.Error(error)

        assertTrue(result.isError)
        assertFalse(result.isSuccess)
        assertNull(result.getOrNull())
        assertEquals(error, result.errorOrNull())
        assertEquals("The requested document could not be located on your device.", result.errorOrNull()?.userMessage)
    }
}
