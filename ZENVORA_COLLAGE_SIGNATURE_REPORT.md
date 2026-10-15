# Zenvora — PDF Page Gallery Collage & Signature Placement Upgrade Report

**Package**: `com.zenvora.app`  
**Date**: October 14, 2026  
**Status**: Verified & Production Ready  
**Build Verification**: `./gradlew.bat testDebugUnitTest` (All Passed), `./gradlew.bat assembleDebug` (Exit 0)

---

## 1. Executive Summary

This upgrade delivers two major functional enhancements to the Zenvora PDF Page Gallery:
1. **Collage Tool Replacement**: The standalone `Extract` action in the selection bottom action bar has been cleanly replaced by **Collage**. The bottom action bar now exclusively contains:
   - **Collage**: Opens a dedicated full-featured multi-page collage creator.
   - **Edit**: Launches the aspect-ratio-preserving page rotation & cropping editor.
   - **Share**: Opens the unified format selector (PDF, JPEG, PNG). Single/multi-page extraction remains available through this unified flow.
2. **Gallery Header Actions Relocation**:
   - **Delete Action**: Moved to the top app bar header next to *Select All*. It displays only when pages are selected.
   - **Deletion Safety Gate**: Documents must always retain at least 1 page. Deleting all pages is strictly prevented with a friendly notification.
   - **Signature Action**: Added directly to the gallery header next to *Delete* and *Select All*. Allows users to capture or draw a signature and place it interactively on selected pages.
3. **Interactive Signature Placement Editor**:
   - Non-modal, full drag-and-drop repositioning with normalized coordinates.
   - 4-corner scale handles preserving aspect ratio.
   - Rotation slider (-90° to +90°).
   - Independent page zoom/pan without gesture collision.
   - Multi-page application toggle.
   - Lossless PDFBox vector/raster embedding directly to the document with automatic cache eviction.

---

## 2. Architectural Changes & Component Map

```
┌────────────────────────────────────────────────────────────────────────┐
│                        PdfPageGalleryScreen.kt                         │
│                                                                        │
│  TopAppBar (Selection Mode Active):                                    │
│  [X]  [ 3 Selected ]         [ Signature ]  [ Delete ]  [ Select All ] │
└──────────────────┬──────────────────────┬──────────────────────────────┘
                   │                      │
                   ▼                      ▼
        ┌───────────────────────┐  ┌────────────────────────┐
        │ SignatureCaptureDialog│  │ Confirmation Dialog    │
        └──────────┬────────────┘  │ (Guards >= 1 page rule)│
                   │ (Bitmap)      └────────────────────────┘
                   ▼
        ┌────────────────────────────────────────────────────────┐
        │            PdfSignaturePlacementDialog.kt             │
        │ - Live Rendered Page Preview                           │
        │ - Drag Placement with 4-Corner Resize Handles          │
        │ - Rotation Slider (-90°..+90°)                         │
        │ - Apply to All Selected Pages Toggle                   │
        │ - PDFBox Embed -> Save -> Invalidate Cache             │
        └────────────────────────────────────────────────────────┘

┌────────────────────────────────────────────────────────────────────────┐
│  Selection Bottom Action Bar:                                          │
│  [ 3 pages selected ]                                [ Clear Selection ]│
│  [ ▦ Collage ]            [ ✎ Edit ]            [ ⬆ Share (Unified) ]  │
└──────────┬─────────────────────────────────────────────────────────────┘
           │
           ▼
┌────────────────────────────────────────────────────────────────────────┐
│                          PdfCollageDialog.kt                           │
│ - 4 Layout Modes: 2-Column, 2x2 Grid, Vertical Stack, Horizontal Strip │
│ - Spacing & Margin Sliders with live interactive preview               │
│ - 5-Color Background Palette (White, Slate, Cream, Navy, Light Gray)   │
│ - Page Order Reordering (Move Up / Down)                               │
│ - Aspect Ratio Preservation (Zero Stretching)                          │
│ - Export to High-Res JPEG / PNG with Save to Device & Share            │
└────────────────────────────────────────────────────────────────────────┘
```

---

## 3. Detailed Component Implementations

### A. Dedicated PDF Collage Editor (`PdfCollageDialog.kt`)
- **Aspect Ratio Preservation**: Each page tile maintains its natural aspect ratio. Tiles compute exact boundaries via pure Kotlin `PdfToolHelpers.computeCollageTiles(aspectRatios, mode, width, spacing, margin)`.
- **4 Supported Layouts**:
  1. `GRID_2_COL`: Balanced height across 2 columns.
  2. `GRID_2_X_2`: 2x2 grid for up to 4 pages.
  3. `VERTICAL_STACK`: Monotonically increasing single-column scrollable sheet.
  4. `HORIZONTAL_STRIP`: Side-by-side comparative strip.
- **Backgrounds**: White (`#FFFFFF`), Slate (`#1E293B`), Cream (`#FFFBEB`), Dark Navy (`#0F172A`), and Light Gray (`#F1F5F9`).
- **Export**: Rendered in a high-resolution offscreen canvas up to 1800px width. Exports directly to device storage via SAF / FileProvider without modifying the source PDF.

### B. Header Delete with Safety Gate
- Moved out of the bottom bar into the `TopAppBar` actions.
- Enforces the business requirement:
  ```kotlin
  if (selectedCount >= state.pageCount) {
      Toast.makeText(context, "Cannot delete all pages. A document must retain at least 1 page.", Toast.LENGTH_SHORT).show()
  } else {
      showDeleteConfirmDialog = true
  }
  ```
- On confirmed deletion:
  - Loads `PDDocument`, removes pages in reverse index order to prevent index drift.
  - Saves file locally.
  - Calls `pdfPageEngine.evictCache()` to clear stale thumbnails.
  - Re-initializes gallery state.

### C. Signature Placement Editor (`PdfSignaturePlacementDialog.kt`)
- **Interactive Manipulation**:
  - Drag gesture modifies `signatureNormX` and `signatureNormY`.
  - 4 corner handles allow smooth resizing while maintaining original aspect ratio.
  - Slider controls rotation from -90° to +90°.
- **PDFBox Embedding**:
  - Inverts the screen Y-coordinate to match PDF coordinate system:
    $$y_{\text{pdf}} = \text{mediaBoxHeight} - (normY + normH) \times \text{mediaBoxHeight}$$
  - Handles page rotation (0°, 90°, 180°, 270°) accurately via `PdfToolHelpers.mapScreenToPdfCoordinates`.
  - Appends to the page stream via `LosslessFactory.createFromImage` and `PDPageContentStream(AppendMode.APPEND)`.
  - Automatically evicts engine cache and refreshes gallery thumbnails.

---

## 4. Verification & Unit Tests

Created test suite `PdfGalleryCollageSignatureTest.kt` verifying:
1. `parsePageRange_parsesSinglePage`: Verifies token parsing.
2. `parsePageRange_parsesRange`: Verifies `"1-3"` expansion.
3. `parsePageRange_parsesComplexRangeWithTokensAndWhitespaces`: Verifies `" 1-3 , 5 , 8-10 "`.
4. `parsePageRange_filtersOutOfBoundsAndDuplicates`: Verifies out-of-bounds page tokens are stripped safely.
5. `parsePageRange_handlesInvertedRangeSafely`: Verifies `"4-2"` correctly resolves to `[1, 2, 3]`.
6. `parsePageRange_blankDefaultsToAllPages`: Verifies blank strings resolve to all pages.
7. `parsePageRange_invalidStringsReturnEmpty`: Verifies unparsable tokens return empty list without crashing.
8. `computeCollageTiles_preservesAspectRatiosInGrid2Col`: Verifies tile aspect ratio equals page aspect ratio.
9. `computeCollageTiles_handlesVerticalStack`: Verifies non-overlapping vertical monotonic progression.
10. `computeCollageTiles_handlesHorizontalStrip`: Verifies non-overlapping horizontal progression.
11. `mapScreenToPdfCoordinates_zeroRotationInvertsYCorrectly`: Verifies PDF Y-axis inversion.
12. `mapScreenToPdfCoordinates_handles90DegreeRotation`: Verifies transposed width/height and coordinates.
13. `documentDeletionProtection_verifiesMinimumOnePageRule`: Verifies deletion safety gate.

**Gradle Output**:
```
> Task :app:testDebugUnitTest
BUILD SUCCESSFUL in 38s
34 actionable tasks: 4 executed, 30 up-to-date
```
