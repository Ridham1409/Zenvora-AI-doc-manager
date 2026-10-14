# Zenvora OCR Classification Rules - Pilot Research Notes

Dataset: `ocr_classification_rules.json` v0.1.0-pilot, 2026-10-12. Taxonomy contract: `document_taxonomy.json` v0.1.0-pilot (9 India document types). Every `document_type_id` and `primary_category` was checked against that file at build time.

## What this is, and is not
A knowledge base for a deterministic, offline rules engine. It does not train a model. Nothing here has been tested on real or permissioned OCR output, so no accuracy figure is claimed. Weights and thresholds are proposals.

## Method
- Searched for the printed wording of each pilot document, preferring official issuer pages, regulator text and official forms, then bank pages, then vendor documentation and news.
- Only the generic printed template wording was used. No personal data is stored; number signals are shape-only and match-only.
- Pages were read as search excerpts; URL liveness was not checked. Sources: 19 (official: 6, secondary_authorised_provider: 1, secondary: 2, secondary_news: 4, secondary_commercial: 1, secondary_technical: 1, official_institution: 1, secondary_educational: 1, secondary_vendor: 1, secondary_professional: 1).

## Privacy note about the research
Some search results surfaced complete third-party Aadhaar letters, a driving licence and a Form 16 hosted on public sites (including a university admissions upload folder). I did not record those URLs, names, addresses or numbers. Wording that appeared only there is listed under `provisional_candidate_signals` (weight 0) rather than treated as sourced. You may want to avoid using those pages as references.

## Rule status
| Document type | Verification | Max attainable score | Sources |
|---|---|---|---|
| in_aadhaar_card | partially_verified | 92 | R01, R04, R05, R06, R08, R15, R16, R17 |
| in_pan_card | partially_verified | 53 | R01, R02, R03, R04, R08, R15, R16, R17 |
| in_voter_id_epic | provisional | 79 | R01, R04, R07, R08, R15 |
| in_passport | provisional | 83 | R01, R04, R09, R10, R15 |
| in_driving_licence | partially_verified | 92 | R04, R11, R12, R13 |
| in_vehicle_registration_certificate | provisional | 77 | R04, R11, R12, R13 |
| in_bank_passbook | partially_verified | 89 | R14, R15, R16 |
| in_bank_account_statement | provisional | 84 | R14, R15, R16 |
| in_form_16_tds_certificate | partially_verified | 97 | R04, R15, R16, R17, R18, R19 |

`partially_verified` means the issuer or title wording is supported by an official or institutional source but some labels rest on secondary sources. `provisional` rules are capped at medium confidence. No rule is `verified`, because no official card specimen with printed labels was read.

## Key design decisions
1. **Combinations, never single words.** Each rule has a gate: at least one anchor signal (issuer, title or structure) plus at least three distinct non-generic signals. Without the gate a score is capped at 39. Generic words contribute at most 4 points and never count toward the gate.
2. **Passbook vs identity.** The HDFC page says a passbook's first page may show PAN or Aadhaar details. So Aadhaar/PAN words are ignored by the passbook rule, and bank labels (IFSC, MICR, Withdrawals) are penalised on every identity rule. Test `tc_02` covers this.
3. **Multi-document pages.** Cross-negatives would wrongly suppress both documents on a page showing, for example, an Aadhaar and a PAN card. If two gated rules each reach a positive-only score of 50, the page returns `multiple_candidates` and negatives are ignored.
4. **PAN stays medium at best.** Only a few card labels are sourced, so its attainable score is below the high threshold.
5. **Languages.** Language support of the OCR engine is unknown (no engine specified). Only English labels are in the dataset; Hindi/Gujarati are `not_researched`. Gujarati-only input returns unknown (`tc_13`).
6. **Taxonomy gaps found:** in_pan_application_form, in_learner_licence, in_form_16a_tds_certificate, in_itr_acknowledgement, in_vehicle_insurance_policy. They appear only as negative signals; add them to the taxonomy before writing positive rules for them.

## Synthetic smoke test (logic check, not accuracy)
I ran the 18 fictional test cases through a reference implementation of the scoring policy in this dataset. This checks that the rules and policy behave as designed on hand-written inputs; it says nothing about performance on real scans. Result: 18 of 18 passed. Expected outcomes were written before the run. The first run exposed three defects, which were fixed and the suite re-run: a 12-digit regex matching the tail of a date, the passport labels being scored as one signal instead of five, and the bare phrase 'account number' matching inside 'Permanent Account Number' (now masked for the bank rules).

| Test | Returned state | Outcome |
|---|---|---|
| tc_01_aadhaar_full | high_confidence | pass |
| tc_02_passbook_mentions_aadhaar_pan | high_confidence | pass |
| tc_03_pan_card | medium_confidence | pass |
| tc_04_pan_application_form | unknown | pass |
| tc_05_generic_words_only | unknown | pass |
| tc_06_form16 | high_confidence | pass |
| tc_07_driving_licence | high_confidence | pass |
| tc_08_registration_certificate | medium_confidence | pass |
| tc_09_dl_and_rc_same_page | multiple_candidates | pass |
| tc_10_statement_of_account | medium_confidence | pass |
| tc_11_bank_headings_only | multiple_candidates | pass |
| tc_12_noisy_short_pan | unknown | pass |
| tc_13_gujarati_script_only | unknown | pass |
| tc_14_aadhaar_partial_crop | unknown | pass |
| tc_15_aadhaar_and_pan_same_page | multiple_candidates | pass |
| tc_16_voter_id | medium_confidence | pass |
| tc_17_passport_data_page | medium_confidence | pass |
| tc_18_empty_ocr | unknown | pass |

The checks also confirmed: unique rule IDs, valid taxonomy references, valid source references, no contradictory signals, no single signal or stoplist word reaching medium or above, and no realistic ID-number shapes in test text.
Shared positive patterns (informational): {"government of india": ["in_aadhaar_card", "in_pan_card"], "govt of india": ["in_aadhaar_card", "in_pan_card"], "regional transport office": ["in_driving_licence", "in_vehicle_registration_certificate"], "rto": ["in_driving_licence", "in_vehicle_registration_certificate"], "account number": ["in_bank_account_statement", "in_bank_passbook"], "ifsc": ["in_bank_account_statement", "in_bank_passbook"]}

## Unresolved questions
- Which OCR engine and which languages will be installed? Language-specific rules depend on it.
- Official card specimens for Aadhaar, PAN, voter ID, passport, RC and Form 16 would upgrade rules from provisional.
- Should an identity query include PAN? That is a taxonomy/retrieval decision, not an OCR one.
- Confirm whether the Form 16 heading really separates it from Form 16A, and whether "Form 130" exists.
