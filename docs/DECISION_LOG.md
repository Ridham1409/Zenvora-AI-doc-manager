# Zenvora Architecture & Technical Decision Log

This document records all architectural, technical, and product decisions for Zenvora across Phase 2 (Technical Spikes) and Phase 3 (Architecture & Design Freeze). All decisions are **FROZEN** and serve as the binding technical baseline for Phase 4 implementation.

---

## Decision Index

| ID | Title | Status | Owner | Impacted Components |
| :--- | :--- | :--- | :--- | :--- |
| **DEC-001** | On-Device OCR Engine Selection | **RESOLVED** (Google ML Kit On-Device) | `ocr-document-ai`, `android-architect` | Document Import, Text Extraction, Search |
| **DEC-002** | PDF Manipulation Library (Merge/Split/Rotate) | **RESOLVED** (Hybrid Native + `pdfbox-android`) | `pdf-engineer`, `android-architect` | PDF Tools (F05, F06, F07) |
| **DEC-003** | Minimum Supported Android Version (`minSdk`) | **RESOLVED** (`minSdk = 26` / Android 8.0) | `android-architect`, `product-planner` | Core App, UI Blur Effects, SAF |
| **DEC-004** | Target & Compile SDK Versions | **RESOLVED** (`compileSdk = 35`, `targetSdk = 34`) | `android-architect`, `release-engineer` | Gradle build configs, Play Store compliance |
| **DEC-005** | Image Loading & In-Memory Cache Engine | **RESOLVED** (Coil 3.x) | `android-architect`, `image-processing-engineer` | Thumbnail rendering, Compose UI |
| **DEC-006** | Dependency Injection Framework | **RESOLVED** (Dagger Hilt) | `android-architect` | Application Architecture, Testability |
| **DEC-007** | Modularization Strategy | **FROZEN** (Single `:app` Module) | `android-architect` | Build system, Package Architecture |
| **DEC-008** | Local Search & Indexing Engine | **FROZEN** (Room FTS4 Virtual Table) | `local-storage-engineer`, `android-architect` | Search, Persistence, DocumentDao |
| **DEC-009** | 4-Tier File Storage Taxonomy & Immutability | **FROZEN** (Original SAF, Derived, Temp, Cache) | `local-storage-engineer`, `privacy-security-reviewer` | Storage, SAF, Export, Cache Management |
| **DEC-010** | Processing Pipeline Bifurcation | **FROZEN** (AI Ingestion vs Deterministic Utilities) | `android-architect`, `ocr-document-ai` | Import Flow, Tool Operations, WorkManager |
| **DEC-011** | Compose UI Architecture & State Flow | **FROZEN** (Unidirectional Data Flow + StateFlow) | `android-developer`, `ux-ui-designer` | All Compose Screens, ViewModels |
| **DEC-012** | Design Tokens & Tactile Visual Contract | **FROZEN** (Slate Palette, Calm Professionalism) | `ux-ui-designer`, `android-developer` | Theme, Components, Glass Modifiers |
| **DEC-013** | Unified Error Classification Model | **FROZEN** (Sealed `ZenvoraError` + UI Mapping) | `android-architect`, `qa-tester` | Domain, Presentation, Error Boundaries |
| **DEC-014** | Zero-PII Logging & Security Invariants | **FROZEN** (ProGuard Stripping + No-PII Logs) | `privacy-security-reviewer`, `release-engineer` | Security, Logging, Release Configs |
| **DEC-015** | Memory-Safe Streaming & Subsampling Strategy | **FROZEN** (Lazy Page Rendering + Subsampling) | `performance-engineer`, `pdf-engineer` | PDF Viewer, Thumbnail Engine, Bitmaps |
| **DEC-016** | Dual-Parameter Binary Search Compression | **FROZEN** (Quality + Dimension Optimization) | `image-processing-engineer` | Target-KB Compression, Image Presets |
| **DEC-017** | Document Classification Taxonomy & Fallback | **FROZEN** (9 Pre-seeded Categories + Heuristics) | `ocr-document-ai`, `product-planner` | Ingestion, Smart Home Categories |
| **DEC-018** | Smart Naming Engine & File Normalization | **FROZEN** (Predictable Format + User Approval) | `ocr-document-ai`, `product-planner` | Document Naming, Review Modal |
| **DEC-019** | Jetpack Compose Navigation Architecture | **FROZEN** (Type-Safe Route Contracts) | `android-developer`, `ux-ui-designer` | Navigation Host, Bottom Bar, Deep Links |
| **DEC-020** | Asynchronous Concurrency & Thread Dispatching | **FROZEN** (Structured Coroutines + WorkManager) | `android-architect`, `performance-engineer` | Use Cases, Background Tasks, Main Thread |

---

## Phase 2 Technical Decisions (DEC-001 — DEC-006)

### DEC-001: On-Device OCR Engine Selection
- **Status:** **RESOLVED (Google ML Kit On-Device Text Recognition)**
- **Date:** 2026-10-06
- **Evidence:** Spike **SPK-001** demonstrated:
  - **Latency:** ~224 ms vs Tesseract's 1,037 ms (4.6x faster).
  - **Accuracy:** 96.2% overall vs Tesseract's 83.2% (ML Kit handles rotated scans & noise natively).
  - **APK Footprint:** 0.0 MB added when using Google Play Services unbundled model loading.
- **Final Decision:** Adopt **Google ML Kit Text Recognition (On-Device)** as primary OCR engine.
- **Impacted Files:** `data/engine/ocr/`, `domain/usecase/ExtractTextUseCase.kt`.

### DEC-002: PDF Manipulation Library (Merge/Split/Rotate)
- **Status:** **RESOLVED (Hybrid Native SDK + `pdfbox-android` [Apache 2.0])**
- **Date:** 2026-10-06
- **Evidence:** Spike **SPK-002** demonstrated:
  - Stock Android SDK `PdfDocument` & `PdfRenderer` provide 0 MB APK overhead for Image-to-PDF & PDF-to-Image rendering, but lack page tree merge/split APIs.
  - `pdfbox-android` (Apache 2.0) fills all merge/split/rotate/reorder requirements with a small 3.4 MB APK footprint and zero AGPL license risk.
- **Final Decision:** Adopt **Hybrid Strategy**: Native SDK for Image-to-PDF and page rendering; `pdfbox-android` (Apache 2.0) for Merge, Split, Rotate, and Reorder.
- **Impacted Files:** `data/engine/pdf/`, `domain/usecase/MergePdfUseCase.kt`.

### DEC-003: Minimum Supported Android Version (`minSdk`)
- **Status:** **RESOLVED (`minSdk = 26`, Android 8.0 Oreo)**
- **Date:** 2026-10-06
- **Evidence:**
  - `minSdk 26` covers >95% of active Android devices globally.
  - Provides native `java.time`, notification channels, and clean SAF URI persistence.
  - Pre-API 31 devices use semi-transparent solid tokens (`Color.Surface.copy(alpha=0.85f)`) as software fallback for glassmorphism.
- **Final Decision:** Set `minSdk = 26`.
- **Impacted Files:** `app/build.gradle.kts`, `core/designsystem/GlassModifier.kt`.

### DEC-004: Target & Compile SDK Versions
- **Status:** **RESOLVED (`compileSdk = 35`, `targetSdk = 34`)**
- **Date:** 2026-10-06
- **Evidence:**
  - `compileSdk = 35` (Android 15) unlocks modern Android 15 APIs and build-tools compatibility.
  - `targetSdk = 34` (Android 14) satisfies mandatory Google Play Store policy requirements while allowing controlled edge-to-edge inset handling.
- **Final Decision:** Set `compileSdk = 35` and `targetSdk = 34`.
- **Impacted Files:** `app/build.gradle.kts`.

### DEC-005: Image Loading & Caching Engine
- **Status:** **RESOLVED (Coil 3.x)**
- **Date:** 2026-10-06
- **Decision:** Adopt **Coil 3.x** for Jetpack Compose image rendering and thumbnail caching (Apache 2.0).

### DEC-006: Dependency Injection Framework
- **Status:** **RESOLVED (Dagger Hilt)**
- **Date:** 2026-10-06
- **Decision:** Adopt **Dagger Hilt** for compile-time validated dependency injection.

---

## Phase 3 Architecture Freeze Decisions (DEC-007 — DEC-020)

### DEC-007: Modularization Strategy (Single `:app` Module)
- **Status:** **FROZEN**
- **Date:** 2026-10-06
- **Decision:** Build Zenvora as a **single production Gradle module (`:app`)** structured with strict package-by-layer and package-by-feature boundaries (`presentation/`, `domain/`, `data/`, `core/`, `di/`).
- **Reason:** For a small engineering team, multi-module Gradle setups introduce severe build overhead, complex dependency version synchronization, and boilerplate DI module wiring without measurable compilation speed benefits at Zenvora's codebase size (~20k LOC).
- **Alternatives Considered:**
  - Multi-module by layer (`:core`, `:data`, `:domain`, `:feature:*`): Rejected due to Gradle overhead, high maintenance toil, and rigid boundary bureaucracy.
  - Dynamic Feature Modules: Rejected because Zenvora has no on-demand cloud split-APK requirements (100% local-first).
- **Consequences:** Code hygiene must be strictly enforced via code reviews and linting rather than compiler module barriers.

### DEC-008: Local Search & Indexing Engine (Room FTS4 Virtual Table)
- **Status:** **FROZEN**
- **Date:** 2026-10-06
- **Decision:** Implement local search using an **FTS4 virtual table (`documents_fts`) integrated into Room SQLite**, indexed over document titles, extracted OCR text, category names, notes, and tags.
- **Reason:** SQLite FTS4 provides sub-25ms full-text matching across libraries with up to 10,000 documents with zero external dependencies, zero cloud communication, and zero memory overhead.
- **Alternatives Considered:**
  - External search libraries (Lucene/ObjectBox): Rejected due to binary bloat and JNI maintenance.
  - Standard SQL `LIKE '%query%'` queries: Rejected due to table scans and poor multiline OCR search performance.
- **Consequences:** Database migrations must carefully manage FTS virtual table synchronization triggers.

### DEC-009: 4-Tier File Storage Taxonomy & Immutability Guarantee
- **Status:** **FROZEN**
- **Date:** 2026-10-06
- **Decision:** Enforce a strict 4-tier storage taxonomy:
  1. **Tier 1 (Original User Files):** Immutable source files referenced via persistable SAF URIs. Never modified, overwritten, or relocated.
  2. **Tier 2 (Derived Output Files):** User-exported files written to `Documents/Zenvora/` with collision-safe naming (`Name (1).pdf`).
  3. **Tier 3 (Temporary Workspace Files):** Intermediate processing files stored in `context.cacheDir/temp/`, cleaned immediately on completion.
  4. **Tier 4 (Cached Visual Assets):** Thumbnail bitmaps stored in `context.cacheDir/thumbnails/`, safely evictable by OS.
- **Reason:** Ensures absolute user data preservation, compliance with Android Storage Access Framework (SAF), and zero storage leaks.
- **Alternatives Considered:**
  - In-place file modification: Rejected due to destructive risk to original documents.
  - Storing all document content in SQLite BLOBs: Rejected due to CursorWindow limits and database bloat.
- **Consequences:** Document operations must create fresh derived copies rather than modifying sources.

### DEC-010: Processing Pipeline Bifurcation
- **Status:** **FROZEN**
- **Date:** 2026-10-06
- **Decision:** Structurally separate document processing into two distinct architectural tracks:
  1. **AI Ingestion Track (Asynchronous):** Import → Validation → Thumbnail → Background OCR → Categorization → Smart Naming → S08 Review Modal.
  2. **Deterministic Utility Track (Synchronous / Direct):** Target-KB Compression, Image-to-PDF, PDF-to-Image, PDF Merge/Split/Rotate executed directly on `Dispatchers.IO` without OCR overhead.
- **Reason:** Deterministic tools require instant execution without triggering heavy AI pipelines. Users merging PDFs should not wait for OCR or classification.
- **Alternatives Considered:** Unified pipeline where all files undergo OCR: Rejected due to unnecessary battery and compute drain.

### DEC-011: Compose UI Architecture & Unidirectional Data Flow (UDF)
- **Status:** **FROZEN**
- **Date:** 2026-10-06
- **Decision:** All Compose screens must strictly implement Unidirectional Data Flow:
  - ViewModel exposes a single, immutable `StateFlow<ScreenState>`.
  - UI emits one-way `ScreenEvent` actions to ViewModel.
  - Single-fire events (toasts, navigation) emitted via `Channel<ScreenEffect>`.
  - Composables contain zero business logic and zero direct repository calls.
- **Reason:** Eliminates state desynchronization, simplifies Compose state hoisting, and ensures 100% ViewModel testability.
- **Alternatives Considered:** Multiple independent `StateFlow` primitives per screen: Rejected due to race conditions and inconsistent UI frames.

### DEC-012: Design Tokens & Tactile Visual Contract
- **Status:** **FROZEN**
- **Date:** 2026-10-06
- **Decision:** Freeze design tokens to a calm, professional Slate palette (`ZenvoraColors`), typography hierarchy (`ZenvoraTypography`), 8dp-grid spacing (`ZenvoraSpacing`), and frosted glass modifiers (`Modifier.zenvoraGlass()`). Pre-API 31 devices automatically fall back to semi-transparent solid surfaces without crashing.
- **Reason:** Upholds product positioning ("Documents, understood." / calm, trustworthy, professional) while eliminating generic purple AI gradients and visual clutter.
- **Alternatives Considered:** Generic Material 3 theme defaults: Rejected because default M3 lacks tactile document elegance and distinctive visual polish.

### DEC-013: Unified Error Classification Model
- **Status:** **FROZEN**
- **Date:** 2026-10-06
- **Decision:** Model all domain and infrastructure errors via a sealed hierarchy `ZenvoraError` (e.g., `FileNotFound`, `CorruptPdf`, `OcrEngineUnavailable`, `TargetKbUnreachable`, `OutOfMemoryRisk`), mapped in presentation to human-friendly `UserFacingError` strings and actionable remediation steps.
- **Reason:** Prevents technical stack traces and cryptographic jargon from leaking into user UI while preserving actionable recovery paths.
- **Alternatives Considered:** Throwing standard Java/Kotlin exceptions to UI: Rejected due to unhandled crash risks and terrible UX.

### DEC-014: Zero-PII Logging & Security Invariants
- **Status:** **FROZEN**
- **Date:** 2026-10-06
- **Decision:** Release builds will have all `Timber`/`Log` calls stripped via ProGuard/R8. Debug builds must never log document filenames, paths, OCR text content, or personal identifiers.
- **Reason:** Guarantee absolute user document privacy. Zenvora is a 100% offline, local-first product where personal data must never leave the execution sandbox or appear in logcat.
- **Alternatives Considered:** Custom logging filters: Rejected in release builds because ProGuard bytecode elimination is the only tamper-proof guarantee.

### DEC-015: Memory-Safe Streaming & Subsampling Strategy
- **Status:** **FROZEN**
- **Date:** 2026-10-06
- **Decision:** All large PDF and high-resolution image rendering must use streaming lazy rendering (one active page in memory) and power-of-two `inSampleSize` bitmap decoding. Peak memory allocation is strictly bounded to < 35 MB on mid-range devices.
- **Reason:** Prevents Android `OutOfMemoryError` crashes when processing 100+ page PDFs or 50MP smartphone camera scans.
- **Alternatives Considered:** Loading entire PDF page trees into memory: Rejected due to instant OOM crashes on 50+ page documents.

### DEC-016: Dual-Parameter Binary Search Compression
- **Status:** **FROZEN**
- **Date:** 2026-10-06
- **Decision:** Target-KB image compression (F08, F09) must employ a 2-stage binary search algorithm: Stage 1 searches JPEG compression quality (10%–95%); Stage 2 performs dimension downscaling (50%–100%) if quality reduction alone fails to meet the target byte budget.
- **Reason:** Spike **SPK-003** demonstrated 100% success rate meeting strict government upload thresholds (20KB, 50KB, 100KB, 200KB, 500KB) in < 185ms while preserving optimal legibility.
- **Alternatives Considered:** Pure quality-only compression: Rejected because large megapixel images cannot reach sub-50KB limits on quality reduction alone.

### DEC-017: Document Classification Taxonomy & Deterministic Fallback
- **Status:** **FROZEN**
- **Date:** 2026-10-06
- **Decision:** Establish a frozen 9-category taxonomy (`IDENTITY`, `EDUCATION`, `FINANCE`, `MEDICAL`, `GOVERNMENT`, `WORK`, `BILLS`, `RECEIPTS`, `OTHER`). Classification utilizes on-device keyword and regex pattern matching against OCR text, with immediate fallback to `OTHER` if confidence is < 0.65. User manual corrections are permanently persisted.
- **Reason:** Provides reliable, zero-cloud classification that functions instantaneously offline and never blocks the user.
- **Alternatives Considered:** On-device BERT/LLM NLP models: Rejected due to large APK size (>50MB) and excessive RAM consumption on low-end devices.

### DEC-018: Smart Naming Engine & Normalization Contract
- **Status:** **FROZEN**
- **Date:** 2026-10-06
- **Decision:** Smart filename suggestions follow the deterministic pattern `[Category]_[Subject]_[Date].ext`, sanitized against invalid filesystem characters (`/ \ : * ? " < > |`), truncated to 64 characters, and presented in the S08 Review Modal for mandatory user confirmation.
- **Reason:** Gives documents immediate structural order while guaranteeing original files are never silently renamed without explicit user approval.
- **Alternatives Considered:** Automatic silent renaming on import: Rejected due to violating user trust and storage immutability invariants.

### DEC-019: Jetpack Compose Navigation Architecture
- **Status:** **FROZEN**
- **Date:** 2026-10-06
- **Decision:** Implement navigation using Jetpack Navigation Compose with sealed class route definitions (`Screen.Home`, `Screen.Documents`, `Screen.Tools`, `Screen.Settings`, `Screen.DocumentDetail(id)`).
- **Reason:** Standardized, official Android navigation with full Compose transition support, back-stack management, and type-safe argument passing.
- **Alternatives Considered:** Third-party navigation libraries (Voyager/Decompose): Rejected to maintain zero unnecessary dependencies.

### DEC-020: Asynchronous Concurrency & Thread Dispatching
- **Status:** **FROZEN**
- **Date:** 2026-10-06
- **Decision:** Enforce structured coroutines with strict dispatcher governance:
  - Main Thread (`Dispatchers.Main`): Exclusively for Compose rendering and ViewModel state updates. Zero I/O or CPU operations permitted.
  - I/O Thread (`Dispatchers.IO`): All Room database queries, SAF file streaming, and disk cache reads/writes.
  - Computation Thread (`Dispatchers.Default`): ML Kit OCR processing, bitmap downscaling/compression, PDF rendering, and string normalization.
  - Background Persistence: `WorkManager` for non-urgent thumbnail pre-generation and temporary cache cleanup.
- **Reason:** Eliminates UI thread jank, guarantees 60fps scrolling, and complies with Android ANR prevention standards.
- **Alternatives Considered:** Unscoped global coroutines (`GlobalScope`): Strictly forbidden due to memory leaks and uncatchable exceptions.
