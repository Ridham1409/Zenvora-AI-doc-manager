# Security & Privacy

## Core promise
Process documents locally whenever possible.

## Sensitive data
Documents may contain IDs, financial information, addresses, certificates and personal identifiers.

## Rules
- Do not log OCR text or document contents.
- Do not send files to remote services without explicit user action and disclosure.
- Minimize permissions.
- Use modern Android file access patterns.
- Clean temporary files after processing.
- Never expose private documents through notifications unintentionally.
- Do not store secrets in source code.
- Review third-party SDK data collection before release.

## Privacy policy
The production app must accurately document data collection, sharing, permissions and optional third-party services.

## Security testing
Include permission denial, malformed files, large files, path handling, exported components and temporary-file cleanup in QA.
