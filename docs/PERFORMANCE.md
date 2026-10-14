# Performance Requirements

## Goals
- UI remains responsive during processing.
- Heavy operations run off the main thread.
- Show progress for long operations.
- Avoid unnecessary duplicate copies of large files.
- Release resources promptly.

## Test classes
- Small image
- 10–50 MB image
- Large multi-page PDF
- Many imported documents
- Low-memory device
- Slow storage
- Interrupted processing

## UX rule
A slow operation must explain what is happening rather than appearing frozen.
