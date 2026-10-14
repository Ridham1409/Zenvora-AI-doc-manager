# Zenvora — Core System Activation Plan
**Production-Grade Local Processing Engine + In-App PDF Engine + Biometric Security**

**Date:** 2026-10-08  
**Status:** APPROVED FOR IMPLEMENTATION  
**Target Platform:** Android (Kotlin, Jetpack Compose, Room, Hilt, Native APIs, pdfbox-android, ML Kit OCR)  
**Security Standard:** 100% On-Device, Zero Cloud Dependencies, Zero External APIs  

---

## 1. Executive Summary & Audit Findings

Zenvora has a clean, validated MVI/MVVM architecture with Jetpack Compose UI tokens, Room SQLite persistence, and foundational storage managers. This plan outlines the direct activation of **all 20 functional tools**, **in-app PDF viewing and editing**, **on-device OCR document intelligence**, and **hardware-backed biometric authentication**.

### Architecture Audit Summary

| Component | Current State | Target State |
| :--- | :--- | :--- |
| **Room Database** | `ZenvoraDatabase` (version 1) with `DocumentEntity`, `CategoryEntity`, `DocumentFtsEntity`. | Fully utilized for registering all 20 tool outputs as collision-safe derived documents. |
| **Storage Lifecycle** | `FileStorageManager` with `tempDir`, `thumbnailDir`, `derivedDir` (Documents/Zenvora). | Standardized output pipeline with atomic writes, collision safety, and cleanup on failure. |
| **Sharing & Viewing** | `DocumentShareManager` with `FileProvider` `content://` URIs and fallback handling. | Retained and wired to all tool completion dialogs and in-app viewer. |
| **PDF Tools Engine** | Image-to-PDF implemented; other tools stubbed with picker toast. | Dedicated `PdfToolsEngine` powered by native `PdfRenderer`, `PdfDocument`, and `pdfbox-android` for all 20 operations. |
| **Target KB Compressor** | Image binary search compressor implemented; PDF target KB missing. | Universal `TargetKbCompressor` for both images and PDF documents with exact KB presets (20, 50, 100, 200, 500 KB, Custom). |
| **OCR & Classification** | Rule-based filename heuristics in `DocumentImporter`. | Google ML Kit On-Device Text Recognition + deterministic keyword scoring + smart name generation. |
| **PDF Viewer** | Basic vertical scroll with `PdfRenderer` and 8-page LRU cache. | Full interactive viewer with pinch-to-zoom, pan, page counter, thumbnail strip, and in-viewer page editing (rotate, delete, reorder, extract, watermark, sign). |
| **Biometrics & App Lock** | PIN keypad in `UnlockScreen` with lockout; Biometric stubbed as Toast. | Real `androidx.biometric.BiometricPrompt` with `BiometricManager` capability checks, fallback PIN, and cold/warm start protection. |

---

## 2. Tool Inventory & Strict Input Specifications

Every tool enforces strict input filtering and generates a verified, Room-registered output file with internal viewer and share triggers.

| # | Tool Name | Strict Input | Engine Mechanism | Output Format |
| :---: | :--- | :--- | :--- | :--- |
| **1** | **Merge PDF** | $\ge 2$ PDFs | `pdfbox-android` `PDFMergerUtility` | Single Combined PDF |
| **2** | **Split PDF** | 1 PDF | `pdfbox-android` `Splitter` or page extraction | Multiple / Range PDF |
| **3** | **Compress PDF** | 1 PDF | Raster downsample / image recompression in PDF | Reduced Size PDF |
| **4** | **Rotate PDF** | 1 PDF + angles | `pdfbox-android` `PDPage.setRotation()` | Rotated PDF |
| **5** | **Remove PDF Pages** | 1 PDF + page indices | `pdfbox-android` `PDDocument.removePage()` | Modified PDF |
| **6** | **Reorder PDF Pages** | 1 PDF + page order | `pdfbox-android` page tree reconstruction | Reordered PDF |
| **7** | **Extract PDF Pages** | 1 PDF + page selection | `pdfbox-android` new document page import | Extracted PDF |
| **8** | **Add PDF Pages** | 1 PDF + blank/source pages | `pdfbox-android` page insertion | Expanded PDF |
| **9** | **Image → PDF** | $\ge 1$ Images | Native `android.graphics.pdf.PdfDocument` | Standard A4 PDF |
| **10** | **PDF → Image** | 1 PDF | Native `PdfRenderer` 300 DPI bitmap export | JPG / PNG Images / ZIP |
| **11** | **Add Image to PDF** | 1 PDF + 1 Image | `pdfbox-android` `PDImageXObject` / Native Canvas | Modified PDF |
| **12** | **Watermark PDF** | 1 PDF + text/image config | `pdfbox-android` / Native Canvas overlay | Watermarked PDF |
| **13** | **Sign PDF** | 1 PDF + drawn/imported signature | `pdfbox-android` / Native Canvas overlay | Signed PDF |
| **14** | **Protect PDF** | 1 PDF + password | `pdfbox-android` `StandardProtectionPolicy` | Password-Protected PDF |
| **15** | **Unlock PDF** | 1 PDF + password | `pdfbox-android` decryption | Unlocked PDF |
| **16** | **Crop PDF** | 1 PDF + crop margins | `pdfbox-android` `PDPage.setCropBox()` | Cropped PDF |
| **17** | **PDF → Text** | 1 PDF | `pdfbox-android` `PDFTextStripper` | `.txt` Document + Room |
| **18** | **OCR PDF / Image** | 1 PDF / Image | ML Kit On-Device Text Recognition | Searchable text / `.txt` |
| **19** | **Add Page Numbers** | 1 PDF + position/format | `pdfbox-android` font stream overlay | Numbered PDF |
| **20** | **Organize PDF** | 1 PDF + visual page manager | Visual grid reorder + delete + rotate | Reorganized PDF |

---

## 3. Implementation Architecture & Dependencies

### Gradle Dependencies to Add / Link:
1. `com.tom_roush:pdfbox-android:2.0.27.0` (Local PDF manipulation, encryption, text stripping, merger)
2. `androidx.biometric:biometric:1.2.0-alpha05` (Biometric authentication prompt)
3. `com.google.mlkit:text-recognition:16.0.1` (Offline ML Kit OCR)

### Core Components to Implement / Update:

```mermaid
graph TD
    A[UI Layer / Tool Screens] --> B[Tool ViewModels]
    B --> C[PdfToolsEngine]
    B --> D[TargetKbCompressor]
    B --> E[OcrEngine]
    B --> F[BiometricAuthManager]
    C --> G[FileStorageManager]
    D --> G
    E --> G
    C --> H[DocumentDao]
    D --> H
    E --> H
    G --> I[Disk Storage / Documents / Zenvora]
    H --> J[Room SQLite]
```

1. **`PdfToolsEngine` (`com.zenvora.app.core.util.PdfToolsEngine`):**
   - Implements 20 PDF operations locally using native APIs and `pdfbox-android`.
   - Initialized with `PDFBoxResourceLoader.init(context)`.
   - Memory-bounded operations with streaming where appropriate.

2. **`TargetKbCompressor` (`com.zenvora.app.core.util.TargetKbCompressor`):**
   - Exact target-KB compression using dual-parameter binary search (quality $\times$ dimension downscaling).
   - Supports both images and PDF documents (page bitmap downsampling).

3. **`OcrEngine` (`com.zenvora.app.core.util.OcrEngine`):**
   - 100% on-device text recognition with `TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)`.
   - Deterministic keyword scoring across 9 categories (Identity, Education, Finance, Business, Government, Certificate, Receipt, Medical, Other).
   - Confidence calculation: $0.5 \times \text{OCR confidence} + 0.5 \times \text{Keyword match weight}$.

4. **`BiometricAuthManager` (`com.zenvora.app.core.util.BiometricAuthManager`):**
   - Manages `androidx.biometric.BiometricPrompt`.
   - Inspects `BiometricManager.from(context).canAuthenticate(BIOMETRIC_STRONG or DEVICE_CREDENTIAL)`.
   - Handles `BIOMETRIC_SUCCESS`, `BIOMETRIC_ERROR_NO_HARDWARE`, `BIOMETRIC_ERROR_HW_UNAVAILABLE`, `BIOMETRIC_ERROR_NONE_ENROLLED`, `BIOMETRIC_ERROR_LOCKOUT`.

5. **`PdfViewerScreen` & `PdfViewerViewModel` Enhancements:**
   - Interactive bottom sheet / toolbar for in-viewer operations:
     - Remove current / selected page(s)
     - Rotate page 90°
     - Reorder pages
     - Extract pages
     - Add watermark
     - Add signature
   - Generates new collision-safe file, updates Room, and refreshes the viewer.

6. **Tool Screens Integration (`ToolsScreen` & Dedicated Sub-Screens):**
   - Generic Tool Runner or modular dialog for interactive parameter input (e.g., password prompt for Protect/Unlock, text prompt for Watermark, range prompt for Split, rotation selector for Rotate).
   - Unified Result Sheet showing Original Size $\rightarrow$ Output Size $\rightarrow$ "Open in Viewer" + "Share".

---

## 4. Testing & Validation Strategy

1. **Unit Testing:**
   - Pure Kotlin test cases for compression math, category heuristics, collision-safe filename generation, and Result types.
   - Run via `./gradlew testDebugUnitTest`.
2. **Python Test Fixtures (`tools/validation/`):**
   - Scripts to generate synthetic multi-page test PDFs, images with text, corrupted inputs, and evaluate output validity (page counts, file sizes, text presence).
3. **Physical Device Verification (`93a73912`):**
   - Execute each tool with real files on physical Android hardware.
   - Verify offline execution (Airplane mode active).
   - Test BiometricPrompt and App Lock on real hardware.

---

## 5. Identified Risks & Mitigations

| Risk | Mitigation |
| :--- | :--- |
| **OutOfMemoryError on Large PDFs (50+ pages)** | Never load all page bitmaps in memory simultaneously. Use LRU bounded cache (max 8 pages) and streaming file operations. |
| **PDFBox Native Font Rendering Issues on Android** | Use `PDFBoxResourceLoader.init(context)` in `ZenvoraApplication.onCreate()` to properly load glyph tables. |
| **File Provider URI Permission Loss** | Store permanent files in app-controlled sandbox / `Documents/Zenvora`, use `FileProvider.getUriForFile()` on share, take persistable URI grants on import. |
| **Device without Biometric Hardware** | `BiometricAuthManager` gracefully detects unsupported hardware and falls back to PIN authentication seamlessly. |
