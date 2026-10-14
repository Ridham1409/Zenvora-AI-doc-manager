# Data Model

## Document
- id
- localUri/path reference
- displayName
- originalName
- fileType
- sizeBytes
- category
- favorite
- createdAt
- modifiedAt
- lastOpenedAt
- extractedText reference/field where appropriate
- classificationConfidence
- processingStatus

## Category
- id
- name
- icon
- sortOrder

## Operation History
Only retain data that provides clear user value. Avoid storing sensitive content unnecessarily.

## Rules
- Never overwrite original files silently.
- Use stable identifiers.
- Handle duplicate imports intentionally.
- Delete metadata when the user deletes a document, subject to any clearly disclosed trash/recovery feature.
