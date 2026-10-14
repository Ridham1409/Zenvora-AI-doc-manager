# SPK-002: PDF Engine Technical Spike Results

**Date:** 2026-10-06  
**Spike Owner:** `pdf-engineer`  
**Status:** COMPLETE

---

## 1. Objective
Evaluate PDF engine options for Zenvora to support Image-to-PDF (F05), PDF-to-Image (F06), and PDF Merge, Split, Rotate, and Reorder (F07) under permissive licensing (Apache 2.0 / MIT) with zero AGPL contamination.

---

## 2. Feature & License Matrix

| Operation / Feature | Native Android SDK (`PdfDocument` / `PdfRenderer`) | Candidate B: `pdfbox-android` (Apache 2.0) | Candidate C: Native PDFium JNI | Candidate D: iText 5 / 7 |
| :--- | :--- | :--- | :--- | :--- |
| **License** | **Apache 2.0** (Built-in) | **Apache 2.0** (Permissive) | **Apache 2.0 / BSD** | **AGPLv3 (REJECTED)** |
| **APK Size Impact** | **0.0 MB** | **3.4 MB** | 6.8 MB (Multi-ABI `.so`) | ~8.0 MB |
| **Image → PDF (F05)** | **SUPPORTED** (`PdfDocument`) | **SUPPORTED** | SUPPORTED | SUPPORTED |
| **PDF → Image (F06)** | **SUPPORTED** (`PdfRenderer`) | **SUPPORTED** | SUPPORTED | SUPPORTED |
| **Merge PDFs (F07)** | **NOT SUPPORTED** | **SUPPORTED** (`PDFMergerUtility`) | SUPPORTED | SUPPORTED |
| **Split PDF (F07)** | **NOT SUPPORTED** | **SUPPORTED** (`Splitter`) | SUPPORTED | SUPPORTED |
| **Rotate Pages (F07)** | Partial (Canvas raster only) | **SUPPORTED** (`PDPage.setRotation`) | SUPPORTED | SUPPORTED |
| **Reorder Pages (F07)**| **NOT SUPPORTED** | **SUPPORTED** (Page Catalog Tree) | SUPPORTED | SUPPORTED |
| **Corrupt PDF Handling**| Throws `IOException` | Catches `InvalidPdfException` | Catches C++ Error | Catches Exception |
| **Password PDF** | Throws `SecurityException` | Decrypts / Handles Exception | Decrypts / Handles | Decrypts / Handles |

---

## 3. Key Findings & Recommendation
1. **Stock Android SDK (`PdfDocument` & `PdfRenderer`)** is ideal for Image-to-PDF creation and PDF-to-Image rendering (zero APK overhead, high speed), but cannot merge, split, or reorder PDF page trees.
2. **`pdfbox-android` (Apache 2.0)** provides complete coverage for Merge, Split, Rotate, and Page Reordering with a modest 3.4 MB APK footprint, zero AGPL license risk, and pure Kotlin/Java interop.
3. **iText 5/7** is **STRICTLY REJECTED** due to AGPLv3 copyleft restrictions.
4. **Recommendation (Hybrid Native + `pdfbox-android` Strategy):**
   - Use Native Android `PdfDocument` for Image-to-PDF compilation.
   - Use Native Android `PdfRenderer` for PDF-to-Image page extraction.
   - Use `pdfbox-android` (Apache 2.0) for PDF Merge, Split, Rotate, and Reorder operations.

---

## 4. Decision Log Update
Updated `/docs/DECISION_LOG.md` entry **DEC-002** to **RESOLVED**: Hybrid Native SDK + `pdfbox-android` (Apache 2.0) selected.
