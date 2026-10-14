# Technical Architecture

## Architecture goals
- Local-first
- Modular
- Testable
- Low maintenance
- No mandatory backend
- Safe large-file processing

## Suggested layers
UI → ViewModel/Presentation → Domain/Use Cases → Repositories → Local/Processing Engines.

## Modules
- Document management
- File access
- Local database
- Search/index
- OCR
- Classification
- PDF processing
- Image processing
- Sharing/export
- Settings
- Monetization

## Backend
No backend required for V1.

## Firebase
Do not introduce Firebase merely for file processing or metadata. Add it only after an explicit product/architecture decision.

## Library policy
Before adding a library:
1. Verify Android compatibility.
2. Verify offline capability if required.
3. Verify license.
4. Check maintenance/health.
5. Check binary size and performance.
6. Check whether an existing dependency already solves the problem.

## Source of truth
Architecture decisions must be recorded when they materially affect the system.
