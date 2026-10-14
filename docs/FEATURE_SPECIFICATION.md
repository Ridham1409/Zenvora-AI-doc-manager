# Feature Specification

## Feature template
Every feature must define:
- Goal
- User
- Entry point
- Inputs
- Processing
- Output
- UI states
- Errors
- Permissions
- Privacy impact
- Acceptance criteria

## F01 — Import Document
User selects files/images through supported Android pickers.
Acceptance:
- Supported file is imported without unnecessary upload.
- User sees processing state.
- Failure is recoverable.
- Original is not silently destroyed.

## F02 — Smart Classification
Extract available text and visual signals; suggest document type/category.
Categories initially include Identity, Education, Finance, Business, Government, Certificate, Receipt and Other.
Acceptance:
- Low-confidence results request confirmation.
- User can change category.
- No sensitive content is written to debug logs.

## F03 — Smart Filename
Suggest readable names from document type and safe extracted metadata.
Acceptance:
- User can edit before saving.
- Filename collisions are handled safely.
- No destructive overwrite without explicit action.

## F04 — Search
Search filename, category and available OCR text.
Acceptance:
- Results are local.
- Empty results have a useful state.
- Search never exposes documents the user cannot access.

## F05 — Image to PDF
Select one or multiple images and create a PDF.
Acceptance:
- Page order is predictable.
- Output can be saved/shared.
- Invalid images show a clear error.

## F06 — PDF to Image
Convert supported PDF pages to images.
Acceptance:
- User can choose relevant pages where supported.
- Output names are deterministic.
- Large PDFs do not freeze the UI.

## F07 — PDF Merge/Split/Rotate/Reorder
Provide reliable page operations.
Acceptance:
- Original is preserved until user confirms output.
- Corrupt/password-protected/unsupported PDFs fail safely.

## F08 — Target KB Compression
User selects an image and target size such as 20/50/100/200/500 KB or custom.
Algorithm should search compression parameters to find the highest practical quality that meets the limit.
Acceptance:
- Output should be at or below target when technically possible.
- Impossible targets explain the limitation.
- Original remains unchanged.
- Output size is shown.

## F09 — Image Resize
Resize by preset or custom dimensions, optionally combined with compression.
Acceptance:
- Aspect-ratio behavior is explicit.
- User can preview result.

## F10 — Government Upload Presets
Provide common target-size shortcuts, while clearly stating that portal requirements vary and must be verified.
