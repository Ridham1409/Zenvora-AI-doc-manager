# OCR Confusion Matrix Plan (no results claimed)

No evaluation has been run on real data. This plan describes how to measure the pilot rules. The only run so far is the synthetic smoke test in `ocr_rules_research_notes.md`, which checks logic, not accuracy.

## 1. Test data
- Permissioned samples only: consenting volunteers' own documents, or fully synthetic specimens produced by the team. Never scrape personal documents.
- Per document type and per capture condition: flat scan, camera photo, rotated, low light, blurred, partially cropped, PDF text layer, PDF image.
- Include hard negatives for the confusions below and unrelated documents (so `unknown` is exercised).
- Split by person/source (not by page) so near-duplicates do not leak across sets. Fix a sample size per cell before testing and record it.

## 2. Confusions to measure first
| Pair / group | Why |
|---|---|
| Passbook vs Aadhaar / PAN / any identity type | Passbook may print identity numbers; central product requirement |
| Passbook vs bank statement | Same column headings |
| PAN card vs PAN application form vs tax return acknowledgement | Shared issuer and wording |
| Form 16 vs PAN card | Form 16 prints "PAN of the Deductor" |
| Driving licence vs registration certificate | Same issuer family and vehicle wording |
| Aadhaar vs voter ID vs passport | All identity cards |
| Multi-document pages | Two cards on one scan |
| Non-English-only pages | Must return unknown, not a guess |

## 3. Metrics
- Per type: precision, recall, F1 on the top-1 result, reported with the sample count and a confidence interval.
- Full confusion matrix (rows true type, columns predicted type including `unknown` and `multiple_candidates`).
- Per primary category (identity, banking, taxation, vehicle_transport) error rates, since retrieval depends on category.
- Critical-error rate: any non-identity document returned as identity, and any identity document returned as another category.
- Abstention quality: share of out-of-taxonomy documents returned as `unknown`; share of in-taxonomy documents wrongly returned as `unknown`.
- State analysis: how often `high_confidence` is wrong (target set before testing), and how score bands relate to correctness. Calibrate thresholds only from this data.
- Robustness by capture condition and OCR mean confidence.

## 4. Procedure
1. Freeze rules and thresholds; record the OCR engine, version and installed languages.
2. Run OCR once, store results locally, and run the rules engine on-device offline.
3. Log only document IDs, states and signal IDs. Do not log OCR text or matched numbers.
4. Label ground truth independently of the rules' output.
5. Compute the metrics, review every critical error by hand, then adjust rules and retest on a fresh held-out set.

## 5. Acceptance gates (to be set by the team before testing)
Define in advance the maximum tolerated critical-error rate and the minimum precision for `high_confidence`. Record these numbers here before any run so results cannot move the goalposts.
