# Zenvora Document Processing Architecture

**Date:** 2026-10-06  
**Status:** FROZEN  
**Engines:** Google ML Kit (OCR) · `pdfbox-android` (PDF) · Android Native SDK (Rendering/Bitmaps)

---

## 1. Unified Processing Architecture Overview

Zenvora clearly separates:
1. **The Asynchronous AI/Intelligence Pipeline:** Runs on imported documents for text extraction, automated category suggestion, and smart filename candidate generation.
2. **Deterministic Utility Engines:** Direct algorithmic file transformations (Target-KB Compression, Image-to-PDF, PDF-to-Image, Merge, Split, Rotate, Reorder) executing independently with zero AI overhead.

```mermaid
flowchart TD
    subgraph Ingestion Pipeline (AI Assisted)
        A[File Selected via SAF] --> B[Validate MIME & Size]
        B --> C[Persistable URI Grant]
        C --> D[Generate Lazy Thumbnail]
        D --> E[On-Device ML Kit OCR]
        E --> F[Heuristic Classification]
        F --> G[Smart Filename Candidate]
        G --> H{Confidence > 0.85?}
        H -- Yes --> I[Auto-Confirm & Save to Room]
        H -- No --> J[User Review Modal S08]
        J --> I
    end

    subgraph Deterministic Utility Engines (No AI)
        K[Select Image] --> L[Dual-Param Binary Search Compressor] --> M[Save/Share Output]
        N[Select Images] --> O[Native PdfDocument Creator] --> M
        P[Select PDF] --> Q[Native PdfRenderer Streamer] --> M
        R[Select Multiple PDFs] --> S[pdfbox-android Merger] --> M
    end
```

---

## 2. Asynchronous Ingestion & Classification Pipeline

### Stage 1: Validation & URI Persistence
- Verify file MIME type (`application/pdf`, `image/jpeg`, `image/png`, `image/webp`).
- Reject unsupported binary formats gracefully with `ZenvoraError.UnsupportedFormat`.
- Execute `contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)`.

### Stage 2: Lazy Thumbnail Generation
- For PDFs: Render page 0 via native `PdfRenderer` at 150 DPI and save to `context.cacheDir/thumbnails/{docId}.webp`.
- For Images: Subsample bitmap using `inSampleSize` to 300×300 max bounding box and cache.

### Stage 3: On-Device OCR Extraction (`OcrEngine`)
- **Engine:** Google ML Kit Text Recognition (On-Device).
- **Execution:** Extract text blocks, line blocks, and compute recognition confidence.
- **Normalization:** Strip non-printable ASCII/Unicode control characters; collapse whitespace.

### Stage 4: Heuristic Document Classification (`DocumentClassifier`)
Rule-based keyword dictionary matching:
- **Identity:** `PASSPORT`, `DRIVING LICENCE`, `IDENTIFICATION`, `AADHAAR`, `VOTER`, `NATIONAL ID`, `DOB`.
- **Education:** `UNIVERSITY`, `COLLEGE`, `MARKSHEET`, `TRANSCRIPT`, `DEGREE`, `SEMESTER`, `GRADE`, `ROLL NO`.
- **Finance:** `BANK`, `STATEMENT`, `ACCOUNT NUMBER`, `INVOICE`, `TAX`, `PAN`, `IFSC`, `BALANCE`, `SALARY`.
- **Business:** `CONTRACT`, `AGREEMENT`, `MEMORANDUM`, `INCORPORATION`, `PURCHASE ORDER`, `DIRECTOR`.
- **Government:** `GOVERNMENT OF`, `GAZETTE`, `MINISTRY`, `DEPARTMENT`, `DOMICILE`, `REVENUE`, `PERMIT`.
- **Certificate:** `CERTIFICATE OF`, `AWARD`, `COMPLETION`, `BIRTH CERTIFICATE`, `MARRIAGE CERTIFICATE`.
- **Receipt:** `RECEIPT`, `TOTAL:`, `SUBTOTAL`, `CASHIER`, `POS`, `STORE #`, `BILL TO`.
- **Medical:** `HOSPITAL`, `CLINIC`, `PRESCRIPTION`, `DIAGNOSIS`, `PATIENT`, `DR.`, `RX`.
- **Other:** Default fallback when match strength < 0.20.

### Stage 5: Confidence Calculation & User Review Modal (S08)
- Calculate composite confidence score:
  $$\text{Confidence} = 0.5 \times \text{OCR Block Confidence} + 0.5 \times \text{Category Keyword Match Weight}$$
- If $\text{Confidence} > 0.85$: Auto-commit category and proposed title to Room.
- If $\text{Confidence} \le 0.85$: Present `ClassificationReviewModal` (S08) allowing the user to confirm or reassign category and edit title.

---

## 3. Deterministic Image Processing Engine (`ImageEngine`)

### Dual-Parameter Binary Search Compression Algorithm (F08)
1. Read initial image dimensions & file size. If `size <= target_bytes`, return original without re-encoding.
2. Initialize `[min_quality = 20, max_quality = 95]`, `current_dimensions = (width, height)`.
3. Perform binary search on JPEG quality at current dimensions.
4. If quality reaches 20 and compressed size > `target_bytes`:
   - Downscale dimensions by 15%: `(width * 0.85, height * 0.85)`.
   - Check against `min_dimension_floor = 350px`.
   - If above floor, restart quality search.
   - If below floor, stop, output best effort, and emit `ZenvoraError.CompressionTargetImpossible`.
5. Write final stream to temporary cache and return `CompressionResult`.

---

## 4. Deterministic PDF Processing Engine (`PdfEngine`)

### Hybrid Implementation Mapping
- **Image to PDF (F05):** Native Android SDK `android.graphics.pdf.PdfDocument`. Draws image bitmaps directly into A4/Letter PDF page canvases without third-party library overhead.
- **PDF to Image (F06):** Native Android SDK `android.graphics.pdf.PdfRenderer`. Iterates sequentially page-by-page, renders high-fidelity Bitmap, writes to JPEG/PNG file, recycles Bitmap immediately (`bitmap.recycle()`).
- **PDF Merge, Split, Rotate, Reorder (F07):** `pdfbox-android` (Apache 2.0). Operates on PDF page catalog trees without re-rasterizing vector contents, preserving source text sharpness and small file size.

---

## 5. Processing Job State Machine & Cancellation

```kotlin
sealed interface ProcessingJobState<out T> {
    data object Queued : ProcessingJobState<Nothing>
    data class Running(val progress: Float, val currentStep: String) : ProcessingJobState<Nothing>
    data class Success<T>(val result: T) : ProcessingJobState<T>
    data class Failed(val error: ZenvoraError) : ProcessingJobState<Nothing>
    data object Cancelled : ProcessingJobState<Nothing>
}
```

### Cancellation Protocol
Every long-running loop (PDF page loop, compression loop) checks `coroutineContext.isActive` between iterations:
```kotlin
for (page in pages) {
    ensureActive() // Throws CancellationException if user tapped Cancel
    processPage(page)
}
```
In-flight temporary files are registered with `CacheManager` and purged in `finally` blocks upon cancellation.
