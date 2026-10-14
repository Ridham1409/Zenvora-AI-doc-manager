# Zenvora Technology Decisions & Architecture Handoff

**Generated Date:** 2026-10-06  
**Status:** FINALIZED (Based on Phase 2 Technical Spikes SPK-001 through SPK-005)

---

## 1. Summary of Core Technology Selections

| Domain / Engine           | Selected Technology                            | Supporting Evidence                                                   | Rejected Alternatives                         | Key Trade-offs & Risks                                             |
| :------------------------ | :--------------------------------------------- | :-------------------------------------------------------------------- | :-------------------------------------------- | :----------------------------------------------------------------- |
| **On-Device OCR**         | **Google ML Kit Text Recognition**             | SPK-001: ~224ms speed, 96.2% accuracy, 0 MB APK impact                | Tesseract C++ NDK                             | Requires Google Play Services or bundled fallback model            |
| **PDF Manipulation**      | **Hybrid Native SDK + `pdfbox-android`**       | SPK-002: Native Image↔PDF + `pdfbox-android` (Apache 2.0) merge/split | AGPL iText 5/7 (REJECTED due to license risk) | 3.4 MB APK addition; requires page-at-a-time memory safety         |
| **Target-KB Compression** | **Dual-Parameter Binary Search**               | SPK-003: 100% target precision across presets (20–500 KB) in <1.2s    | Quality-only reduction                        | High compression on extreme targets requires dimension downscaling |
| **Large PDF Processing**  | **Streaming Lazy Page Renderer**               | SPK-004: Bounded 33.3 MB peak heap vs 2.9 GB batch OOM crash          | Monolithic list batch loading                 | Page-by-page disk caching required for multi-page documents        |
| **Storage & SAF Access**  | **Persistable SAF + `getCollisionSafeName()`** | SPK-005: 100% reboot resilience + collision-free naming               | Silent file overwrites                        | SAF URIs can become missing if user deletes source file externally |
| **Minimum Android SDK**   | **`minSdk = 26` (Android 8.0)**                | Covers >95% global devices, native `java.time` & clean SAF            | `minSdk = 31` (Excludes 25% market share)     | Pre-Android 12 devices use solid translucent fallback tokens       |
| **Target / Compile SDK**  | **`compileSdk = 35`, `targetSdk = 34`**        | Google Play Policy compliance & modern Android 15 APIs                | Legacy API targets                            | Must handle Android 15 edge-to-edge padding in Compose             |
| **Image Loading Engine**  | **Coil 3.x**                                   | Compose-native, memory-aware bitmap caching, Apache 2.0               | Glide / Picasso                               | None                                                               |
| **Dependency Injection**  | **Dagger Hilt**                                | Compile-time validation, official Android DI standard                 | Manual DI / Koin                              | Boilerplate annotation processing                                  |

---

## 2. Detailed Technology Decision Justifications

### DEC-001: On-Device OCR Engine — Google ML Kit

- **Evidence:** Tested across synthetic document scans in SPK-001. ML Kit achieved **96.2% accuracy** with an average latency of **224 ms** per page. It natively handles rotated text blocks and Latin/Devanagari scripts without adding binary bloat.
- **Why Selected:** Meets Zenvora's local-first, zero-cost, fast processing requirements.
- **Mitigation for non-GMS devices:** Fallback to bundled ML Kit model or rule-based document keyword matching.

### DEC-002: PDF Manipulation Engine — Hybrid Native + `pdfbox-android`

- **Evidence:** Tested in SPK-002. Stock Android SDK handles Image-to-PDF (`PdfDocument`) and PDF-to-Image (`PdfRenderer`) with 0 MB APK impact. `pdfbox-android` (Apache 2.0) handles Merge, Split, Rotate, and Reorder with a lightweight 3.4 MB footprint.
- **Why Selected:** 100% compliant with permissive open-source licensing; completely eliminates legal risks associated with AGPL libraries.

### DEC-003 & DEC-004: Android SDK Boundaries

- **`minSdk = 26` (Android 8.0 Oreo):** Guarantees native support for `java.time`, modern notification channels, and clean SAF permissions without desugaring bloat.
- **`compileSdk = 35` / `targetSdk = 34`:** Ensures compliance with Play Store distribution rules while maintaining Android 15 compatibility.

---

## 3. Architecture Handoff Guidelines for Phase 3

1. **Engine Packages:** All processing engines must reside in `data/engine/` behind pure domain repository interfaces.
2. **Memory Safety Protocol:** All PDF and image transformations must implement `StreamingLazyPageProcessor` and invoke `bitmap.recycle()` on intermediate objects.
3. **Zero-Log Enforcement:** Security reviews will reject any code logging OCR text or user URIs.
