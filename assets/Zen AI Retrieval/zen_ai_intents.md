# Zen AI — Intents and Retrieval Rules (v1.0.0)

Zen AI is the offline assistant inside Zenvora (Kotlin + Jetpack Compose). It helps a user find their own documents on their phone.

**What this is:** reference data for a local, rule-based intent resolver and retrieval engine.
**What this is not:** a trained model. Creating these files trains nothing. No cloud AI or API is used.

Files: `app_taxonomy.json`, `zen_ai_intents.json`, `zen_ai_retrieval_test_cases.json`, `zen_ai_design_notes.md`.

---

## 1. Taxonomy used by the app

Exactly 6 primary categories. Zen AI must use only these IDs.

| category_id | Subtypes |
|---|---|
| identity | aadhaar, pan, driving_license, passport, voter_id, birth_certificate, ration_card |
| education | marksheet, admit_card, degree, bonafide, leaving_certificate, transcript |
| finance | bank_statement, passbook, invoice, receipt, salary_slip, itr, form_16, gst_filing |
| business | offer_letter, contract, nda, gst_certificate, udyam, shop_act |
| certificates | course_certificate, internship_certificate, participation, achievement |
| other | unclassified, vehicle_registration_certificate |

Decisions that differ from the research file `document_taxonomy.json` (which stays untouched):
PAN → identity, driving licence → identity, passbook and bank statement → finance, Form 16 → finance, vehicle registration certificate → other.

**Virtual groups** span categories by subtype: `bank_documents`, `tax_documents`, `invoices_and_receipts`, `vehicle_documents` (partial), `employment_documents` (partial). PAN is added to a tax query only if the user asks for PAN.

**Unsupported domains** (no category exists): insurance, medical, property, legal, travel, immigration, utility bills, government benefits. Zen AI says so and offers a text search. It never silently maps them to another category.

## 2. Three things that must never be confused

1. **Information printed on a document** (name, photo, address, Aadhaar number).
2. **The document's actual type** (what the classifier decided).
3. **The user's current intent** (what they asked for now).

A passbook prints a name, address and sometimes an Aadhaar number. Its type is passbook, so its primary category is **finance**. A request for identity documents is satisfied by documents whose type is in `identity`. Printed information never changes the type.

## 3. Intents

| intent_id | Status | Purpose |
|---|---|---|
| find_by_category | supported | Documents whose primary category equals the requested one |
| find_by_subtype | supported | One document type (driving licence, Aadhaar, marksheet…) |
| find_by_document_group | supported | Virtual group (bank, tax, invoices, vehicle, employment) |
| find_by_name | supported | Filename contains the words |
| find_by_text | supported | OCR text contains the words (not filenames) |
| find_for_person | partial | Name in filename or OCR text; owner is not stored |
| find_by_folder | supported | Scanned folder |
| find_recent | supported | Default last 7 days, inclusive |
| find_favorites | supported | Starred documents |
| find_by_date | supported | File modified date; date printed inside the document is unsupported |
| find_by_file_type | supported | pdf, jpg, png |
| multi_constraint | supported | AND of filters; OR across several requested categories |
| find_all_documents | supported | Broad request, grouped by category |
| find_needs_review | supported | Classifier's review queue |
| count_documents | supported | Count, optionally per category |
| explain_category | partial | Needs stored classification_source and signal ids |
| unsupported_domain_request | supported | Domain without a category |
| clarify_request | supported | One short question |
| report_no_result | supported | Empty eligible set |

Capabilities **not** supported in v1: owner identification, dates printed inside documents, Gujarati-script document text (ML Kit does not read it), semantic/fuzzy understanding beyond the lexicon, opening or sharing files by voice or chat command.

## 4. Field meanings (`zen_ai_intents.json`)

| Field | Meaning |
|---|---|
| intent_id | Unique ID |
| status | supported / partial / unsupported |
| slots | Values extracted from the query (category, subtype, group, name_terms, text_terms, person_name, folder, file_type, recent_days, date_range, favorite, needs_review, domain) |
| example_queries | Per language. `needs_human_review: true` means unverified phrasing |
| allowed_primary_categories | Eligible categories. `<requested_category>` means the category slot |
| excluded_primary_categories | Must never appear |
| secondary_category_policy | never_include / include_only_if_explicitly_requested / not_applicable |
| required_filters / optional_filters | Slots needed / slots that may narrow |
| clarification_policy | When to ask a question and which template key to use |
| empty_result_response_key | Key into `response_templates` |
| retrieval_policy | Steps, hard-filter rule, tie-break order, forbidden behavior |
| lexicon | Category, subtype, group, filter and domain words per language, plus stopwords |
| resolution_order | Order in which intents are tried |

## 5. Retrieval rules

1. Normalize the query (lowercase Latin, strip punctuation, keep Devanagari and Gujarati as is).
2. Extract slots with the lexicon. Ignore stopwords such as "my", "show", "mara".
3. Validate every slot against `app_taxonomy.json`.
4. Build **hard filters** from slots (category, subtype or group members, file type, folder, date, favorite, needs_review, name, text, person).
5. Query only the local database (filenames, OCR text, metadata, scanned folders).
6. **Apply category constraints before ranking.** Rows outside the hard filters are never ranked.
7. Rank the eligible rows with the fixed order below.
8. Build an honest response: how many, which filters, and any uncertainty.
9. Ask one clarification question only when the category or scope is genuinely ambiguous.
10. If the eligible set is empty, say so. Never substitute other categories.

A specific request ("identity documents") never expands to other categories. A broad request ("all my documents") may span all, grouped by category. Several requested categories ("identity and education") are listed as separate sections.

## 6. Ranking (deterministic, not scored)

Sort by, in order: exact subtype match → filename term matches → OCR term matches → folder match → favorite → newest modified → filename A–Z.

Category correctness is guaranteed by the hard filter, so keyword overlap can never lift a wrong-category file. No numeric relevance score is invented, and ranking quality has **not** been validated.

## 7. Ambiguity and no-match

Ask one question (`which_category`, `which_subtype`, `which_dates`, `which_document`) when: no slot is found, a word matches several categories, or a person name is given and too many results exist.
For empty results, state what was searched and that nothing matched. Optional single suggestion: widen the date range, search by text, or open "Needs review". If the classifier is unsure about files, say how many are in "Needs review" instead of pretending certainty.

## 8. Languages

Query examples exist for English, Hindi, Gujarati, English–Hindi mixed and English–Gujarati mixed. **Every Hindi, Gujarati and mixed phrase is unverified** and flagged `needs_human_review: true`; a native speaker must review them before they are used as ground truth. Language coverage of the matcher needs testing. Hindi and Gujarati **response templates** are intentionally not included; reply in English until native-speaker text is approved.

Gujarati affects queries only: ML Kit text recognition does not read Gujarati script, so Gujarati-only documents are found by filename or after the user assigns a category.

## 9. Privacy and runtime

On-device only. No cloud AI, no API calls, no upload of documents or OCR text. Uses the local database and index. Searches only folders the user granted. Respects app lock (Zen AI is unavailable while the app is locked). Never log OCR text, matched numbers or person names; log only document IDs, intent IDs and slot names.

## 10. Test status

`zen_ai_retrieval_test_cases.json` contains 33 cases over 15 fictional documents, including the identity-vs-passbook case (T01, T23, T28, T29), no-match, ambiguous, multi-category, folder, filename, OCR, empty and noisy-OCR cases.
Checked so far: the JSON parses, intent IDs are unique, all category/subtype/group references are valid, and each case's expected results follow from its stated filters (a dataset consistency check). **Not checked:** language understanding, the Android resolver, and ranking quality. Those tests have not been run.
