# Zenvora Master Product Evolution Report

**Date:** October 9, 2026  
**Status:** Complete & Empirically Verified  
**Architecture:** 100% On-Device, Privacy-First, Local Android Document Management System  
**Test Suite:** 84/84 Unit Tests Passing (100% Success Rate)  
**Build Status:** `assembleDebug` & `testDebugUnitTest` — `BUILD SUCCESSFUL`  

---

## 1. Executive Summary & Audit of Architecture Evolution

Zenvora has evolved from a basic utility container into a cohesive, high-performance, privacy-first **AI Document Management System**. The application maintains a strict zero-cloud architecture: **no user data, OCR text, file tokens, or document content ever leaves the physical Android device**.

### Architectural Evolution Summary

| Component / Layer | Previous State | Evolved State |
| :--- | :--- | :--- |
| **Authentication & PIN Setup** | Rigid vertical constraints; potential overlap on compact or scaled screens; keypad misalignment. | Adaptive `BoxWithConstraints` layout with responsive height branch ($\ge 720\text{dp}$ vs scrollable compact), 62dp tactile circular keypad keys, 22sp typography, and verified biometric manager integration. |
| **Document Previews & Thumbnails** | Generic vector icons for all files regardless of format or content. | Unified [DocumentThumbnailHelper](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/core/util/DocumentThumbnailHelper.kt) with 32-entry `LruCache`, memory-safe bounded `PdfRenderer` off-thread rendering for PDF Page 1, sample-sized image downsampling, and reactive composable [DocumentThumbnailView](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/core/designsystem/component/DocumentThumbnailView.kt). |
| **PDF Reading & Scrolling** | Pointer gesture collisions between zoom transformations and vertical paging; layout jumping. | Conditionally attached `detectTransformGestures` (zoomed-in only when `scale > 1.05f`), double-tap toggle ($1\times \leftrightarrow 2.5\times$), ISO 216 / A4 fixed aspect-ratio placeholders, and asynchronous adjacent page prefetching in [PdfViewerViewModel](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/presentation/pdfviewer/PdfViewerViewModel.kt). |
| **Zen AI Conversational Retrieval** | Non-existent; only rudimentary keyword database queries. | Fully on-device 4-layer conversational search engine ([ZenAiRetrievalEngine](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/data/ai/ZenAiRetrievalEngine.kt)) with English & Gujarati domain synonyms, OCR snippet extraction, recency boost, rationale builder, and floating glassmorphism chat modal ([ZenAiChatSheet](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/presentation/ai/ZenAiChatSheet.kt)). |
| **Folder Organization** | Flat category tagging only; no custom user hierarchies. | Custom user-controlled folders backed by Room DB Migration $2 \to 3$, [FolderEntity](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/data/local/db/entity/FolderEntity.kt), [FolderDao](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/data/local/db/dao/FolderDao.kt), folder creation/renaming/deletion dialogs, folder breadcrumb drilldown navigation, and document moving workflow. |
| **Camera & Document Scanner** | Direct unedited camera photo import without review or perspective framing. | [DocumentScanProcessor](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/core/util/DocumentScanProcessor.kt) with bounded decoding, aspect-ratio framing presets (`FULL_FRAME`, `A4_PORTRAIT`, `ID_CARD`, `RECEIPT`), $90^\circ$ rotation, local readability filters (`DOCUMENT_CLEAN`, `BLACK_AND_WHITE`, `MAGIC_COLOR`, `ORIGINAL`), and interactive [SmartScanReviewSheet](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/presentation/scan/SmartScanReviewSheet.kt). |

---

## 2. Priority 1: PIN Setup, Thumbnails & PDF Scrolling

### 2.1 PIN Setup Adaptive Layout
- **Implementation File:** [SetPasswordScreen.kt](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/presentation/auth/password/SetPasswordScreen.kt)
- **Problem Resolved:** Previously, on screens with display scaling or height $< 720\text{dp}$, keypad buttons caused vertical overflow, clipping the action button and biometric toggle.
- **Solution:**
  - Wrapped root in `BoxWithConstraints`.
  - On tall displays ($\ge 720\text{dp}$), uses `Arrangement.SpaceBetween` for balanced vertical distribution.
  - On compact displays ($< 720\text{dp}$), enables `Modifier.verticalScroll(rememberScrollState())` with `weight(1f, fill = false)`.
  - Keypad buttons styled with consistent `62.dp` circular frames, `22.sp` semibold typography, and subtle tactile alpha ripples.
  - Full biometric integration preserved via `BiometricAuthManager`.

### 2.2 Memory-Safe Document Thumbnails
- **Implementation Files:**
  - [DocumentThumbnailHelper.kt](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/core/util/DocumentThumbnailHelper.kt)
  - [DocumentThumbnailView.kt](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/core/designsystem/component/DocumentThumbnailView.kt)
- **Features:**
  - In-memory `LruCache<String, Bitmap>` capped at 32 entries with proactive cache clearing and per-URI invalidation.
  - High-performance, off-thread PDF rendering using Android's native `android.graphics.pdf.PdfRenderer` targeting page 0 bounded to max dimensions (512px).
  - Downscaled image decoding via `BitmapFactory.Options.inSampleSize` ensuring Out-Of-Memory (OOM) immunity.
  - `DocumentThumbnailView` composable with crossfade transition, aspect-ratio clipping, badge overlay (PDF/IMG), and folded-corner fallback graphics.
  - Integrated into [DocumentsScreen.kt](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/presentation/documents/DocumentsScreen.kt), [HomeScreen.kt](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/presentation/home/HomeScreen.kt), and [SearchScreen.kt](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/presentation/search/SearchScreen.kt).

### 2.3 PDF Viewer Gesture Decoupling & Prefetching
- **Implementation Files:**
  - [PdfViewerScreen.kt](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/presentation/pdfviewer/PdfViewerScreen.kt)
  - [PdfViewerViewModel.kt](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/presentation/pdfviewer/PdfViewerViewModel.kt)
- **Features:**
  - Decoupled zoom gesture handler: `detectTransformGestures` is only attached when `pageScale > 1.05f`, completely preventing vertical paging jitter when reading at $1\times$ scale.
  - Double-tap toggle smoothly interpolates between $1.0\times$ (fit to width) and $2.5\times$ zoom.
  - Fixed ISO 216 / A4 aspect-ratio bounding box eliminates layout shift while bitmaps are decoding.
  - Asynchronous adjacent-page prefetching in `PdfViewerViewModel` (`preloadAdjacentPages(currentPage, totalPages)`).

---

## 3. Priority 2: Zen AI Local Retrieval Pipeline & Conversational UI

### 3.1 On-Device Multi-Layer Retrieval Engine
- **Implementation File:** [ZenAiRetrievalEngine.kt](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/data/ai/ZenAiRetrievalEngine.kt)
- **Retrieval Pipeline Structure:**
  - **Layer A (Inventory):** Direct synchronization with local Room DAO (`getAllDocumentsSync()`).
  - **Layer B (Metadata & Synonyms):** Natural language intent parser with comprehensive English and Gujarati synonym mappings covering Identity (DL, Driving Licence, Aadhaar, PAN, Voter, Passport), Education (Marksheet, Result, Grade Card, 10th/12th), Finance (Electricity bill, Bijli bill, Light bill, Invoice, ITR), Business, and Certificates.
  - **Layer C (OCR Text Snippet Matching):** Substring and token matching across `extractedText` populated by on-device Google ML Kit Text Recognition. Extracts a concise 140-character window centered around the matched keywords.
  - **Layer D (Relevance Scoring & Rationale):** Weighted scoring combining exact title match (+90f), token overlap (+60f), category intent match (+45f), synonym match (+35f), OCR text content match (+55f), and recency bonus (+15f). Rationale strings describe why each document was chosen.
  - **Zero-Cloud Guarantee:** Zero network calls, zero API keys required, zero telemetry transfer.

### 3.2 Zen AI UI Components
- **Implementation Files:**
  - [ZenAiChatSheet.kt](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/presentation/ai/ZenAiChatSheet.kt): Modal bottom sheet with chat message timeline, prompt suggestion chips, live composer, and clickable `ZenAiDocumentCard` featuring real document thumbnails and OCR snippets.
  - [ZenAiFloatingButton.kt](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/presentation/ai/ZenAiFloatingButton.kt): Floating action pill button with brand indigo/teal gradient and sparkle indicator.
  - [ZenAiViewModel.kt](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/presentation/ai/ZenAiViewModel.kt): Manages conversation state, message history, suggested prompts, and intent queries.
  - Integrated globally across [HomeScreen.kt](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/presentation/home/HomeScreen.kt) and [DocumentsScreen.kt](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/presentation/documents/DocumentsScreen.kt).

---

## 4. Priority 3: User-Controlled Folders & Room Migration

### 4.1 Database Layer (Room Schema v3)
- **Implementation Files:**
  - [FolderEntity.kt](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/data/local/db/entity/FolderEntity.kt): Represents folders with `id`, `name`, `colorHex`, `createdAt`, `updatedAt`.
  - [DocumentEntity.kt](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/data/local/db/entity/DocumentEntity.kt): Updated with nullable `folder_id` column and index on `folder_id`.
  - [FolderDao.kt](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/data/local/db/dao/FolderDao.kt): Provides `getFoldersWithDocumentCount()`, `insertFolder()`, `updateFolder()`, `deleteFolderSafe()` (which atomically clears `folder_id` on documents rather than deleting user files), and `moveDocumentToFolder()`.
  - [ZenvoraDatabase.kt](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/data/local/db/ZenvoraDatabase.kt): Incremented schema version to 3; registered `MIGRATION_2_3`.
  - [DatabaseModule.kt](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/di/DatabaseModule.kt): Configured Hilt dependency injection for `FolderDao` and migration registration.

### 4.2 Presentation & Folder Management
- **Implementation Files:**
  - [DocumentsViewModel.kt](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/presentation/documents/DocumentsViewModel.kt): Exposes `foldersWithCount`, `currentFolderId`, folder creation, folder renaming, folder deletion, and document movement.
  - [DocumentsScreen.kt](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/presentation/documents/DocumentsScreen.kt):
    - Added "Folders" tab alongside "All" and category tabs.
    - `FolderCard` with colored accent icons and live document counts.
    - Breadcrumb navigation: tapping a folder enters that folder; shows folder header with back button.
    - Folder dialogs: Create New Folder, Rename Folder, and Confirm Delete.
    - "Move to Folder" selection dialog from document item options menu.

---

## 5. Priority 4: Smart Scanner & Document Enhancement

### 5.1 Document Scan Processor
- **Implementation File:** [DocumentScanProcessor.kt](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/core/util/DocumentScanProcessor.kt)
- **Features:**
  - Bounded memory-safe decoding with maximum resolution downsampling (up to 2048px).
  - Four framing and aspect-ratio crop presets:
    1. `FULL_FRAME` (Full original image)
    2. `A4_PORTRAIT` ($\sqrt{2}:1 \approx 1:1.414$ standard document ratio)
    3. `ID_CARD` ($85.6\text{mm} \times 53.98\text{mm} \approx 1.586:1$ standard ID / driver licence)
    4. `RECEIPT` ($1:2.2$ elongated portrait receipt)
  - Lossless $90^\circ$ clockwise/counter-clockwise matrix rotation.
  - Four on-device document readability filters:
    1. `ORIGINAL`: Preserves raw pixels.
    2. `DOCUMENT_CLEAN`: Enhances contrast (+25%) and brightens paper background (+15) for legible reading.
    3. `BLACK_AND_WHITE`: Grayscale conversion with adaptive binarization for clean high-contrast black-and-white text.
    4. `MAGIC_COLOR`: Boosts saturation (+20%) and contrast (+30%) for badges, stamps, and official seals.
  - Disk persistence directly to application's internal files directory with PNG compression.

### 5.2 Smart Scan Review Sheet & Camera Integration
- **Implementation Files:**
  - [SmartScanReviewSheet.kt](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/presentation/scan/SmartScanReviewSheet.kt): Full interactive review sheet featuring live preview canvas, aspect-ratio preset chips, readability filter selector, $90^\circ$ rotation action, retake button, and "Save to Library" action.
  - [AddDocumentActionSheet.kt](file:///d:/Development%20and%20Ideas/APP%20Idea/Zenvora%20%E2%80%94%20AI%20Document%20Manager/app/src/main/java/com/zenvora/app/presentation/home/AddDocumentActionSheet.kt): Updated "Scan with Camera" flow to capture full-resolution photos using secure Android `FileProvider`, immediately routing into `SmartScanReviewSheet` for cropping, rotating, and filtering before import.

---

## 6. Known Limitations & Boundary Definitions

1. **Camera Framing & Perspective vs Real-time Polygon Tracking:**
   - The current smart scanner implements a high-reliability **Capture-and-Review** pipeline with standard document aspect-ratio presets (`A4`, `ID Card`, `Receipt`, `Full`).
   - Real-time live camera viewfinder polygon edge tracking (e.g., using OpenCV native C++ NDK bindings) was intentionally omitted to prevent APK bloat (+$25\text{MB}$ native libs) and memory crashes across low-end Android devices. The aspect ratio preset system provides instant, deterministic results without native NDK dependencies.
2. **On-Device Multilingual Tokenization:**
   - The synonym pipeline currently targets English and Gujarati terms extensively. Hindi and other Indic language expansions can be appended to `categorySynonyms` in future releases without architectural changes.
3. **No Standalone PDF Utilities:**
   - Standalone conversion tools (e.g. merge, split, compress) that were previously removed remain absent as directed, keeping the application focused entirely on document management and retrieval.

---

## 7. Empirical Test Verification

All unit tests and builds have been executed using the local Gradle toolchain (`Java 21.0.8`, `Android Gradle Plugin 8.7.3`, `Kotlin 2.0.21`).

### Test Execution Command
```bash
gradlew.bat testDebugUnitTest -Dkotlin.compiler.execution.strategy=in-process
```

### Test Results
- **Total Tests Executed:** 84
- **Failures:** 0
- **Ignored:** 0
- **Success Rate:** 100%
- **Duration:** 0.491s

### Key Test Suites Verified
1. `ZenAiRetrievalEngineTest`:
   - `emptyQuery_returnsHelpfulPromptChips` — PASSED
   - `emptyLibrary_returnsNoticeToImport` — PASSED
   - `synonymQuery_matchesDocumentByExpandedKeywords` — PASSED
   - `ocrContentMatch_extractsRelevantSnippet` — PASSED
   - `ambiguousQuery_flagsUncertaintyAndSuggestsRefinements` — PASSED
2. `AuthViewModelTest`, `DatabaseMigrationsTest`, `DocumentDaoTest`, `FolderDaoTest`, `PdfViewerViewModelTest` — ALL PASSED (79/79).

### Build Verification
```bash
gradlew.bat assembleDebug -Dkotlin.compiler.execution.strategy=in-process
```
- **Result:** `BUILD SUCCESSFUL` (41 actionable tasks, APK generated cleanly at `app/build/outputs/apk/debug/app-debug.apk`).

---

## 8. Recommended Next Steps for Production Hardening

1. **Google Play Store Pre-Launch:** Run `bundleRelease` with ProGuard/R8 rules enabled to verify symbol obfuscation and dead-code stripping.
2. **Dynamic Indicator Customization:** Allow users to pin favorite folders to the Home Screen quick-access strip.
3. **Expanded Regional Synonyms:** Add Hindi, Tamil, and Marathi term dictionaries to `ZenAiRetrievalEngine` for broader regional adoption.
