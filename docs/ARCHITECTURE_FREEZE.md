# Zenvora Production Architecture Freeze (Phase 3)

**Version:** 1.0 — Architecture Frozen  
**Date:** 2026-10-06  
**Status:** FROZEN FOR IMPLEMENTATION  
**Product Positioning:** "Documents, understood."  
**Primary Mental Model:** "My documents have a smart home."

---

## 1. Executive Architectural Overview

Zenvora is an Android-native, local-first, privacy-first application uniting intelligent document organization with deterministic PDF and image manipulation utilities. The architecture is engineered for low maintenance, high testability, zero backend cost, and smooth performance on mid-range Android devices.

### Architectural Invariants
1. **Local-First & Offline-First:** 100% of core features (storage, search, OCR, classification, compression, PDF utilities) execute strictly on-device. Zero mandatory network calls, zero Firebase, zero mandatory user accounts, and zero paid cloud AI APIs.
2. **Privacy & Immutability:** User documents contain sensitive PII. Raw document text and PII are never logged to `Logcat` or analytics. Original imported documents are treated as immutable source assets and are never silently modified or overwritten.
3. **Unidirectional Data Flow (UDF):** The presentation layer uses Jetpack Compose with unidirectional state flow driven by typed ViewModels exposing immutable `StateFlow<UiState>`.
4. **Clean Layering:** UI components never directly touch Room DAOs, File I/O, Android ContentResolvers, or third-party engines (`pdfbox-android`, ML Kit). All interactions pass through domain Use Cases and Repository interfaces.
5. **Memory Safety by Design:** High-resolution camera photos and 50+ page PDFs are processed via streaming/lazy page pipelines (`StreamingLazyPageProcessor`) and power-of-two bitmap subsampling (`inSampleSize`), bounding peak heap memory to < 35 MB.

---

## 2. Module & Project Structure

### Module Decision: Single Production Module (`:app`)
To maximize development velocity, maintain clean dependency graphs without Gradle multi-module synchronization overhead, and keep maintenance low for a small team, Zenvora V1 is structured as a single production module (`:app`) with strict package-by-feature and layered core boundaries.

```
Zenvora/
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/zenvora/app/
│       │   │   ├── ZenvoraApplication.kt
│       │   │   ├── core/
│       │   │   │   ├── designsystem/
│       │   │   │   ├── common/
│       │   │   │   └── error/
│       │   │   ├── data/
│       │   │   │   ├── database/
│       │   │   │   ├── storage/
│       │   │   │   ├── engine/
│       │   │   │   └── repository/
│       │   │   ├── domain/
│       │   │   │   ├── model/
│       │   │   │   ├── repository/
│       │   │   │   └── usecase/
│       │   │   ├── presentation/
│       │   │   │   ├── navigation/
│       │   │   │   ├── home/
│       │   │   │   ├── documents/
│       │   │   │   ├── detail/
│       │   │   │   ├── tools/
│       │   │   │   ├── compressor/
│       │   │   │   ├── imagetopdf/
│       │   │   │   ├── pdfutils/
│       │   │   │   ├── review/
│       │   │   │   ├── settings/
│       │   │   │   └── components/
│       │   │   └── di/
│       │   └── res/
│       ├── test/ (Unit Tests)
│       └── androidTest/ (Integration & Compose UI Tests)
├── docs/
└── spikes/
```

---

## 3. Package Architecture & Dependency Rules

```
┌─────────────────────────────────────────────────────────────┐
│                    PRESENTATION LAYER                       │
│  Compose Screens · Composables · ViewModels · ScreenUiState │
└──────────────────────────────┬──────────────────────────────┘
                               │ Calls (Flow / Coroutines)
┌──────────────────────────────▼──────────────────────────────┐
│                       DOMAIN LAYER                          │
│     Pure Kotlin Models · Use Cases · Repository Interfaces  │
└──────────────────────────────▲──────────────────────────────┘
                               │ Implements
┌──────────────────────────────┴──────────────────────────────┐
│                        DATA LAYER                           │
│  Repository Impls · Room Database · Engines · Storage / SAF │
└─────────────────────────────────────────────────────────────┘
```

### Dependency Rules
- **`presentation`** may depend on **`domain`** and **`core`**. Forbidden: Direct dependencies on `data` classes, Room entities, ML Kit, or PdfBox.
- **`domain`** is pure Kotlin/Java. Forbidden: Dependencies on `presentation`, `data`, Android Framework UI classes (`android.view`, `android.graphics.Bitmap` should be abstracted or limited to standard domain models).
- **`data`** depends on **`domain`** (implementing its interfaces) and **`core`**. Forbidden: Dependencies on `presentation` (ViewModels/Composables).
- **`core`** is a shared utility layer containing design tokens, errors, and common extensions.

---

## 4. Local Data Architecture (Room SQLite)

The database schema is defined in `ZenvoraDatabase` (Room Version 1).

### Entity-Relationship Diagram (Mermaid)
```mermaid
erDiagram
    CATEGORIES ||--o{ DOCUMENTS : "categorizes"
    DOCUMENTS ||--o| DOCUMENTS_FTS : "indexes"
    DOCUMENTS ||--o{ DOCUMENTS : "derives from (optional)"

    CATEGORIES {
        string id PK
        string name
        string icon_res_name
        int sort_order
    }

    DOCUMENTS {
        string id PK
        string uri_string
        string display_name
        string original_name
        string mime_type
        long size_bytes
        string category_id FK
        boolean is_favorite
        long created_at
        long modified_at
        long last_opened_at
        string extracted_text
        float confidence_score
        string processing_status
        boolean is_derived
        string derived_source_id
    }

    DOCUMENTS_FTS {
        string display_name
        string extracted_text
    }
```

### Entity Specifications
1. **`DocumentEntity` (`documents` table):**
   - `id: String` (UUID Primary Key)
   - `uri_string: String` (SAF Content URI or internal app-storage URI)
   - `display_name: String` (User-visible title e.g. "Passport_2026.pdf", indexed)
   - `original_name: String` (Source filename on import)
   - `mime_type: String` ("application/pdf", "image/jpeg", "image/png")
   - `size_bytes: Long` (File size in bytes)
   - `category_id: String` (Foreign Key -> `categories.id`)
   - `is_favorite: Boolean` (Indexed for instant favorites filtering)
   - `created_at: Long` (Epoch milliseconds, indexed for Recent sorting)
   - `modified_at: Long` (Epoch milliseconds)
   - `last_opened_at: Long?` (Epoch milliseconds for recent-opened queue)
   - `extracted_text: String?` (Cached on-device OCR text)
   - `confidence_score: Float` (0.0f to 1.0f)
   - `processing_status: String` ("COMPLETED", "PROCESSING", "FAILED", "MISSING_FILE")
   - `is_derived: Boolean` (false = original import, true = utility export)
   - `derived_source_id: String?` (Parent document ID if derived)
2. **`CategoryEntity` (`categories` table):**
   - Seeded categories: `Identity`, `Education`, `Finance`, `Business`, `Government`, `Certificate`, `Receipt`, `Medical`, `Other`.
3. **`DocumentFtsEntity` (`documents_fts` table):**
   - FTS4 Virtual Table synced via Room for sub-25ms local search over titles and extracted text.

---

## 5. File Storage & SAF Architecture

### 4-Tier File Storage Taxonomy
```
┌─────────────────┬───────────────────────────────┬───────────────────────────────────────────┐
│ File Tier       │ Physical Storage Location     │ Lifecycle & Cleanup Policy                │
├─────────────────┼───────────────────────────────┼───────────────────────────────────────────┤
│ 1. ORIGINAL     │ External SAF Provider         │ Immutable; persistent URI permissions.    │
│ 2. DERIVED      │ Documents/Zenvora or Pictures │ Collision-safe naming; user-managed.      │
│ 3. TEMP FILE    │ context.cacheDir/temp/        │ Purged immediately in finally blocks.     │
│ 4. CACHE FILE   │ context.cacheDir/thumbnails/  │ LRU cache; swept on startup if >7 days.   │
└─────────────────┴───────────────────────────────┴───────────────────────────────────────────┘
```

### Collision-Safe Export Algorithm
Exported files never overwrite existing files. If `Passport.pdf` exists, `getCollisionSafeName()` resolves the target path to `Passport_1.pdf`, `Passport_2.pdf`, etc.

---

## 6. Document Processing Pipeline & Job Architecture

### Unified Ingestion Pipeline (Mermaid)
```mermaid
flowchart TD
    A[User Selects File via SAF] --> B[Validate MIME & Headers]
    B --> C[Take Persistable URI Permission]
    C --> D[Generate Lazy Thumbnail]
    D --> E{Is Image or Scanned PDF?}
    E -- Yes --> F[On-Device ML Kit OCR]
    E -- No --> G[Extract PDF Text Metadata]
    F --> H[Heuristic Document Classifier]
    G --> H
    H --> I[Generate Smart Filename Candidate]
    I --> J{Confidence > 0.85?}
    J -- Yes --> K[Auto-Confirm & Persist to Room]
    J -- No --> L[Prompt User Review Modal S08]
    L --> K
    K --> M[Index in Room FTS Table]
    M --> N[Document Available in Library]
```

### Deterministic Utilities Pipeline (Independent of AI)
- **Target-KB Compression (F08):** Dual-Parameter Binary Search (JPEG Quality `[20..95]` + 15% Dimension Downscale) running on `Dispatchers.Default`.
- **Image to PDF (F05):** Native Android `PdfDocument` writing scaled Bitmaps to PDF page streams.
- **PDF to Image (F06):** Native Android `PdfRenderer` streaming page Bitmaps to disk sequentially.
- **PDF Merge/Split/Rotate (F07):** `pdfbox-android` (Apache 2.0) operating on page catalog trees.

### Processing State Machine
All background operations emit a typed `ProcessingJobState`:
`QUEUED -> RUNNING(progress: Float, step: String) -> SUCCESS(outputUri: Uri) | FAILED(error: ZenvoraError) | CANCELLED`

---

## 7. Engine Interfaces

```kotlin
// PDF Engine Abstraction
interface PdfEngine {
    suspend fun createPdfFromImages(imageUris: List<Uri>, options: PdfCreationOptions): Result<File>
    fun renderPdfPagesToImages(pdfUri: Uri, pageIndices: List<Int>): Flow<PdfPageRenderResult>
    suspend fun mergePdfs(pdfUris: List<Uri>, outputFile: File): Result<File>
    suspend fun splitPdf(pdfUri: Uri, ranges: List<IntRange>, outputDir: File): Result<List<File>>
    suspend fun rotatePdfPages(pdfUri: Uri, rotations: Map<Int, Int>, outputFile: File): Result<File>
    suspend fun reorderPdfPages(pdfUri: Uri, newOrder: List<Int>, outputFile: File): Result<File>
}

// Image Processing Engine Abstraction
interface ImageEngine {
    suspend fun compressToTargetKb(imageUri: Uri, targetKb: Int, minDimension: Int = 350): Result<CompressionResult>
    suspend fun resizeImage(imageUri: Uri, width: Int, height: Int, keepAspectRatio: Boolean): Result<File>
    suspend fun convertFormat(imageUri: Uri, format: ImageFormat, quality: Int): Result<File>
}

// On-Device OCR Abstraction
interface OcrEngine {
    suspend fun extractTextFromImage(imageUri: Uri): Result<OcrResult>
    suspend fun extractTextFromPdfPage(pdfUri: Uri, pageIndex: Int): Result<OcrResult>
}

// Smart Classifier Abstraction
interface DocumentClassifier {
    fun classifyDocument(text: String, fileName: String, mimeType: String): ClassificationResult
}

// Smart Filename Abstraction
interface SmartFilenameGenerator {
    fun generateFilename(category: String, text: String, originalName: String): String
}
```

---

## 8. UI & Navigation Architecture

### Navigation Graph (ZenvoraNavHost)
```mermaid
flowchart TD
    Home[S01: HomeScreen]
    Docs[S02: DocumentsScreen]
    Tools[S04: ToolsScreen]
    Settings[S09: SettingsScreen]

    Home <--> Docs
    Home <--> Tools
    Home <--> Settings

    Docs --> Detail[S03: DocumentDetailScreen]
    Home --> Detail

    Tools --> Compressor[S05: TargetKbCompressorScreen]
    Tools --> ImgToPdf[S06: ImageToPdfScreen]
    Tools --> PdfTools[PdfToolsScreen]

    Home --> Review[S08: ClassificationReviewModal]
    Docs --> Review
```

### Unidirectional Data Flow Contract
Every Screen Composable is paired with a ViewModel exposing:
- `val uiState: StateFlow<ScreenUiState>`
- `fun onEvent(event: ScreenUiEvent)`

---

## 9. Design System Tokens Freeze

### Palette & Tokens Contract
- **Brand Accent:** Deep Slate Blue (`Light: #2B4C7E`, `Dark: #4C72A8`)
- **Background:** Clean Foundation (`Light: #F8F9FA`, `Dark: #121417`)
- **Surfaces:** Card Surface (`Light: #FFFFFF`, `Dark: #1E2228`)
- **Glass Surfaces:** Translucent Overlay (`Light: rgba(255, 255, 255, 0.82)`, `Dark: rgba(30, 34, 40, 0.82)`)
- **Feedback:** Success (`#2E7D32`), Error (`#C62828`), Warning (`#EF6C00`)
- **Corner Radii:** Small `8dp`, Medium `12dp`, Card/Large `16dp`, BottomSheet `24dp`, Pill `999dp`.
- **Touch Targets:** Minimum `48dp × 48dp` on all clickable components.

---

## 10. Unified Error Architecture

```kotlin
sealed interface ZenvoraError {
    data class FileNotFound(val uri: String) : ZenvoraError
    data class CorruptDocument(val reason: String) : ZenvoraError
    data class UnsupportedFormat(val mimeType: String) : ZenvoraError
    data class PasswordProtected(val uri: String) : ZenvoraError
    data class CompressionTargetImpossible(val requestedKb: Int, val minAchievedKb: Int) : ZenvoraError
    data class StorageUnavailable(val path: String) : ZenvoraError
    data class PermissionDenied(val permission: String) : ZenvoraError
    data object OutOfMemoryRisk : ZenvoraError
    data object OperationCancelled : ZenvoraError
    data class Unknown(val message: String) : ZenvoraError
}
```

---

## 11. Security, Privacy & Performance Invariants
1. **Zero Raw Text Logging:** ProGuard rules strip all `android.util.Log` and `println` in release builds.
2. **Local Processing Boundary:** Zero network sockets or HTTP clients initialized for core operations.
3. **Main Thread Safety:** Every I/O, Bitmap, PDF, and OCR call runs strictly on `Dispatchers.IO` or `Dispatchers.Default`.
4. **Bitmap Subsampling:** Bitmaps decoded via `inSampleSize` power-of-two bounds to prevent OOM.

---

## 12. Quality & Architecture Readiness Sign-Off
All 24 Architecture Quality Gates are validated and frozen. The system is ready for Phase 4 Implementation.
