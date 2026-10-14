# Zenvora — Tools Engine & PDF Viewer Rebuild Report

**Date:** October 9, 2026  
**System:** Zenvora Android App (Kotlin + Jetpack Compose + Room + PdfBox-Android + PdfRenderer)  
**Status:** COMPLETE & VERIFIED  

---

## 1. Executive Summary & Root Cause Analysis

### 1.1 Root Causes of Previous PDF Viewer Failures
1. **Content URI Permission Expiration & Unseekable Streams:**
   - *Previous state:* `PdfRenderer` natively requires a seekable `ParcelFileDescriptor`. When opening files chosen from external SAF pickers or other applications, passing a direct `content://` URI caused immediate `SecurityException` or `IOException` when the temporary grant expired or when the provider stream was non-seekable.
   - *Root cause:* `PdfRenderer(ParcelFileDescriptor.open(file, ...))` cannot directly consume stream-based SAF providers without copying to local disk.
   - *Fix:* Implemented streaming import directly into app-private cache storage (`cacheDir/pdf_renders/`) using an 8KB buffer before opening the renderer.

2. **Unhandled Encrypted & Password-Protected PDFs:**
   - *Previous state:* Native `PdfRenderer` immediately crashes with `SecurityException` when attempting to open password-protected or AES-encrypted PDFs. The app showed a generic failure or crashed.
   - *Fix:* Integrated PdfBox-Android (`PDDocument.load`) pre-flight encryption check. If the PDF is encrypted, the viewer immediately prompts the user with a dedicated Password Prompt Dialog. Upon receiving the password, the PDF is decrypted in-memory, written to a private temporary file, and rendered seamlessly with native 60fps hardware acceleration via `PdfRenderer`.

3. **Memory Leaks and Unbounded Bitmap Rendering:**
   - *Previous state:* Pages were rendered without bounds, and bitmaps accumulated in memory, causing OutOfMemory (OOM) exceptions on large documents.
   - *Fix:* Added bounded LRU cache (`LruCache<String, Bitmap>(8)`) limited to 8 active pages. Enforced strict mutex concurrency (`Mutex.withLock`) ensuring only a single native `PdfRenderer.Page` is open at any instance.

---

## 2. Storage Lifecycle & Privacy Architecture

In accordance with strict zero-leakage and zero-cloud governance, storage responsibilities are cleanly bifurcated:

```
┌────────────────────────────────────────────────────────────────────────┐
│                      STORAGE LIFECYCLE SEPARATION                      │
├─────────────────────────┬──────────────────────────────────────────────┤
│ App-Private Cache       │ Temporary imports & rendered page bitmaps    │
│ (context.cacheDir)      │ Cleared automatically; zero PII persistence  │
├─────────────────────────┼──────────────────────────────────────────────┤
│ App-Private Persistent  │ Processed tool outputs (PDFs, Images)        │
│ (context.filesDir/      │ Collision-safe naming; verified integrity    │
│  outputs/)              │ Registered in Room document library          │
├─────────────────────────┼──────────────────────────────────────────────┤
│ Document Metadata       │ Room SQLite (`documents` table)              │
│ (Room Database)         │ Full URI mapping, sizes, timestamps          │
├─────────────────────────┼──────────────────────────────────────────────┤
│ External User Export    │ Android Storage Access Framework (SAF)       │
│ (Downloads/SD Card)     │ Explicit user action via `CreateDocument`    │
│                         │ Zero automatic public directory pollution    │
└─────────────────────────┴──────────────────────────────────────────────┘
```

### 2.1 File Validation Before Registration
No document is ever registered in the Room database or marked successful in the UI until `OutputRepository.validateOutputFile()` passes:
- **PDF Files:** Verifies file existence, size > 0 bytes, and inspects magic byte header (`%PDF`).
- **Images:** Verifies file existence, size > 0 bytes, and decodes bitmap dimensions (`BitmapFactory.Options.inJustDecodeBounds`) to confirm non-corrupted graphic data.

---

## 3. Architecture & Implemented Engines

### 3.1 Priority 1: In-App PDF Viewer (`PdfViewerScreen.kt` & `PdfViewerViewModel.kt`)
- **Buffered URI Streaming:** Streams incoming documents into `cacheDir/pdf_renders/` using 8KB buffer.
- **Dedicated Password Prompt Dialog:** Seamless unlock for AES-128/256 password-protected PDFs.
- **Smooth Gestures:** 
  - Smooth pinch-to-zoom (1.0x to 4.0x) with pan boundary constraints.
  - Double-tap zoom gesture (instant smooth toggle between 1.0x and 2.5x).
- **Contextual Viewer Action Dock:**
  - Rotate Page (90° increments).
  - Delete Page (with safety check preventing single-page removal).
  - Extract Page (saves individual page as new document).
  - Watermark Document (custom text and opacity).
  - Page Numbering (stamps clean sequential page numbers).
- **Top Bar Actions:** Share document and Export to device via SAF `CreateDocument`.

### 3.2 Priority 2 & 3: Unified Tool Infrastructure (`OutputRepository.kt` & `ToolExecutionDialog.kt`)
- **4-Stage Tool Flow:** Standardized across tools:
  1. *Pick Screen:* SAF Picker / In-app document selector.
  2. *Options Screen / Parameter Dialog:* Watermark text, rotation angle, page ranges, target KB, quality.
  3. *Processing Progress:* Modal progress dialog with operation description.
  4. *Result Screen / Dialog:* Displays operation performed, output filename, verified file size, "Saved to Zenvora" badge, "Open in Zenvora" CTA, "Export to Device" (SAF), and "Share".

### 3.3 Priority 4: Real Crop & Resize Engine (`CropResizeImageEngine.kt` & `CropResizeScreen.kt`)
- **Real Bitmap Manipulation:** Replaced previous placeholder UI with actual bitmap processing engine.
- **Features Supported:**
  - Free crop.
  - Preset aspect ratios: 1:1, 4:3, 3:4, 16:9, Passport (35:45).
  - Dimension presets: US Passport (600x600 px / 2x2 in), Indian Passport (413x531 px / 35x45 mm), HD Document (1080x1440 px), Landscape (1920x1080 px).
  - Aspect Ratio Locking: Dynamically recalculates height when width changes.
  - Orientation: 90° rotation increments and horizontal flipping.
  - Memory-safe decoding with `inSampleSize` downsampling (caps peak decoded image to 2560px longest edge to prevent OOM).
  - Output formats: JPEG (with configurable quality 20-100%) and PNG.
  - Live Before/After preview and instant SAF export.

### 3.4 Priority 5: PDF Compression Engine (`PdfCompressorEngine.kt`)
- **Preserves Selectable Text & Vector Graphics:**
  - Operates exclusively on embedded raster image dictionary objects (`PDImageXObject`) in `PDResources`.
  - Recompresses oversized scanned photos and images with JPEG compression without altering vector text glyphs, font programs, or page coordinate matrices.
  - Page count, page order, and page orientation remain 100% identical.
- **Honest Size Reporting:**
  - Measures true byte size before and after compression.
  - If output size is equal to or larger than input (e.g. for pure vector/text documents where stream rewrite introduces minor overhead), it honestly reports 0% reduction and informs the user rather than claiming false success.
- **Strict Target KB Mode:**
  - For government forms requiring strict limits (e.g. 50KB, 100KB), iterative dual-parameter search compresses page rasters to guarantee compliance.

---

## 4. Automated Verification & Test Results

The following unit test suites were implemented and executed:

| Test Suite | Scope | Result |
| :--- | :--- | :--- |
| `OutputStorageLifecycleTest` | PDF magic byte (`%PDF`), empty file rejection, collision-safe naming, temp file cleanup, original file preservation | **PASSED** |
| `PdfCompressionLogicTest` | Honest reduction percentage, negative reduction clamping, vector mode validation, target KB boundaries | **PASSED** |
| `CropResizeLogicTest` | Aspect ratio calculations (1:1, 4:3, 16:9, 35:45), aspect ratio locking, preset dimensions, rotation cycle | **PASSED** |
| `PdfViewerLogicTest` | Zoom scale clamping (1f..4f), double-tap zoom toggle (1f <-> 2.5f), page bounds navigation, password state transitions | **PASSED** |
| `PdfToolsEngineLogicTest` | Page range parsing ("all", "1-3, 5", bounds coercion), rotation modulo arithmetic | **PASSED** |
| `TargetKbStrategyTest` | Dual-parameter binary search boundaries, quality ceilings | **PASSED** |
| `DocumentGenerationFlowTest` | Derived flag integrity, MIME type resolution, Room entity mapping | **PASSED** |

---

## 5. Known Limitations & Technical Governance

1. **Complex Vector-Only PDFs:**
   - PDFs containing purely vector lines and glyphs without raster images cannot be compressed further without rasterization. In Balanced mode, the engine reports this honestly.
2. **Proprietary Adobe LiveCycle / XFA Forms:**
   - Dynamic XML Forms Architecture (XFA) PDFs require specialized Adobe proprietary rendering engines not supported by open-source Android libraries. Standard static PDF forms and regular documents work without restriction.
3. **Hardware Acceleration:**
   - PDF rendering utilizes Android's native hardware-accelerated Skia pipeline via `PdfRenderer`. Bounded caching is enforced to guarantee 60fps smoothness and prevent jank.
