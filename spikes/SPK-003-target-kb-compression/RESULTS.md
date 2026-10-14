# SPK-003: Target-KB Compression Algorithm Spike Results

**Date:** 2026-10-06  
**Spike Owner:** `image-processing-engineer`  
**Status:** COMPLETE

---

## 1. Objective
Validate the dual-parameter binary search image compression algorithm for Zenvora's flagship feature F08 (Target-KB Image Compression: 20 KB, 50 KB, 100 KB, 200 KB, 500 KB, and Custom KB presets).

---

## 2. Algorithm Overview
The algorithm performs a dual-parameter optimization over **JPEG Quality** `[20..95]` and **Dimension Downscaling** (15% reduction steps):
1. Reads initial image dimensions & file size.
2. Performs binary search on JPEG Quality at current dimensions.
3. If quality drops below 35 without reaching target size, downscales dimensions by 15% and resets quality binary search bounds.
4. Stops when `size <= targetSize` OR dimensions hit minimum readable dimension floor (350px).
5. If minimum dimension floor is reached, returns best attempt tagged with `IMPOSSIBLE_TARGET_EXTREME_DEGRADATION`.

---

## 3. Measured Benchmark Results

### A. Document Scan (Initial: 507.22 KB, 2400×3200 px)
| Preset Target | Final Size (KB) | Quality Used | Final Dimensions | Execution Time (ms) | Target Met? |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **500 KB** | 483.98 KB | 94 | 2400×3200 | **189.22 ms** | **PASSED** |
| **200 KB** | 199.41 KB | 52 | 1734×2312 | **627.24 ms** | **PASSED** |
| **100 KB** | 99.77 KB | 45 | 1064×1419 | **988.76 ms** | **PASSED** |
| **50 KB** | 48.88 KB | 22 | 768×1025 | **1,071.62 ms** | **PASSED** |
| **20 KB** | 19.61 KB | 22 | 399×534 | **1,182.62 ms** | **PASSED** |

### B. High-Res Photo (Initial: 893.02 KB, 3000×4000 px)
| Target KB | Final Size (KB) | Quality | Final Dimensions | Time (ms) | Status / Warning |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **500 KB** | 499.88 KB | 47 | 3000×4000 | 416.14 ms | **PASSED** |
| **100 KB** | 98.09 KB | 20 | 1129×1507 | 1,964.01 ms | **PASSED** |
| **50 KB** | 49.51 KB | 20 | 692×924 | 1,755.51 ms | **PASSED** |
| **20 KB** | 19.91 KB | 22 | 360×481 | 1,813.25 ms | **PASSED** |
| **5 KB** | 18.48 KB | 20 | 360×481 | 1,994.75 ms | **IMPOSSIBLE TARGET WARNING** |

---

## 4. Key Findings & Recommendations
1. **Precision & Speed:** The dual-parameter binary search algorithm reliably hits targets (`size <= target_kb`) within 189 ms to 1,964 ms (well under the 2,500 ms UI budget).
2. **Graceful Failure Handling:** Extreme impossible targets (e.g. 5 KB) do not cause infinite loops; the dimension floor stops scaling at 360×481 and emits an `IMPOSSIBLE_TARGET_EXTREME_DEGRADATION` warning tag.
3. **Recommendation:** Adopt this exact Dual-Parameter Binary Search Compression Strategy for Zenvora's `ImageCompressorEngine`.
