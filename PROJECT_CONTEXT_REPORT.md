# Zenvora Project Context Report

**Generated Date:** 2026-10-06  
**Role:** Lead Project Orchestrator  
**Status:** Ingestion & Context Analysis Phase Complete (No code/UI implemented)

---

## 1. Executive Understanding

**Zenvora** is a privacy-first, local-first Android mobile application designed to act as an intelligent "smart home for documents." It unifies document organization, on-device OCR/text extraction, smart document classification, local search, and essential file utilities (PDF processing, target-KB image compression, image resizing, and government upload preparation) into a single, cohesive, premium mobile experience.

### Core Value Proposition
- **"Find. Understand. Organize. Transform."**
- Replaces scattered utility apps, cluttered file managers, and cloud-dependent tools with a single, calm, fast, and privacy-focused local workspace.
- Addresses the common frustration of students, professionals, and job/government portal applicants who need to quickly manage, search, convert, and compress sensitive documents under strict file size/dimension constraints without uploading their private data to third-party servers.

---

## 2. Product Architecture Understanding

### Product Positioning
Zenvora is an **AI-powered Document Manager first**, supported by built-in PDF and Image utilities. It is not merely a PDF editor or a file compression utility.

### Primary Mental Model
- **"My documents have a smart home."**

### Core Principles
1. **Local-First:** All core document storage, metadata indexing, search, OCR, classification, and file transformations execute strictly on-device. V1 requires **zero backend**, zero cloud storage, zero mandatory user accounts, and zero paid AI APIs.
2. **Privacy-First:** User documents (IDs, marksheets, contracts, bills, certificates) contain highly sensitive personal data. Document contents, OCR text, and private file paths must never be logged or transmitted externally without explicit user consent.
3. **Premium Simplicity:** Clean, uncluttered UI inspired by high-end design principles (fluid motion, generous whitespace, clear typography, restrained surfaces, purposeful glassmorphism).
4. **Truthful AI:** AI/ML features (OCR, categorization, title suggestions) must expose uncertainty. Low-confidence classifications prompt the user for confirmation rather than presenting guesses as fact.
5. **Reliable & Deterministic Utilities:** Image resizing, target-KB compression, PDF page rotation/reordering/merging/splitting rely on deterministic local algorithms—not AI/ML.
6. **Zero/Minimal Maintenance:** Designed for zero backend operational cost and long-term stability.

---

## 3. MVP Scope vs. Non-Goals

### Included in MVP (V1)
- **Import & Local Library:** Import PDFs, images, and scans via native Android pickers into a local document library.
- **Organization & Categories:** Smart document categorization (Identity, Education, Finance, Business, Government, Certificate, Receipt, Other), recent documents, favorites, and manual category overrides.
- **OCR & Smart Naming:** On-device OCR text extraction, human-readable filename suggestions based on document content, confidence scoring, and user confirmation flow.
- **Local Search:** Fast local search across filenames, categories, and extracted OCR text.
- **PDF Utilities:**
  - Image to PDF (single/multiple images to PDF with page ordering).
  - PDF to Image (extract pages to images).
  - PDF Merge, Split, Rotate, Page Reorder (where technically reliable).
- **Image Utilities:**
  - Target-KB Image Compression (compress image to fit under target size: 20 KB, 50 KB, 100 KB, 200 KB, 500 KB, or custom KB).
  - Image Resize (custom dimensions & aspect-ratio control).
- **Government Upload Presets:** Dedicated shortcuts for strict file-size/dimension portal requirements.
- **Export & Storage:** Save output files to device storage or share via native Android share sheet. Original files are preserved (never silently overwritten or destroyed).
- **UI & States:** Light and Dark themes, with explicit Loading, Empty, Success, Error, Processing, and Permission-Denied states across all screens.

### Explicitly Excluded from MVP (Non-Goals)
- Mandatory User Accounts / Sign-in.
- Firebase Backend or Custom Backend Infrastructure.
- Cloud Document Synchronization / Cloud Storage.
- Paid Cloud AI APIs (OpenAI, Claude, Google Cloud Vision, etc.).
- Guaranteed 100% AI Recognition (must degrade gracefully to manual entry).
- Desktop-grade PDF Editor (text editing inside PDF streams, PDF reflow).
- PDF-to-Word Conversion (post-MVP feature; requires complex unvalidated local libraries).
- Aggressive/Intrusive Interstitial Ads during document processing or output retrieval.

---

## 4. Feature Map

| Feature ID | Feature Name | Core Functionality | Acceptance Criteria |
| :--- | :--- | :--- | :--- |
| **F01** | Import Document | Import single/multiple files or images using native Android file/photo pickers. | File imported cleanly without cloud upload; processing feedback shown; original preserved. |
| **F02** | Smart Classification | Analyze extracted text & visual cues to assign category (Identity, Education, Finance, etc.). | Low confidence prompts user for confirmation; category can be edited; zero debug logging of sensitive text. |
| **F03** | Smart Filename | Suggest human-readable file name based on document type & metadata. | Editable before saving; handles collisions safely (`name_1.pdf`); no destructive overwrite. |
| **F04** | Local Search | Search library by filename, category, and extracted OCR text. | Fast on-device search; handles empty search gracefully; respects document security/access. |
| **F05** | Image to PDF | Combine 1 or more images into a single PDF document. | Predictable page order; output can be saved/shared; invalid/corrupt images trigger clear error. |
| **F06** | PDF to Image | Render selected or all PDF pages into images (JPG/PNG). | Deterministic naming; large PDFs processed asynchronously without freezing UI thread. |
| **F07** | PDF Manipulations | Merge multiple PDFs, split pages, rotate pages, reorder pages. | Original preserved; corrupt or password-protected PDFs fail safely with clear feedback. |
| **F08** | Target KB Compression | Iteratively compress image parameters to fit strictly at or below target size (e.g. 50 KB). | Final size <= target KB where technically feasible; handles extreme targets gracefully; preserves max quality. |
| **F09** | Image Resize | Scale image dimensions by preset or custom width/height. | Aspect ratio toggle supported; preview output size before saving; original preserved. |
| **F10** | Government Presets | Portal-focused compression shortcuts (20/50/100/200/500 KB). | Fast preset selection; explicit warning that user must verify portal requirements. |

---

## 5. User Flow Map

```mermaid
flowchart TD
    AppLaunch([App Launch]) --> FirstLaunchCheck{First Launch?}
    FirstLaunchCheck -- Yes --> ValueProp[Brief Value Proposition] --> StoragePermission[Request Permission on Demand] --> HomeScreen
    FirstLaunchCheck -- No --> HomeScreen[Home Screen]

    subgraph Primary Workspace
        HomeScreen --> SearchBar[Local Search]
        HomeScreen --> RecentDocs[Recent & Favorite Documents]
        HomeScreen --> QuickTools[Quick Action Shortcuts]
        HomeScreen --> NavDocs[Documents Tab]
        HomeScreen --> NavTools[Tools Tab]
        HomeScreen --> NavSettings[Settings Tab]
    end

    subgraph Document Import Flow
        HomeScreen --> FABAdd[+ Import Document]
        FABAdd --> FilePicker[Android Picker / Camera]
        FilePicker --> ProcessingScreen[Processing State & OCR Engine]
        ProcessingScreen --> ClassificationReview[Classification & Naming Review]
        ClassificationReview -- Confirm / Edit --> SaveDoc[Save Local Metadata & Index]
        SaveDoc --> DocDetailScreen[Document Detail Screen]
    end

    subgraph Tool Workflows
        NavTools --> TargetKBTool[Target KB Compression]
        TargetKBTool --> SelectImage[Select Image] --> SetTargetKB[Set Target KB e.g. 50KB] --> ExecCompress[Run Binary Search Compression] --> PreviewOutput[Preview Output Size & Quality] --> SaveShare[Save / Share]

        NavTools --> Img2PdfTool[Image to PDF]
        Img2PdfTool --> SelectImages[Select Multiple Images] --> ReorderPages[Drag & Reorder Pages] --> CreatePdf[Generate PDF] --> PreviewPdf[Preview PDF] --> SaveShare
    end
```

---

## 6. UI/UX Understanding & Design System

### UI Philosophy
- **Style:** Calm, minimal, tactile, and highly polished. Inspired by Apple-level simplicity without cloning iOS.
- **Restrained Glassmorphism:** Purposeful use of translucent surfaces for floating bottom bars, bottom sheets, and overlays. Glass must never compromise text legibility or contrast.
- **Anti-Patterns to Avoid:** Generic AI purple/pink gradients, cluttered dashboards, excessive cards, emoji-heavy navigation, unnecessary rounded containers, and intrusive decorative shadows.
- **Theme Support:** Full Light Mode and Dark Mode support.

### Screen Hierarchy
1. **S01 Home:** Command center — greeting, document count summary, search bar, quick tool actions, categories, recent/favorite documents.
2. **S02 Documents:** Complete document library — filters (All, Recent, Favorites, Categories), sorting, and search.
3. **S03 Document Detail:** Full preview, concise metadata, actions (Open, Share, Rename, Favorite, Change Category, Delete).
4. **S04 Tools:** Tool catalog grouped by intent (PDF Tools vs Image Tools vs Government Presets).
5. **S05 Target KB Compressor:** Step-by-step target compression workflow.
6. **S06 Image to PDF:** Image selection, page reordering grid, PDF creation preview.
7. **S07 Processing Screen:** Progress indicator with clear operation context and cancel option.
8. **S08 Classification Review Screen:** Interactive card presenting suggested category & title with confidence level, allowing instant user correction.
9. **S09 Settings:** Theme toggles, default save options, privacy disclosure, permission status, Pro upgrade details, About.

---

## 7. Technical Architecture Understanding

### System Layers
`UI (Jetpack Compose) -> ViewModel / Presentation -> Domain / Use Cases -> Repository Layer -> Local Engine (Room DB / Local File Storage / On-Device OCR / PDF-Image Native Engines)`

### Structure Overview
```
d:/Development and Ideas/APP Idea/Zenvora — AI Document Manager/
├── README.md
├── CHANGELOG.md
├── MANIFEST.json
├── PROJECT_CONTEXT_REPORT.md
├── docs/
│   ├── PRODUCT_VISION.md
│   ├── PRD.md
│   ├── FEATURE_SPECIFICATION.md
│   ├── USER_FLOWS.md
│   ├── INFORMATION_ARCHITECTURE.md
│   ├── UI_UX_SPECIFICATION.md
│   ├── DESIGN_SYSTEM.md
│   ├── SCREEN_SPECIFICATIONS.md
│   ├── TECHNICAL_ARCHITECTURE.md
│   ├── AI_ML_ARCHITECTURE.md
│   ├── DATA_MODEL.md
│   ├── SECURITY_PRIVACY.md
│   ├── PERFORMANCE.md
│   ├── MONETIZATION.md
│   ├── ERROR_EDGE_CASES.md
│   ├── TESTING_QA.md
│   ├── RELEASE_CHECKLIST.md
│   ├── ROADMAP.md
│   └── Zenvora_PRD_v1.pdf
├── repos/
│   ├── code-review-graph/       (AST Code Knowledge Graph & Review MCP)
│   ├── superpowers-main/        (Agentic TDD & Subagent Workflow Framework)
│   └── ui-ux-pro-max-skill/     (UI/UX Design Intelligence & Reasoning Rules)
└── .agents/
    └── skills/README.md
```

### Local Data Engine & Storage Strategy
- **Database:** Room (SQLite) for storing metadata, category mapping, search indices, and extracted text snippets.
- **Storage:** Scoped Storage / MediaStore / App-private directory for temporary caches. Originals are read via SAF (Storage Access Framework) URIs; processed outputs are saved to standard user directories (`Documents/Zenvora`, `Pictures/Zenvora`).
- **Memory & Async Execution:** Heavy PDF rendering and iterative image compression must run off the main thread (Kotlin Coroutines + Dispatchers.Default/IO) with progress reporting.

---

## 8. AI/ML Architecture Understanding

### On-Device AI Pipeline
`Input Image/PDF -> Preprocessing (Deskew/Grayscale/Thresholding) -> On-Device OCR -> Text Extraction -> Keyword/Heuristic & Local Classifier -> Category & Title Suggestion -> Confidence Check -> User Verification`

### Strategy & Guidelines
- **OCR Engine:** On-device OCR (e.g. Google ML Kit Text Recognition on-device API or Tesseract C++ NDK).
- **Categorization Engine:** Rule-based keyword matching combined with text feature extraction for 8 categories (Identity, Education, Finance, Business, Government, Certificate, Receipt, Other).
- **Confidence Thresholding:**
  - High Confidence (>0.85): Category auto-assigned, title auto-suggested, saved with subtle notification.
  - Low/Medium Confidence (<=0.85): User presented with S08 Classification Review screen to confirm or select manually.
- **Zero Cloud Egress:** Zero raw document text or images are sent to any remote server for classification or OCR.

---

## 9. Reference Repository Analysis

| Repository Name | Purpose | License | Key Components | Zenvora Applicability | Risks / Limitations | Recommendation |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **`code-review-graph`** | AST Code Knowledge Graph, impact analysis, blast-radius queries via Tree-sitter + SQLite over MCP. | MIT | Multi-language AST parser, SQLite graph DB, impact score engine. | Dev/CI tooling: keeps codebase clean, analyzes refactoring blast radius during Zenvora development. | Python 3.10+ tool; not for Android runtime. | Use as development & agent code review tool during building. |
| **`superpowers-main`** | Agentic software development methodology (TDD, subagents, worktrees, planning, debugging). | MIT | Workflow skills (brainstorming, writing-plans, TDD, debugging, worktrees). | Project orchestration: enforces disciplined TDD and task breakdown during Zenvora development. | Meta-framework for agents; not application code. | Adopt as primary development workflow methodology. |
| **`ui-ux-pro-max-skill`** | Design system generator & design intelligence dataset (192 rules, 79 UI styles, color palettes, Compose/Flutter guidelines). | MIT | Search scripts, style dataset, Compose UI guidelines, color & typography pairings. | Design inspiration & Jetpack Compose UI architecture guidance for Zenvora's glass/soft UI look. | Data & search CLI; not direct Kotlin UI component library code. | Primary UI design system reference for screen & component creation. |

---

## 10. PDF Documentation Analysis

### File: `docs/Zenvora_PRD_v1.pdf`
- **Pages:** 6 pages (Version 1.0 — Foundation / MVP Specification).
- **Content:** Product overview, problem statement, vision, target users, 6 core principles, 15 MVP capabilities, detailed sections on Smart Management, Smart Search, PDF Tools, Image Tools, Government Upload Mode, UX/UI Direction, Information Architecture, Security/Privacy, Monetization, Non-Goals (8 items), Quality Requirements, MVP Success Criteria, Future Roadmap, Definition of Done, and Recommended Documentation Matrix.
- **Contribution:** Serves as the formal PDF PRD baseline created for stakeholder distribution.
- **Consistency with Markdown:** 100% aligned in scope and principles with `docs/PRD.md` and the 17 other specification files in `docs/`.

---

## 11. Security & Privacy Requirements

1. **Local File Integrity:** Originals must never be overwritten, modified, or deleted without explicit user confirmation.
2. **Sensitive Data Protection:** Documents will contain sensitive Personal Identifiable Information (PII) such as Social Security Numbers, Passport/ID numbers, bank details, and tax records.
3. **Logging Restriction:** Extracted OCR text, document filenames, URIs, and user metadata MUST NEVER be written to `Logcat`, crash reports, or debug logs.
4. **Cache & Temp File Hygiene:** Temporary bitmap buffers, uncompressed byte streams, and intermediate PDF pages must be purged immediately after an operation completes or fails.
5. **Least Privilege Permissions:** Request runtime permissions only when needed (e.g. Camera permission only when taking a photo; use system Storage Access Framework / Photo Picker to avoid broad read/write storage permissions where possible on modern Android versions).

---

## 12. Performance & Technical Edge Case Risks

1. **Target-KB Compression Quality Tradeoff (F08):**
   - *Risk:* If a user requests a 100 MB high-res photo to be compressed under 20 KB, simple JPEG quality reduction will fail or produce an illegible blob.
   - *Mitigation:* Iterative parameter search must dynamically scale image dimensions (downsampling resolution) alongside JPEG quality reduction, stopping when dimensions reach a minimum readable threshold.
2. **Memory Overheads with Large PDFs (F05, F06, F07):**
   - *Risk:* Loading multi-page high-DPI PDFs into memory as Bitmaps can trigger `OutOfMemoryError` (OOM) on low-end Android devices.
   - *Mitigation:* Process pages lazily one by one; use disk-backed streams rather than loading all page bitmaps into RAM simultaneously.
3. **Android API Glassmorphism Compatibility:**
   - *Risk:* Hardware blur (`RenderEffect.createBlurEffect`) is only available on Android 12+ (API 31+). On older Android versions (API 26-30), attempting hardware blur will crash or degrade performance.
   - *Mitigation:* Implement a clean fallback design using semi-transparent solid tokens (`Color.Surface.copy(alpha=0.85f)`) for pre-API 31 devices.

---

## 13. Cross-Document Consistency Check & Conflicts

1. **OCR Engine Dependency (Spec Ambiguity):**
   - `AI_ML_ARCHITECTURE.md` calls for selecting an on-device OCR engine after feasibility testing. `PRD.md` specifies zero cost and offline capability.
   - *Analysis:* On-device Google ML Kit Text Recognition is free and offline, but relies on Google Play Services (or bundled model ~5MB). Pure offline C++ Tesseract requires native NDK binaries (~15MB per language). This choice needs owner alignment.
2. **PDF Engine Libraries (Technical Architecture vs License Policy):**
   - `TECHNICAL_ARCHITECTURE.md` requires strict license verification before adding libraries.
   - *Analysis:* Standard Android SDK `PdfDocument` can write Bitmaps into PDF pages natively (Image-to-PDF). Android `PdfRenderer` can convert PDF pages to Bitmaps (PDF-to-Image). However, PDF Merge/Split/Rotate are not supported by stock Android SDK. An Apache 2.0 library like `pdfbox-android` or native pdfium wrapper must be chosen over AGPL libraries like iText 5/7.
3. **Target Minimum Android SDK Version:**
   - `PRD.md` and `TECHNICAL_ARCHITECTURE.md` specify Android, but do not state `minSdk` (e.g., API 24 vs API 26).

---

## 14. Missing Information

1. **Target Android Version (`minSdk` & `targetSdk`):** Recommended target: `minSdk = 26` (Android 8.0) and `targetSdk = 34` (Android 14) to balance modern API access and market reach.
2. **Primary Development Language & UI Framework:** Kotlin + Jetpack Compose is implied by modern Android design standards, but needs formal confirmation.
3. **Selected Third-Party Libraries:** Final choice for PDF manipulation (`pdfbox-android` vs native PDFium) and local OCR (`ML Kit On-Device` vs `Tesseract`).

---

## 15. Questions Requiring Owner Decision

1. **Tech Stack Confirmation:** Confirm Kotlin + Jetpack Compose + Room Database + Coroutines/Flow for Zenvora Android app codebase.
2. **Minimum Supported Android Version:** Confirm `minSdk` (Recommend API 26 / Android 8.0+).
3. **On-Device OCR Engine Choice:**
   - *Option A (Recommended):* Google ML Kit Text Recognition (On-Device). Pros: Zero binary size overhead, extremely fast, high accuracy for mobile scans. Cons: Requires Google Play Services on device.
   - *Option B:* Tesseract OCR (via NDK/C++). Pros: 100% standalone on AOSP devices without Google Play. Cons: Increases APK size (~15-20MB per language pack), slower on mobile CPU.
4. **PDF Utility Engine Choice:** Confirm `pdfbox-android` (Apache 2.0) or native PDFium binding for PDF Merge/Split/Rotate operations.

---

## 16. Recommended Development Order

```
Phase 0: Project Setup & Baseline Architecture (No UI code)
  ├── Initialize Android Project structure (Kotlin, Jetpack Compose, Room, Hilt/Koin)
  └── Establish Design System Tokens (Color, Typography, Spacing, Surface Elevation, Fallback Glass)

Phase 1: Local Data & Engine Layer
  ├── Database schema (Room DB for Documents, Categories, Extracted Metadata)
  ├── File access repository (Storage Access Framework, App-private Cache Manager)
  └── Deterministic File Engines:
        - Target-KB Image Compression Engine (Binary Search Quality & Dimension Scaler)
        - Image Resize Engine
        - Image-to-PDF & PDF-to-Image Engine
        - PDF Merge/Split/Rotate Engine

Phase 2: Local AI / OCR & Classification Engine
  ├── On-Device OCR Pipeline Integration
  ├── Smart Classification Rules & Keyword Heuristics Engine
  └── Confidence Scoring & Title Generator Engine

Phase 3: Core UI & Screen Implementation
  ├── S01 Home Screen & Search Engine Integration
  ├── S02 Documents Library & Filter/Sort Components
  ├── S03 Document Detail Screen
  ├── S04 Tools Catalog & S05 Target KB Compression Screen & S06 Image-to-PDF Screen
  ├── S07 Processing Screen & S08 Classification Review Modal
  └── S09 Settings Screen & Theme Toggles

Phase 4: QA, Edge Cases, Security & Performance Hardening
  ├── Large File / Low Memory Testing & Error Handling
  ├── Permission Denial Recovery & Storage Cleanup Audits
  └── Zero-Log Security Audit & Release Build Checklist Validation
```
