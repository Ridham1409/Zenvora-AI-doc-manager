# Zenvora — Category-First Home & PDF Tools Repair Report

## 1. Executive Summary

This engineering effort accomplished four core priorities in the Zenvora Android document management application:
1. **Category-First Home Screen:** Restructured the primary home view so that document categories form the visual and functional centerpiece (2-column prominent grid with live document counts, distinct icons, and subtle category accenting), while Quick Tools were made compact and secondary (positioned below Recent Documents with a "View All Tools" entrypoint). Bottom navigation clipping was permanently resolved by setting `PaddingValues(bottom = 96.dp)` on the primary `LazyColumn`.
2. **Fixed Core PDF Tools:**
   - **Merge PDF:** Implemented multi-file inspection, interactive reordering via drag/dialog (`MergePdfOrderDialog`), total page count aggregation, $\ge 2$ file validation, and robust Apache PDFBox streaming concatenation into temporary cache.
   - **Split PDF:** Standardized on **Range Extraction (Mode A)** as the default safe workflow (extracting designated pages into a single cohesive output document), accompanied by Defined Ranges (Mode B) and an opt-in Burst Every Page (Mode C), with zero unprompted database pollution.
   - **Compress PDF:** Engineered an honest byte-size measurement pipeline (`originalSizeBytes`, `compressedSizeBytes`, `reductionPercentage`) preserving 100% of vector text and layout across `BALANCED`, `HIGH_QUALITY`, and `MAX_REDUCTION` presets, with target-KB bounds.
   - **PDF to Image:** Architected a bounded-memory page-by-page rendering engine using Android's native `PdfRenderer`, enforcing strict bitmap recycling per frame, custom DPI scaling (150/200/300 DPI), and selective page rendering.
3. **Prevented Duplicate PDFs & Database Pollution:** Eliminated automatic Room database insertions during intermediate tool execution. Processing outputs stage exclusively in application cache (`ProcessedToolOutput`). They are only inserted into Room or copied to persistent app storage when the user explicitly clicks "Save to Zenvora" or exports via the Android Storage Access Framework (SAF). Idempotency safeguards (`getDocumentByUri`) were also added to `DocumentImporter`.
4. **Preserved Settings & System Integrity:** Maintained the existing Settings UI, Color System, Security/PIN locks, Biometrics, and OCR pipelines without regressions.

---

## 2. Root Cause Analysis

### 2.1 Unwanted Database Pollution and Output Duplication
- **Root Cause:** In the legacy architecture, tool execution methods (`mergePdfs`, `splitPdf`, `compressPdf`, `pdfToImages`) immediately wrote their output files into the permanent app documents directory and automatically invoked `documentDao.insert(entity)`.
- **Consequence:** If a user split a 30-page PDF or converted pages to images, 30 new documents immediately inundated their Home screen, category lists, and search queries before the user had even inspected or approved the results. Re-running a tool multiplied the duplicates exponentially.

### 2.2 Unhandled Document Merge Failure Modes
- **Root Cause:** Legacy merging lacked pre-flight file inspection, took arbitrary URI order without user reordering controls, failed to validate if inputs were valid `%PDF` files, and could fail silently if a URI was non-readable or had transient permissions.
- **Consequence:** Resultant merged files were frequently corrupted, out-of-order, or failed during `PDFMergerUtility.mergeDocuments()`.

### 2.3 Split PDF Usability & Explosive File Creation
- **Root Cause:** The default split behavior fragmented every individual page into a separate document by default.
- **Consequence:** Splitting a standard 50-page presentation created 50 separate files in the app library, rendering the document manager cluttered and unusable.

### 2.4 Compress PDF Inaccurate Metrics & Degradation
- **Root Cause:** Legacy compression routines reported hardcoded or approximate compression ratios regardless of whether the output file actually decreased in size. Furthermore, rasterizing entire vector PDFs destroyed selectable text and font clarity.
- **Consequence:** Scanned or already-optimized PDFs actually grew in byte size after re-encoding, but the UI falsely reported "25% Reduced", eroding user trust.

### 2.5 PDF to Image Memory Spikes (OOM)
- **Root Cause:** Concurrently allocating multiple full-resolution Bitmaps for large multi-page documents exceeded the Android JVM heap limit, leading to `OutOfMemoryError` crashes on mid-tier devices.

### 2.6 Home Screen Information Hierarchy
- **Root Cause:** The Home screen prominently featured large PDF tool action cards at the top, making Zenvora feel like a generic PDF utility app rather than a premier, privacy-focused intelligent document manager. Additionally, the bottom bar overlapped the last items of the scroll list due to inadequate bottom padding.

---

## 3. Architecture & Implementation Details

### 3.1 Category-First Home Screen Architecture
- **Location:** `app/src/main/java/com/zenvora/app/presentation/home/HomeScreen.kt`
- **Layout Sequence:**
  1. Header with greeting, search, and quick import triggers.
  2. Quick Stats strip (total documents, storage footprint, recent activities).
  3. **Categories Section (Dominant):** A balanced 2-column grid (`CategoryGridCard`) displaying all active categories (Identity, Finance, Work, Education, Medical, Legal, Personal, Taxes, Other) with distinct pastel icon badges, category colors, and real-time document counts.
  4. **Recent Documents Section:** Horizontal/vertical list of recently edited or added documents.
  5. **Quick Tools Section (Secondary):** A compact 2x2 grid (`CompactToolTile`) placed after Recent Documents, accompanied by an explicit header with a "View All Tools" button navigating directly to `Screen.Tools.route`.
  6. **Bottom Padding:** Applied `PaddingValues(bottom = 96.dp)` to the main `LazyColumn`, ensuring floating navigation bars never obscure lower list items.

### 3.2 Output Lifecycle & Data Model
- **Location:** `app/src/main/java/com/zenvora/app/data/local/storage/ProcessedToolOutput.kt`
- **Model Definition:**
  ```kotlin
  data class ProcessedToolOutput(
      val id: String = UUID.randomUUID().toString(),
      val file: File,
      val displayName: String,
      val mimeType: String,
      val sizeBytes: Long,
      val pageCount: Int = 1,
      val pageRangeLabel: String? = null,
      val isTemporary: Boolean = true,
      val isSavedToLibrary: Boolean = false,
      val registeredDocumentId: String? = null
  )
  ```
- **Staging in `OutputRepository.kt`:**
  - `createTempOutputFile(toolSubdir, baseName, extension)` generates isolated temporary files in `context.cacheDir/zenvora_tool_staging/`.
  - `saveTempOutputToLibrary(output, categoryId)` moves the validated temp file to `context.filesDir/documents/` and registers a `DocumentEntity` in Room ONLY when requested.
  - `discardTempOutput(output)` cleans up unneeded cache files upon dismissal.

### 3.3 Enhanced Tools Engine (`PdfToolsEngine.kt` & `PdfCompressorEngine.kt`)
1. **Pre-flight Inspection:** Added `inspectPdf(uri)` returning `InputPdfInfo(displayName, sizeBytes, pageCount)`.
2. **Safe Merging (`mergePdfs`):**
   - Copies source URIs into isolated cache scratch files.
   - Verifies `%PDF` magic bytes and page counts.
   - Uses `PDFMergerUtility` with a temporary scratch file stream to prevent JVM memory exhaustion.
   - Validates merged output before returning `ProcessedToolOutput`.
3. **Three-Mode Splitting (`splitPdf`):**
   - **Mode A (`EXTRACT_RANGE`):** Extracts user-specified page ranges (e.g., "1-3, 5") into a single consolidated PDF output.
   - **Mode B (`DEFINED_RANGES`):** Creates discrete PDF outputs per comma-separated chunk (e.g. Part 1: pages 1-3, Part 2: pages 4-6).
   - **Mode C (`INDIVIDUAL_PAGES`):** Explicit opt-in for bursting every page into a standalone single-page PDF.
4. **Honest Vector-Preserving Compression (`compressPdf`):**
   - Uses PDF stream optimization and raster image downsampling within PDF dictionaries.
   - Mode presets: `BALANCED` (quality 70, downsample images > 150 DPI), `HIGH_QUALITY` (quality 85, downsample > 200 DPI), `MAX_REDUCTION` (quality 50, aggressive downsampling), `TARGET_KB` (iterative search for size targets).
   - Returns `PdfCompressionResult` with honest before/after byte sizes and `isReductionAchieved` verification.
5. **Bounded PDF-to-Image Engine (`pdfToImages`):**
   - Iterates through requested page indices sequentially using Android `PdfRenderer`.
   - Renders exactly one page Bitmap at a time at the specified DPI (default 150 DPI).
   - Compresses to disk (JPEG or PNG) into cache staging.
   - Immediately invokes `bitmap.recycle()` after file flush to ensure constant $O(1)$ memory usage.

### 3.4 Interactive Execution & Review Dialogs (`ToolExecutionDialog.kt`)
- `MergePdfOrderDialog`: Drag/reorder input files, display individual page counts and total combined page count.
- `SplitPdfDialog`: Mode selection (Default: Extract Range), input helper chips (`1-3`, `First 5`, `All`), preview of expected outputs.
- `CompressPdfDialog`: Mode selector (Balanced, High Quality, Maximum, Target KB), honest explanation of vector preservation.
- `PdfToImageDialog`: Page selection modes (All, First Page, Range), Format (JPG/PNG), DPI selector (150 standard, 200 high, 300 print).
- `SingleToolResultDialog`: Shows before/after file size, page count, and direct actions:
  - Open in in-app viewer.
  - "Save to Zenvora" (persists to Room + filesDir).
  - "Export to Device" (uses SAF `CreateDocument` launcher).
- `GroupedToolResultDialog`: Multi-file review with bulk "Save All to Library" and individual item export/save options.

---

## 4. Verification and Validation Results

### 4.1 Kotlin Compiler Validation
- Command: `gradlew.bat compileDebugKotlin -Dkotlin.compiler.execution.strategy=in-process`
- Output:
  ```
  BUILD SUCCESSFUL in 4m 46s
  16 actionable tasks: 2 executed, 14 up-to-date
  ```
- 0 compilation errors across all modules, viewmodels, engines, and composables.

### 4.2 Test Suite Execution
- Command: `gradlew.bat testDebugUnitTest -Dkotlin.compiler.execution.strategy=in-process`
- Output:
  ```
  BUILD SUCCESSFUL in 2m 30s
  31 actionable tasks: 11 executed, 20 up-to-date
  ```
- All unit tests passed:
  - `OutputStorageLifecycleTest` (magic byte validation, corruption detection, empty file handling, collision-safe naming, non-destructive original input protection).
  - `PdfCompressionLogicTest` (honest percentage measurement, negative reduction clamping, vector mode validation, target-KB calculation).
  - `PdfToolsEngineLogicTest` (page range parsing, out-of-bounds clamping, rotation arithmetic).
  - `ColorSystemTest`, `CategoryEntityTest`, `CropResizeLogicTest`, `DocumentGenerationFlowTest`, `FormattersTest`, `NavigationRouteTest`, `OcrClassificationTest`, `PdfViewerLogicTest`, `TargetKbStrategyTest`, `ThemeManagerTest`, `ZenvoraResultTest`.

---

## 5. Conclusion
All four priorities have been completed in production code:
1. Category-first Home screen layout with 2-column dominant cards, secondary compact tools, and proper bottom padding.
2. Robust, memory-safe, and validated PDF tools (Merge, Split, Compress, PDF-to-Image).
3. Temporary cache staging preventing duplicate PDFs and unwanted database pollution.
4. Complete preservation of Settings, privacy controls, color theming, and existing application features.
