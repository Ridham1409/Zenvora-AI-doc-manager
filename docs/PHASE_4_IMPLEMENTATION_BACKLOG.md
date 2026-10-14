# Zenvora — Phase 4 Implementation Backlog

This document defines the actionable, dependency-ordered engineering backlog for **Phase 4 (Production Implementation)**. Each task is mapped to a specialist agent/skill owner, explicit acceptance criteria, impacted file paths, test requirements, and delivery priority.

---

## Backlog Overview & Phase Ordering

The implementation is structured into 8 sequential execution milestones:

```mermaid
graph TD
    M1["Milestone 1: Project Baseline & Design Tokens"] --> M2["Milestone 2: Database & Storage Engine"]
    M2 --> M3["Milestone 3: Core Engines (OCR, PDF, Image)"]
    M3 --> M4["Milestone 4: Domain Layer & Use Cases"]
    M4 --> M5["Milestone 5: ViewModels & State Management"]
    M5 --> M6["Milestone 6: Compose UI & Navigation"]
    M6 --> M7["Milestone 7: Integration & Tool Workflows"]
    M7 --> M8["Milestone 8: QA, Performance & Release Hardening"]
```

---

## Milestone 1: Project Baseline & Design System Tokens

### TSK-101: Android Project Scaffolding & Gradle Build Configuration
- **Priority:** `P0` (Blocker)
- **Feature:** Infrastructure & Build System
- **Owner:** `android-architect`, `release-engineer`
- **Dependencies:** None
- **Files Affected:**
  - `build.gradle.kts`
  - `settings.gradle.kts`
  - `app/build.gradle.kts`
  - `app/proguard-rules.pro`
- **Description:** Configure the single `:app` module Android project with `compileSdk = 35`, `targetSdk = 34`, `minSdk = 26`, Java 21 LTS toolchain, Dagger Hilt 2.51+, Room 2.6+, Compose BOM 2024.09+, ML Kit Text Recognition, `pdfbox-android` 2.0.27, and Coil 3.x.
- **Acceptance Criteria:**
  - Project builds cleanly via `./gradlew assembleDebug`.
  - ProGuard rules configured to strip `android.util.Log` and `Timber` calls in release builds.
  - No AGPL or GPL dependencies included.
- **Tests Required:** Build verification test, Gradle dependency tree check.

---

### TSK-102: Design Tokens & Material 3 Theme Implementation
- **Priority:** `P0` (Blocker)
- **Feature:** Design System
- **Owner:** `ux-ui-designer`, `android-developer`
- **Dependencies:** `TSK-101`
- **Files Affected:**
  - `app/src/main/java/com/zenvora/app/core/designsystem/theme/Color.kt`
  - `app/src/main/java/com/zenvora/app/core/designsystem/theme/Typography.kt`
  - `app/src/main/java/com/zenvora/app/core/designsystem/theme/Spacing.kt`
  - `app/src/main/java/com/zenvora/app/core/designsystem/theme/Shape.kt`
  - `app/src/main/java/com/zenvora/app/core/designsystem/theme/Elevation.kt`
  - `app/src/main/java/com/zenvora/app/core/designsystem/theme/Theme.kt`
- **Description:** Implement the frozen design system tokens matching `docs/DESIGN_SYSTEM.md` and `docs/UI_ARCHITECTURE.md`. Define light and dark color schemes (Slate Blue primary `#2B4C7E`, Background `#F8FAFC`/`#0F172A`, Surface `#FFFFFF`/`#1E293B`).
- **Acceptance Criteria:**
  - All token classes provide static access and CompositionLocal providers.
  - WCAG AA contrast ratios (>4.5:1 for normal text, >3.0:1 for UI elements) validated for both light and dark themes.
  - Dynamic color support enabled for Android 12+ while falling back to brand tokens.
- **Tests Required:** Token unit test, theme contrast verification test.

---

### TSK-103: Glassmorphic Modifiers & Reusable UI Component Primitives
- **Priority:** `P1`
- **Feature:** UI Primitives
- **Owner:** `ux-ui-designer`, `android-developer`
- **Dependencies:** `TSK-102`
- **Files Affected:**
  - `app/src/main/java/com/zenvora/app/core/designsystem/component/GlassModifier.kt`
  - `app/src/main/java/com/zenvora/app/core/designsystem/component/ZenvoraTopAppBar.kt`
  - `app/src/main/java/com/zenvora/app/core/designsystem/component/ZenvoraButton.kt`
  - `app/src/main/java/com/zenvora/app/core/designsystem/component/ZenvoraCard.kt`
  - `app/src/main/java/com/zenvora/app/core/designsystem/component/ZenvoraSearchBar.kt`
- **Description:** Implement tactile UI components and `Modifier.zenvoraGlass()`. Ensure API >= 31 uses `RenderEffect.createBlurEffect()` while API < 31 gracefully falls back to semi-transparent solid tokens (`Surface.copy(alpha=0.85f)`).
- **Acceptance Criteria:**
  - Pre-API 31 devices execute without `NoSuchMethodError` or crashes.
  - Touch targets meet minimum 48x48dp requirements.
  - Reusable components adhere to token spacing and typography.
- **Tests Required:** Component preview tests, API level compatibility tests.

---

## Milestone 2: Database & Storage Engine

### TSK-201: Room SQLite Database Schema & FTS4 Virtual Table
- **Priority:** `P0` (Blocker)
- **Feature:** Local Persistence
- **Owner:** `local-storage-engineer`, `android-architect`
- **Dependencies:** `TSK-101`
- **Files Affected:**
  - `app/src/main/java/com/zenvora/app/data/local/db/ZenvoraDatabase.kt`
  - `app/src/main/java/com/zenvora/app/data/local/db/entity/DocumentEntity.kt`
  - `app/src/main/java/com/zenvora/app/data/local/db/entity/CategoryEntity.kt`
  - `app/src/main/java/com/zenvora/app/data/local/db/entity/DocumentFtsEntity.kt`
  - `app/src/main/java/com/zenvora/app/data/local/db/converter/DateTypeConverters.kt`
- **Description:** Implement the frozen Room database schema with UUID primary keys, foreign key constraints (`category_id` referencing `categories`), composite indexes on `(is_favorite, updated_at)` and `(category_id, updated_at)`, and an FTS4 virtual table for full-text search. Pre-seed 9 default categories.
- **Acceptance Criteria:**
  - Room DB initializes version 1 with schema export enabled.
  - Pre-populated callback inserts 9 default categories on initial database creation.
  - Database operations are strictly forbidden on the main thread.
- **Tests Required:** Room in-memory database unit tests, schema migration test foundation.

---

### TSK-202: Room DAOs Implementation
- **Priority:** `P0`
- **Feature:** Local Persistence
- **Owner:** `local-storage-engineer`
- **Dependencies:** `TSK-201`
- **Files Affected:**
  - `app/src/main/java/com/zenvora/app/data/local/db/dao/DocumentDao.kt`
  - `app/src/main/java/com/zenvora/app/data/local/db/dao/CategoryDao.kt`
  - `app/src/main/java/com/zenvora/app/data/local/db/dao/SearchDao.kt`
- **Description:** Implement reactive Room DAOs returning `Flow<List<DocumentEntity>>` and suspend functions for CRUD, favorite toggling, soft deletion, and FTS full-text matching queries.
- **Acceptance Criteria:**
  - DAOs support reactive pagination / streaming queries.
  - FTS query handles prefix matching (`query*`) and sanitizes special characters.
- **Tests Required:** `DocumentDaoTest`, `CategoryDaoTest`, `SearchDaoTest` covering all SQL queries.

---

### TSK-203: 4-Tier File Storage Manager & SAF Persistable URI Handler
- **Priority:** `P0` (Blocker)
- **Feature:** File System & SAF
- **Owner:** `local-storage-engineer`, `privacy-security-reviewer`
- **Dependencies:** `TSK-101`
- **Files Affected:**
  - `app/src/main/java/com/zenvora/app/data/local/storage/FileStorageManager.kt`
  - `app/src/main/java/com/zenvora/app/data/local/storage/SafUriHandler.kt`
- **Description:** Implement file storage boundaries for 4 tiers: Original SAF persistence with `takePersistableUriPermission`, Derived exports in `Documents/Zenvora/` via MediaStore/SAF, Temporary cache in `cacheDir/temp/`, and Thumbnail cache in `cacheDir/thumbnails/`. Implement `getCollisionSafeName()` to prevent file overwrites.
- **Acceptance Criteria:**
  - Original source files are never mutated or overwritten.
  - Exported filenames automatically append `(1)`, `(2)` on naming conflicts.
  - Temp directory is purged on startup and after tool job execution.
- **Tests Required:** `FileStorageManagerTest` validating collision safety, path isolation, and temp cleanup.

---

## Milestone 3: Core Engines (OCR, PDF, Image)

### TSK-301: Google ML Kit On-Device OCR Engine
- **Priority:** `P0`
- **Feature:** Document Intelligence
- **Owner:** `ocr-document-ai`, `android-architect`
- **Dependencies:** `TSK-101`
- **Files Affected:**
  - `app/src/main/java/com/zenvora/app/domain/engine/OcrEngine.kt`
  - `app/src/main/java/com/zenvora/app/data/engine/ocr/MlKitOcrEngine.kt`
- **Description:** Implement `OcrEngine` interface using Google ML Kit Text Recognition (On-Device). Support bitmap input and single-page rendering. Extract full text, line bounds, and confidence score. Ensure execution is strictly bound to `Dispatchers.Default`.
- **Acceptance Criteria:**
  - Zero cloud network calls made during OCR.
  - Handles rotated images and low-light scans gracefully.
  - Returns `ZenvoraResult.Error(OcrFailed)` on unreadable scans without crashing.
- **Tests Required:** `MlKitOcrEngineTest` with fixture images.

---

### TSK-302: Hybrid PDF Engine (Native Renderer + `pdfbox-android`)
- **Priority:** `P0`
- **Feature:** PDF Operations
- **Owner:** `pdf-engineer`, `performance-engineer`
- **Dependencies:** `TSK-101`, `TSK-203`
- **Files Affected:**
  - `app/src/main/java/com/zenvora/app/domain/engine/PdfEngine.kt`
  - `app/src/main/java/com/zenvora/app/data/engine/pdf/HybridPdfEngine.kt`
  - `app/src/main/java/com/zenvora/app/data/engine/pdf/PdfThumbnailGenerator.kt`
- **Description:** Implement `PdfEngine` wrapping native Android `PdfRenderer` / `PdfDocument` for fast Image↔PDF conversion and streaming page rendering, and `pdfbox-android` for Merge, Split, Rotate, and Reorder operations.
- **Acceptance Criteria:**
  - Multi-page PDF rendering maintains peak heap allocation < 35 MB.
  - PDF Merge preserves vector text and original page dimensions.
  - Corrupt or password-protected PDFs return typed `CorruptPdf` / `PasswordProtectedPdf` errors.
- **Tests Required:** `HybridPdfEngineTest` for merge (2 to 5 files), split, rotate (90/180/270 deg), and Image-to-PDF.

---

### TSK-303: Image Processing & Dual-Parameter Target-KB Compression Engine
- **Priority:** `P0`
- **Feature:** Image Utilities
- **Owner:** `image-processing-engineer`, `performance-engineer`
- **Dependencies:** `TSK-101`, `TSK-203`
- **Files Affected:**
  - `app/src/main/java/com/zenvora/app/domain/engine/ImageEngine.kt`
  - `app/src/main/java/com/zenvora/app/data/engine/image/AndroidImageEngine.kt`
  - `app/src/main/java/com/zenvora/app/data/engine/image/TargetKbCompressor.kt`
- **Description:** Implement `ImageEngine` supporting bitmap resizing, format conversion (PNG/JPEG/WEBP), EXIF rotation normalization, and the dual-parameter binary search compression algorithm (quality 10-95%, dimension downscaling 50-100%).
- **Acceptance Criteria:**
  - Output files strictly satisfy target-KB limits within +0% / -5% tolerance.
  - Memory-safe decoding using `BitmapFactory.Options.inSampleSize` prevents OOM on 50MP images.
  - Processing duration < 300 ms for standard 12MP photos.
- **Tests Required:** `TargetKbCompressorTest` for 20KB, 50KB, 100KB, 200KB, 500KB targets across diverse test images.

---

### TSK-304: On-Device Document Classifier & Heuristics Engine
- **Priority:** `P1`
- **Feature:** Document Intelligence
- **Owner:** `ocr-document-ai`, `product-planner`
- **Dependencies:** `TSK-301`
- **Files Affected:**
  - `app/src/main/java/com/zenvora/app/domain/engine/ClassifierEngine.kt`
  - `app/src/main/java/com/zenvora/app/data/engine/classifier/RuleBasedClassifierEngine.kt`
- **Description:** Implement local keyword and regex pattern matching classifier across the 9 frozen categories. Calculate weighted confidence scores and fall back to `OTHER` when confidence is < 0.65.
- **Acceptance Criteria:**
  - 100% offline, zero network requests.
  - Accurate classification for common Indian and international IDs, bills, invoices, receipts, and medical reports.
  - Returns classification in < 15 ms.
- **Tests Required:** `RuleBasedClassifierEngineTest` with 50+ diverse OCR text samples.

---

### TSK-305: Smart Filename Generator & Sanitizer
- **Priority:** `P1`
- **Feature:** Document Intelligence
- **Owner:** `ocr-document-ai`, `local-storage-engineer`
- **Dependencies:** `TSK-304`
- **Files Affected:**
  - `app/src/main/java/com/zenvora/app/domain/engine/NamingEngine.kt`
  - `app/src/main/java/com/zenvora/app/data/engine/naming/SmartNamingEngine.kt`
- **Description:** Implement smart naming engine parsing document type, issuing authority, and dates to generate standardized candidate names `[Category]_[Subject]_[Date].ext`. Strip illegal characters and enforce 64-character limit.
- **Acceptance Criteria:**
  - Strips all filesystem-illegal characters (`/ \ : * ? " < > |`).
  - Dates formatted as `YYYY-MM-DD` or `YYYYMMDD`.
  - Provides sensible fallback name when metadata is sparse.
- **Tests Required:** `SmartNamingEngineTest` covering various document formats and edge cases.

---

## Milestone 4: Domain Layer & Use Cases

### TSK-401: Domain Model Definitions & Error Hierarchy
- **Priority:** `P0` (Blocker)
- **Feature:** Domain Core
- **Owner:** `android-architect`
- **Dependencies:** `TSK-101`
- **Files Affected:**
  - `app/src/main/java/com/zenvora/app/domain/model/Document.kt`
  - `app/src/main/java/com/zenvora/app/domain/model/Category.kt`
  - `app/src/main/java/com/zenvora/app/domain/model/ProcessingJob.kt`
  - `app/src/main/java/com/zenvora/app/domain/model/ZenvoraResult.kt`
  - `app/src/main/java/com/zenvora/app/domain/model/ZenvoraError.kt`
- **Description:** Implement clean immutable Kotlin domain models, sealed result wrapper `ZenvoraResult<T>`, and typed domain error hierarchy `ZenvoraError`.
- **Acceptance Criteria:**
  - Domain layer has zero dependencies on Android framework classes (except `Uri` where necessary or wrapped).
  - Models are immutable data classes.
- **Tests Required:** Model serialization and mapping tests.

---

### TSK-402: Repository Interfaces & Implementation
- **Priority:** `P0`
- **Feature:** Data Access
- **Owner:** `local-storage-engineer`, `android-architect`
- **Dependencies:** `TSK-201`, `TSK-202`, `TSK-203`, `TSK-401`
- **Files Affected:**
  - `app/src/main/java/com/zenvora/app/domain/repository/DocumentRepository.kt`
  - `app/src/main/java/com/zenvora/app/domain/repository/CategoryRepository.kt`
  - `app/src/main/java/com/zenvora/app/data/repository/DocumentRepositoryImpl.kt`
  - `app/src/main/java/com/zenvora/app/data/repository/CategoryRepositoryImpl.kt`
- **Description:** Implement domain repository interfaces connecting Room DAOs, FileStorageManager, and entity mappers.
- **Acceptance Criteria:**
  - Repository handles missing SAF files gracefully by setting `is_missing = true`.
  - Deleting a document removes its Room record and cached thumbnails without deleting the original source file.
- **Tests Required:** `DocumentRepositoryImplTest` with mock DAOs and storage manager.

---

### TSK-403: Document Ingestion & Pipeline Use Cases
- **Priority:** `P0`
- **Feature:** Ingestion Pipeline
- **Owner:** `ocr-document-ai`, `android-developer`
- **Dependencies:** `TSK-301`, `TSK-302`, `TSK-304`, `TSK-305`, `TSK-402`
- **Files Affected:**
  - `app/src/main/java/com/zenvora/app/domain/usecase/ImportDocumentUseCase.kt`
  - `app/src/main/java/com/zenvora/app/domain/usecase/ProcessDocumentAiUseCase.kt`
  - `app/src/main/java/com/zenvora/app/domain/usecase/SearchDocumentsUseCase.kt`
  - `app/src/main/java/com/zenvora/app/domain/usecase/GetDocumentsUseCase.kt`
  - `app/src/main/java/com/zenvora/app/domain/usecase/ToggleFavoriteUseCase.kt`
- **Description:** Implement use cases coordinating document import, asynchronous background OCR, smart categorization, filename suggestion, and FTS search.
- **Acceptance Criteria:**
  - `ImportDocumentUseCase` creates document in database immediately and emits progress.
  - `SearchDocumentsUseCase` returns matching documents sorted by relevance in < 25 ms.
- **Tests Required:** Unit tests for all ingestion and search use cases.

---

### TSK-404: Utility Tool Use Cases
- **Priority:** `P0`
- **Feature:** PDF & Image Tools
- **Owner:** `pdf-engineer`, `image-processing-engineer`
- **Dependencies:** `TSK-302`, `TSK-303`, `TSK-402`
- **Files Affected:**
  - `app/src/main/java/com/zenvora/app/domain/usecase/MergePdfsUseCase.kt`
  - `app/src/main/java/com/zenvora/app/domain/usecase/SplitPdfUseCase.kt`
  - `app/src/main/java/com/zenvora/app/domain/usecase/RotatePdfUseCase.kt`
  - `app/src/main/java/com/zenvora/app/domain/usecase/CompressImageUseCase.kt`
  - `app/src/main/java/com/zenvora/app/domain/usecase/ResizeImageUseCase.kt`
  - `app/src/main/java/com/zenvora/app/domain/usecase/ConvertImageToPdfUseCase.kt`
  - `app/src/main/java/com/zenvora/app/domain/usecase/ConvertPdfToImagesUseCase.kt`
- **Description:** Implement use cases for deterministic document utility tools. Ensure outputs are stored as derived files in `Documents/Zenvora/` and registered in the database.
- **Acceptance Criteria:**
  - All operations execute on `Dispatchers.IO` or `Dispatchers.Default`.
  - Operations support cancellation via coroutine cooperative cancellation.
- **Tests Required:** Unit tests for each tool use case with dummy files.

---

## Milestone 5: Dependency Injection & ViewModels

### TSK-501: Dagger Hilt DI Modules
- **Priority:** `P0` (Blocker)
- **Feature:** Dependency Injection
- **Owner:** `android-architect`
- **Dependencies:** `TSK-201`, `TSK-203`, `TSK-301`, `TSK-302`, `TSK-303`, `TSK-402`
- **Files Affected:**
  - `app/src/main/java/com/zenvora/app/ZenvoraApp.kt`
  - `app/src/main/java/com/zenvora/app/di/DatabaseModule.kt`
  - `app/src/main/java/com/zenvora/app/di/StorageModule.kt`
  - `app/src/main/java/com/zenvora/app/di/EngineModule.kt`
  - `app/src/main/java/com/zenvora/app/di/RepositoryModule.kt`
  - `app/src/main/java/com/zenvora/app/di/DispatcherModule.kt`
- **Description:** Configure Hilt application class and dependency injection modules providing Singleton database, DAOs, file storage, engines, repositories, and coroutine dispatchers.
- **Acceptance Criteria:**
  - Hilt graph compiles without cycle or missing dependency errors.
  - Test modules can easily replace real engines with fakes/mocks.
- **Tests Required:** Hilt dependency injection verification test.

---

### TSK-502: Core Navigation & Top-Level ViewModels
- **Priority:** `P0`
- **Feature:** Presentation State
- **Owner:** `android-developer`, `ux-ui-designer`
- **Dependencies:** `TSK-403`, `TSK-501`
- **Files Affected:**
  - `app/src/main/java/com/zenvora/app/presentation/home/HomeViewModel.kt`
  - `app/src/main/java/com/zenvora/app/presentation/documents/DocumentsViewModel.kt`
  - `app/src/main/java/com/zenvora/app/presentation/detail/DocumentDetailViewModel.kt`
  - `app/src/main/java/com/zenvora/app/presentation/search/SearchViewModel.kt`
  - `app/src/main/java/com/zenvora/app/presentation/settings/SettingsViewModel.kt`
- **Description:** Implement UDF ViewModels exposing immutable `StateFlow<ScreenState>` and handling `ScreenEvent` intents. Implement search debounce (300ms) and dynamic category filtering.
- **Acceptance Criteria:**
  - ViewModels contain zero Android framework UI references (`Context`, `View`).
  - ViewModels survive configuration changes without losing in-flight state.
  - StateFlow initial states render loading/shimmer without blank screen flashes.
- **Tests Required:** `HomeViewModelTest`, `DocumentsViewModelTest`, `SearchViewModelTest`, `DocumentDetailViewModelTest`.

---

### TSK-503: Tool ViewModels & Workflow State Machines
- **Priority:** `P0`
- **Feature:** Tool State Management
- **Owner:** `android-developer`, `pdf-engineer`, `image-processing-engineer`
- **Dependencies:** `TSK-404`, `TSK-501`
- **Files Affected:**
  - `app/src/main/java/com/zenvora/app/presentation/tools/compress/CompressViewModel.kt`
  - `app/src/main/java/com/zenvora/app/presentation/tools/pdfmerge/PdfMergeViewModel.kt`
  - `app/src/main/java/com/zenvora/app/presentation/tools/pdfsplit/PdfSplitViewModel.kt`
  - `app/src/main/java/com/zenvora/app/presentation/tools/imagetopdf/ImageToPdfViewModel.kt`
  - `app/src/main/java/com/zenvora/app/presentation/tools/pdfrotate/PdfRotateViewModel.kt`
- **Description:** Implement ViewModels for all tool screens managing multi-file selection, target presets (20KB-500KB), page reordering state, and progress state machines (`Idle`, `Processing`, `Success`, `Error`).
- **Acceptance Criteria:**
  - Progress percentages accurately stream to UI.
  - Tool execution can be cancelled mid-flight, returning to `Idle` state and cleaning temp files.
- **Tests Required:** Unit tests for all tool ViewModels testing success, failure, and cancellation flows.

---

## Milestone 6: Compose UI & Navigation Graph

### TSK-601: Navigation Host, Bottom Bar & Screen Routing
- **Priority:** `P0`
- **Feature:** Navigation
- **Owner:** `android-developer`, `ux-ui-designer`
- **Dependencies:** `TSK-102`, `TSK-103`, `TSK-502`
- **Files Affected:**
  - `app/src/main/java/com/zenvora/app/MainActivity.kt`
  - `app/src/main/java/com/zenvora/app/presentation/navigation/Screen.kt`
  - `app/src/main/java/com/zenvora/app/presentation/navigation/ZenvoraNavHost.kt`
  - `app/src/main/java/com/zenvora/app/presentation/navigation/ZenvoraBottomBar.kt`
- **Description:** Implement `ZenvoraNavHost` with type-safe route objects for 4 primary tabs (Home, Documents, Tools, Settings) and detail destinations. Implement glassmorphic bottom navigation bar with fluid tab transitions.
- **Acceptance Criteria:**
  - Back-stack preserved correctly across bottom nav tabs using `saveState` and `restoreState`.
  - Edge-to-edge system insets (status bar, navigation bar) handled without clipping content.
- **Tests Required:** Compose Navigation test verifying screen transitions and back-stack behavior.

---

### TSK-602: Home & Documents Tab Compose Screens
- **Priority:** `P0`
- **Feature:** Main Screens
- **Owner:** `android-developer`, `ux-ui-designer`
- **Dependencies:** `TSK-502`, `TSK-601`
- **Files Affected:**
  - `app/src/main/java/com/zenvora/app/presentation/home/HomeScreen.kt`
  - `app/src/main/java/com/zenvora/app/presentation/home/components/QuickActionGrid.kt`
  - `app/src/main/java/com/zenvora/app/presentation/home/components/RecentDocumentsCarousel.kt`
  - `app/src/main/java/com/zenvora/app/presentation/documents/DocumentsScreen.kt`
  - `app/src/main/java/com/zenvora/app/presentation/documents/components/CategoryFilterChips.kt`
  - `app/src/main/java/com/zenvora/app/presentation/documents/components/DocumentGridItem.kt`
  - `app/src/main/java/com/zenvora/app/presentation/documents/components/DocumentListItem.kt`
- **Description:** Implement Home screen (greeting, quick tool actions, recent imports, smart categories overview) and Documents screen (search bar, category chips, grid/list view toggle, sorting, empty states).
- **Acceptance Criteria:**
  - 60 fps scrolling performance on 500+ document libraries.
  - Smooth toggle between 2-column Grid and List layout.
  - Clean empty states with intuitive "Import Document" call to action.
- **Tests Required:** Compose UI screenshot tests, list interaction tests.

---

### TSK-603: S08 Document Review & Classification Modal
- **Priority:** `P0`
- **Feature:** Document Ingestion Review
- **Owner:** `android-developer`, `ux-ui-designer`, `ocr-document-ai`
- **Dependencies:** `TSK-502`, `TSK-601`
- **Files Affected:**
  - `app/src/main/java/com/zenvora/app/presentation/review/DocumentReviewBottomSheet.kt`
  - `app/src/main/java/com/zenvora/app/presentation/review/components/CategoryPicker.kt`
  - `app/src/main/java/com/zenvora/app/presentation/review/components/SmartNameEditor.kt`
- **Description:** Implement S08 modal bottom sheet displaying thumbnail preview, suggested smart filename, detected category with confidence tag, extracted key text snippet, and "Accept", "Edit", or "Cancel" actions.
- **Acceptance Criteria:**
  - User can edit filename and select different category before finalizing import.
  - Saving applies chosen name and category to database record immediately.
- **Tests Required:** Compose UI test for modal confirmation, editing, and dismissal.

---

### TSK-604: Document Detail & Viewer Screen
- **Priority:** `P0`
- **Feature:** Document Viewer
- **Owner:** `android-developer`, `pdf-engineer`
- **Dependencies:** `TSK-502`, `TSK-601`
- **Files Affected:**
  - `app/src/main/java/com/zenvora/app/presentation/detail/DocumentDetailScreen.kt`
  - `app/src/main/java/com/zenvora/app/presentation/detail/components/PdfPageView.kt`
  - `app/src/main/java/com/zenvora/app/presentation/detail/components/MetadataPanel.kt`
  - `app/src/main/java/com/zenvora/app/presentation/detail/components/ExtractedTextPanel.kt`
- **Description:** Implement Document Detail screen with zoomable single/multi-page PDF rendering, image viewing, metadata inspector (size, date, category, path), extracted OCR text tab with copy-to-clipboard, and export/share actions.
- **Acceptance Criteria:**
  - Pinch-to-zoom and pan gesture support.
  - Large PDFs render pages lazily without memory spikes.
  - "Share" intent dispatches secure `FileProvider` URI.
- **Tests Required:** Viewer gesture tests, metadata binding tests.

---

## Milestone 7: Tool Screens & Workflows

### TSK-701: Target-KB Image Compression Screen
- **Priority:** `P0`
- **Feature:** Image Compression Tool
- **Owner:** `android-developer`, `image-processing-engineer`
- **Dependencies:** `TSK-503`, `TSK-601`
- **Files Affected:**
  - `app/src/main/java/com/zenvora/app/presentation/tools/compress/CompressScreen.kt`
  - `app/src/main/java/com/zenvora/app/presentation/tools/compress/components/PresetChipRow.kt`
  - `app/src/main/java/com/zenvora/app/presentation/tools/compress/components/CompressionComparisonCard.kt`
- **Description:** Implement Image Compression UI with image picker, government preset chips (20KB, 50KB, 100KB, 200KB, 500KB), custom slider, before/after file size comparison, and export button.
- **Acceptance Criteria:**
  - Instant calculation and preview of output file size.
  - Visual indicator showing compression percentage saved.
  - Successfully exports derived compressed file to `Documents/Zenvora/`.
- **Tests Required:** Compose UI tests for preset selection and compression workflow.

---

### TSK-702: PDF Merge, Split & Rotate Screens
- **Priority:** `P0`
- **Feature:** PDF Tools
- **Owner:** `android-developer`, `pdf-engineer`
- **Dependencies:** `TSK-503`, `TSK-601`
- **Files Affected:**
  - `app/src/main/java/com/zenvora/app/presentation/tools/pdfmerge/PdfMergeScreen.kt`
  - `app/src/main/java/com/zenvora/app/presentation/tools/pdfsplit/PdfSplitScreen.kt`
  - `app/src/main/java/com/zenvora/app/presentation/tools/pdfrotate/PdfRotateScreen.kt`
  - `app/src/main/java/com/zenvora/app/presentation/tools/components/DraggablePageGrid.kt`
- **Description:** Implement PDF Merge screen with multi-document drag-and-drop reordering, PDF Split screen with page range selector, and PDF Rotate screen with 90-degree thumbnail rotation preview.
- **Acceptance Criteria:**
  - Intuitive drag-and-drop page reordering.
  - Accurate page range validation (prevents out-of-bounds split ranges).
  - Merged/split outputs exported with collision-safe filenames.
- **Tests Required:** Tool screen interaction tests and page selection validation.

---

### TSK-703: Image-to-PDF & PDF-to-Image Conversion Screens
- **Priority:** `P1`
- **Feature:** Conversion Tools
- **Owner:** `android-developer`, `pdf-engineer`, `image-processing-engineer`
- **Dependencies:** `TSK-503`, `TSK-601`
- **Files Affected:**
  - `app/src/main/java/com/zenvora/app/presentation/tools/imagetopdf/ImageToPdfScreen.kt`
  - `app/src/main/java/com/zenvora/app/presentation/tools/pdftoimage/PdfToImageScreen.kt`
- **Description:** Implement batch Image-to-PDF conversion with page margin and orientation options, and PDF-to-Image extraction with quality presets.
- **Acceptance Criteria:**
  - Supports converting up to 50 images into a single PDF without OOM.
  - Extracts PDF pages to individual JPEG/PNG files in background.
- **Tests Required:** Conversion flow tests and batch handling tests.

---

### TSK-704: Settings & Storage Management Screen
- **Priority:** `P1`
- **Feature:** Settings
- **Owner:** `android-developer`, `privacy-security-reviewer`
- **Dependencies:** `TSK-502`, `TSK-601`
- **Files Affected:**
  - `app/src/main/java/com/zenvora/app/presentation/settings/SettingsScreen.kt`
  - `app/src/main/java/com/zenvora/app/presentation/settings/components/StorageBreakdownCard.kt`
  - `app/src/main/java/com/zenvora/app/presentation/settings/components/ClearCacheDialog.kt`
- **Description:** Implement Settings screen displaying app version, storage breakdown (database size, thumbnail cache, temp files), "Clear Thumbnail Cache" button, theme toggle (System/Light/Dark), and Privacy Policy / Licenses.
- **Acceptance Criteria:**
  - "Clear Cache" purges `cacheDir/thumbnails/` and updates disk usage metrics in real time without deleting database records or original documents.
  - Displays explicit "100% Offline & Private" indicator.
- **Tests Required:** Cache clearance unit test, settings preference toggle tests.

---

## Milestone 8: QA, Performance & Release Hardening

### TSK-801: Automated Unit & Repository Test Suite
- **Priority:** `P0`
- **Feature:** Testing & QA
- **Owner:** `qa-tester`
- **Dependencies:** Milestones 1–5
- **Files Affected:**
  - `app/src/test/java/com/zenvora/app/...` (All unit tests)
- **Description:** Execute and achieve >85% branch coverage across all domain use cases, ViewModels, repository implementations, compression algorithms, and smart naming logic.
- **Acceptance Criteria:**
  - 100% test pass rate across `./gradlew testDebugUnitTest`.
  - Zero flaky tests.
- **Tests Required:** Complete local JUnit 5 / mockk test execution.

---

### TSK-802: Accessibility (WCAG 2.1 AA) Audit & Remediation
- **Priority:** `P0`
- **Feature:** Accessibility
- **Owner:** `accessibility-reviewer`, `android-developer`
- **Dependencies:** Milestone 6 & 7
- **Files Affected:**
  - All Compose screen composables
- **Description:** Audit and remediate all UI screens for TalkBack navigation order, content descriptions on icon buttons, 48dp minimum touch targets, dynamic font scaling up to 200%, and WCAG AA contrast compliance.
- **Acceptance Criteria:**
  - Accessibility Scanner reports 0 high/critical issues.
  - 200% font scaling renders without truncated labels or overlapping buttons.
- **Tests Required:** Accessibility automated Compose UI tests.

---

### TSK-803: Memory Profiling & Large PDF Stress Testing
- **Priority:** `P0`
- **Feature:** Performance
- **Owner:** `performance-engineer`
- **Dependencies:** Milestone 6 & 7
- **Files Affected:**
  - `HybridPdfEngine.kt`, `TargetKbCompressor.kt`, `PdfPageView.kt`
- **Description:** Run memory stress tests with 100-page PDF documents and 50MP camera images. Verify peak heap allocation remains strictly under 35 MB and all bitmap allocations are recycled.
- **Acceptance Criteria:**
  - Zero `OutOfMemoryError` occurrences under stress tests.
  - Zero UI thread frame drops > 16ms during list scrolling.
- **Tests Required:** Android Studio Memory Profiler benchmark suite.

---

### TSK-804: Release Build Hardening, ProGuard Verification & Play Compliance
- **Priority:** `P0`
- **Feature:** Release Engineering
- **Owner:** `release-engineer`, `privacy-security-reviewer`
- **Dependencies:** All previous tasks
- **Files Affected:**
  - `app/build.gradle.kts`
  - `app/proguard-rules.pro`
- **Description:** Configure release signing, enable R8 full mode obfuscation, verify that all log statements are completely stripped from release APK bytecode, verify zero unwanted permissions in `AndroidManifest.xml`, and generate release AAB bundle.
- **Acceptance Criteria:**
  - Bytecode analysis confirms zero log strings or sensitive function names in release APK.
  - APK download size < 20 MB.
  - Meets all targetSdk 34 Google Play Store policy requirements.
- **Tests Required:** Release AAB build verification, APK size analyzer, permission audit.
