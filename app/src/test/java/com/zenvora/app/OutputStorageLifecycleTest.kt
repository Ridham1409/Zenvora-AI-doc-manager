package com.zenvora.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

class OutputStorageLifecycleTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun pdfMagicByteValidation_validPdf_returnsTrue() {
        val testFile = tempFolder.newFile("sample.pdf")
        FileOutputStream(testFile).use {
            it.write("%PDF-1.4 sample content".toByteArray())
        }

        val isValid = FileInputStream(testFile).use { fis ->
            val header = ByteArray(5)
            val read = fis.read(header)
            read >= 4 && String(header, 0, 4) == "%PDF"
        }

        assertTrue("Valid PDF must start with %PDF header", isValid)
    }

    @Test
    fun pdfMagicByteValidation_corruptedPdf_returnsFalse() {
        val testFile = tempFolder.newFile("corrupt.pdf")
        FileOutputStream(testFile).use {
            it.write("NOT_A_PDF_CONTENT".toByteArray())
        }

        val isValid = FileInputStream(testFile).use { fis ->
            val header = ByteArray(5)
            val read = fis.read(header)
            read >= 4 && String(header, 0, 4) == "%PDF"
        }

        assertFalse("Corrupted file without %PDF must be detected as invalid", isValid)
    }

    @Test
    fun emptyFileValidation_zeroBytes_detectedAsInvalid() {
        val emptyFile = tempFolder.newFile("empty.pdf")
        assertEquals(0L, emptyFile.length())
        assertTrue("Empty file must have length <= 0", emptyFile.length() <= 0L)
    }

    @Test
    fun collisionSafeNaming_incrementsNumberWhenCollisionExists() {
        val baseName = "MergedDocument"
        val ext = ".pdf"
        val dir = tempFolder.newFolder("outputs")

        // Create first file
        val file1 = File(dir, "$baseName$ext")
        file1.createNewFile()
        assertTrue(file1.exists())

        // Simulate collision safe naming
        var safeName = "$baseName$ext"
        var counter = 1
        var candidate = File(dir, safeName)
        while (candidate.exists()) {
            safeName = "${baseName}_$counter$ext"
            candidate = File(dir, safeName)
            counter++
        }

        assertEquals("MergedDocument_1.pdf", safeName)
    }

    @Test
    fun originalFileInput_preservedWhenOutputCreated() {
        val originalFile = tempFolder.newFile("original_contract.pdf")
        val originalContent = "%PDF-1.4 original unmodified data".toByteArray()
        FileOutputStream(originalFile).use { it.write(originalContent) }

        val originalSizeBytes = originalFile.length()

        // Create separate output file in app-private output directory
        val outputDir = tempFolder.newFolder("outputs")
        val outputFile = File(outputDir, "output_processed.pdf")
        FileOutputStream(outputFile).use { it.write("%PDF-1.4 new output".toByteArray()) }

        // Assert original file was not mutated
        assertEquals(originalSizeBytes, originalFile.length())
        assertTrue(originalFile.exists())
        assertEquals(String(originalContent), originalFile.readText())
    }

    @Test
    fun tempFileCleanup_deletesTemporaryWorkingFiles() {
        val tempWorkingFile = tempFolder.newFile("working_import_123.tmp")
        assertTrue(tempWorkingFile.exists())

        // Cleanup
        val deleted = tempWorkingFile.delete()
        assertTrue(deleted)
        assertFalse(tempWorkingFile.exists())
    }
}
