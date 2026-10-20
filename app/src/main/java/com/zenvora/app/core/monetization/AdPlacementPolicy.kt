package com.zenvora.app.core.monetization

/**
 * Enforces UX and privacy boundaries for where advertisements may and may NOT appear.
 */
object AdPlacementPolicy {

    /**
     * Set of screen tags and contexts where advertisements are STRICTLY PROHIBITED.
     * Ads must never interfere with critical user workflows, camera capture, reading, or security.
     */
    val FORBIDDEN_CONTEXTS: Set<String> = setOf(
        "pdf_viewer",             // Never obstruct document reading/viewing
        "document_detail",       // Never place ads over sensitive document metadata
        "pin_auth",              // Never display ads on security/authentication gates
        "pin_setup",             // Never display ads during PIN creation/enrollment
        "auth_signin",           // Never display ads on sign-in
        "auth_phone",            // Never display ads on mobile entry
        "auth_otp",              // Never display ads on OTP verification
        "zen_ai_chat",          // Never display full-screen ads during active Zen AI chat
        "document_scanner",      // Never interrupt camera/document scanning
        "ocr_processing",        // Never disrupt on-device indexing
        "rename_dialog",         // Never disrupt confirmation dialogs
        "backup_restore",        // Never display ads during backup or restore operations
        "document_save",         // Never display ads during file saving/export in-progress
        "sign_out",              // Never display ads during sign-out
        "account_deletion",      // Never display ads during account deletion
        "error_recovery"         // Never display ads during error recovery
    )

    /**
     * Checks if ads are permitted in the given screen context.
     */
    fun isAdAllowed(contextTag: String): Boolean {
        if (!AdMobConfig.isAdsEnabled) return false
        val normalized = contextTag.trim().lowercase()
        return !FORBIDDEN_CONTEXTS.contains(normalized)
    }
}
