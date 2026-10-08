package com.zenvora.app.domain.model

sealed class ZenvoraError(val userMessage: String) {
    data object FileNotFound : ZenvoraError("The requested document could not be located on your device.")
    data object PermissionDenied : ZenvoraError("Permission to access the document was not granted.")
    data class CorruptDocument(val details: String = "") : ZenvoraError("The document file is corrupted or in an unsupported format.")
    data object PasswordProtected : ZenvoraError("Password-protected documents cannot be processed.")
    data object OutOfMemoryRisk : ZenvoraError("The file is too large to safely process in device memory.")
    data class ProcessingFailed(val reason: String = "") : ZenvoraError("Processing failed. Please try again.")
    data object TargetKbUnreachable : ZenvoraError("The document could not be compressed to the requested target size.")
    data class StorageError(val reason: String = "") : ZenvoraError("A storage error occurred while saving the file.")
    data class Unknown(val message: String = "") : ZenvoraError("An unexpected error occurred.")
}
