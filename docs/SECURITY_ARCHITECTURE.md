# Zenvora Security & Privacy Architecture

**Date:** 2026-10-06  
**Status:** FROZEN  
**Core Invariant:** Privacy-First & Local-First

---

## 1. Security Trust Boundaries & Local-Only Guarantee

```
┌─────────────────────────────────────────────────────────────────────────┐
│                     ON-DEVICE LOCAL SANDBOX (TRUSTED)                   │
│                                                                         │
│  ┌───────────────────────┐             ┌─────────────────────────────┐  │
│  │   UI & VIEWMODELS     │ ◄─────────► │    DOMAIN USE CASES         │  │
│  └───────────────────────┘             └──────────────┬──────────────┘  │
│                                                       │                 │
│  ┌───────────────────────┐             ┌──────────────▼──────────────┐  │
│  │ ROOM SQLITE DATABASE  │ ◄─────────► │  ON-DEVICE PROCESSING       │  │
│  │ (/data/data/zenvora/) │             │  ML Kit OCR · PdfBox · Coil │  │
│  └───────────────────────┘             └─────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────────────┘
                                   │
                           [BLOCK ALL EGRESS]
                                   │
                                   ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                      EXTERNAL CLOUD / NETWORK (UNTRUSTED)               │
│      NO RAW DOCUMENT UPLOADS · NO FIREBASE · NO PAID CLOUD AI APIs      │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## 2. Mandatory Privacy & Security Invariants

### Invariant 1: Zero Sensitive Data Logging
- Under NO circumstance may OCR text, document contents, passwords, tax IDs, passport numbers, or raw file paths be logged to `Logcat` or console outputs.
- In release builds, R8/ProGuard configuration strips all `android.util.Log` and `println` statements automatically:
  ```proguard
  -assumenosideeffects class android.util.Log {
      public static boolean isLoggable(java.lang.String, int);
      public static int v(...);
      public static int d(...);
      public static int i(...);
      public static int w(...);
  }
  ```

### Invariant 2: Least Privilege Permissions
- Use Android Storage Access Framework (SAF) `ACTION_OPEN_DOCUMENT` and the modern Android Photo Picker to read files without requesting broad legacy storage permissions (`READ_EXTERNAL_STORAGE`).
- Camera permission (`android.permission.CAMERA`) is requested **on-demand only** when the user taps "Scan with Camera", accompanied by an educational rationale.

### Invariant 3: Original File Immutability
- Imported user documents are read-only.
- All transformations, compression outputs, and conversions are written to new destination files resolved via `getCollisionSafeName()` (`document_1.pdf`). Original files are never overwritten in-place.

### Invariant 4: Temporary File Sanitization & Cache Hygiene
- In-flight operations create temporary buffers strictly inside `context.cacheDir/temp/` (private app sandbox).
- Every processing engine wraps file streams in `try-finally` blocks to guarantee file descriptor closure and immediate deletion of intermediate uncompressed byte streams.
- On application launch, `CacheManager.cleanStaleCache()` purges any orphaned temporary files older than 6 hours.

### Invariant 5: Secure File Sharing (`FileProvider`)
- Export and sharing of documents to external apps (WhatsApp, Gmail, Drive) is mediated strictly via Android `FileProvider` generating content URIs with transient read grants:
  ```kotlin
  val uri = FileProvider.getUriForFile(context, "com.zenvora.app.fileprovider", outputFile)
  val intent = Intent(Intent.ACTION_SEND).apply {
      type = mimeType
      putExtra(Intent.EXTRA_STREAM, uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
  }
  ```

---

## 3. Threat Model & Mitigations Matrix

| Potential Threat | Severity | Architectural Mitigation |
| :--- | :--- | :--- |
| **PII Leaked in Crash Logs** | **CRITICAL** | Zero logging of document buffers; ProGuard strip; sanitize exception messages. |
| **Silent File Overwrites** | **HIGH** | Mandatory `getCollisionSafeName()` resolution on all file exports. |
| **Directory Traversal Attack** | **HIGH** | Filename normalization strips path traversal tokens (`../`, `..\\`). |
| **Orphaned Sensitive Temp Files** | **MEDIUM** | Mandatory `finally` block deletion + startup cache cleanup sweeper. |
| **Third-Party SDK Snooping** | **HIGH** | Strict dependency audit; zero third-party tracking or cloud upload SDKs in V1. |
| **AGPL License Contamination** | **HIGH** | Banned AGPL libraries (e.g. iText); strictly use Apache 2.0 / MIT dependencies. |
