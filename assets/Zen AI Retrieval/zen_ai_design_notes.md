# Zen AI — Design Notes and Android Implementation Guide

Status: design only. Nothing here has been built or tested on Android. No model is trained. No cloud AI is used.

## 1. Design decisions

| Decision | Reason |
|---|---|
| Rule-based resolver, no ML model in v1 | Free, offline, explainable; the vocabulary is small and fixed |
| 6 app categories only | Matches the app's Room data and UI; the 16-category research file is not used for retrieval |
| Hard filters before ranking | Guarantees a passbook never appears for an identity request |
| No numeric relevance scores | Scores would be invented and unvalidated |
| English-only responses until Hindi/Gujarati text is approved | Avoids unverified language data |
| No owner identification | Not stored; "my" adds no filter; person search is name-token matching only |
| Text search and subtype search are different intents | "Aadhaar" in OCR text (a passbook may print it) must not make a passbook an Aadhaar card |

## 2. Pipeline

```
user text
  → QueryNormalizer
  → ScriptDetector (Latin / Devanagari / Gujarati)
  → LexiconMatcher (zen_ai_intents.json → lexicon)
  → SlotFiller (category, subtype, group, filters, person, terms)
  → IntentResolver (resolution_order)
  → SlotValidator (app_taxonomy.json)
  → QueryPlanner (hard filters)
  → DocumentDao (Room)
  → Ranker (fixed tie-break order)
  → ResponseBuilder (templates + honest notes)
  → Chat UI
```

All steps run on-device. Load `app_taxonomy.json` and `zen_ai_intents.json` once from `assets/`.

## 3. Room schema the retrieval needs

`documents` (existing app table; add the missing columns):

| Column | Notes |
|---|---|
| id, path/uri, filename, filename_normalized | normalized = lowercase, `_` and `-` → space |
| category, subtype | App taxonomy IDs |
| classification_source | `filename` / `ocr` / `user` / `none` (needed for explain_category) |
| needs_review | Boolean from the classifier |
| favorite, folder, file_type, modified_at | Filters |
| ocr_text | Store in an FTS table (below); never log it |

OCR full text: `@Fts4(contentEntity = Document::class)` over `ocr_text`, or a separate `document_text` FTS table with `docId`. Index only text the OCR layer actually produced; documents without OCR remain findable by filename.

## 4. Resolver logic (Kotlin sketch)

```kotlin
data class Slots(
  val categories: Set<String> = emptySet(),
  val subtypes: Set<String> = emptySet(),      // "identity.driving_license"
  val group: String? = null,
  val nameTerms: List<String> = emptyList(),
  val textTerms: List<String> = emptyList(),
  val person: String? = null,
  val folder: String? = null,
  val fileType: String? = null,
  val recentDays: Int? = null,
  val dateFrom: LocalDate? = null, val dateTo: LocalDate? = null,
  val favorite: Boolean = false, val needsReview: Boolean = false,
  val unsupportedDomain: String? = null, val wantsCount: Boolean = false)

sealed interface ZenResult {
  data class Results(val docs: List<DocumentEntity>, val label: String) : ZenResult
  data class NoResult(val templateKey: String, val args: Map<String,String>) : ZenResult
  data class Clarify(val templateKey: String, val options: List<String>) : ZenResult
  data class Count(val n: Int) : ZenResult
}
```

Steps in `IntentResolver.resolve(query)`:
1. `slots = SlotFiller.fill(normalize(query))`.
2. If `unsupportedDomain != null` → `Clarify("domain_not_supported")`, return no files.
3. If no slot at all → `Clarify("which_category", listOf(6 categories))`.
4. Expand group → subtype list from `app_taxonomy.json`. Resolve "also PAN" only if the user said PAN.
5. Build one SQL/DAO call with all hard filters ANDed (several categories ORed). **Do not query without the category/subtype filter when one was requested.**
6. If the result is empty → `NoResult(intent.empty_result_response_key)`. Never retry with fewer filters automatically.
7. Rank with `ORDER BY` in the fixed order (subtype exact, filename term hits, OCR term hits, folder, favorite, modified desc, filename).
8. Build the response with `results_header` and, if any unclassified files exist, `ambiguity_notice`.

Recent window: `modified_at >= now - 7 days` (inclusive).
Person search: lowercase token must appear in the normalized filename or in OCR text. If a subtype is given and nothing matches, return `no_document_for_person`; do not return that subtype of other people.

## 5. Safety and privacy rules for the code

- No `Log.*` of query text, OCR text, matched numbers or person names. Log IDs and slot names only.
- Disable Zen AI while the app is locked.
- Do not read files outside folders the user granted.
- Never return a document that failed the hard filter, even if it is the only result.
- Never fabricate a document, path or OCR text in a response.
- Responses that mention uncertainty must say how many files are in "Needs review".

## 6. Testing plan

1. **Dataset check** (done): JSON parses; intent IDs unique; category/subtype/group references valid; each test case's expected result follows from its stated filters. Script: `validate_zen_ai_data.py`.
2. **Resolver unit tests** (not done): feed each `query` from `zen_ai_retrieval_test_cases.json` to `IntentResolver` and assert `expected_intent` and slots.
3. **Retrieval tests** (not done): load `fixture_documents` into an in-memory Room database and assert `expected_result_ids`, ordering where `ordered = true`, and that every `must_not_include` ID is absent. T28 is the critical test: a database with only a passbook and a statement must return no identity documents.
4. **Language review** (not done): a native speaker approves every Hindi/Gujarati/mixed query and the lexicon words; then promote them from "unverified" to test ground truth.
5. **Real-document trial** (not done): permissioned samples only, with a recorded sample size, before any accuracy claim.

## 7. Known limitations and risks

| Item | Effect |
|---|---|
| Owner is not stored | "my driving license" may return a relative's licence if it is the only one |
| Shared surnames | Name matching may over-match; use the first name token and say so |
| Gujarati-script documents | OCR cannot read them; found by filename or after manual categorization |
| Lexicon coverage | Phrases outside the lexicon fall to clarify_request |
| Poor OCR | Documents with empty or noisy text are findable only by name |
| Hindi/Gujarati phrases | Unverified; may be unnatural or wrong |
| Ranking order | Plausible but not validated against real users |
| explain_category | Needs classification_source and signal IDs stored per document |

## 8. Suggested build order for the Android app

1. Add `classification_source` and `needs_review` columns and the OCR FTS table.
2. Copy the three JSON files into `assets/`.
3. Implement `LexiconMatcher`, `SlotFiller`, `IntentResolver` as plain Kotlin classes (no Android dependencies) so they can be unit-tested on the JVM.
4. Implement `DocumentDao` queries with hard filters.
5. Run the 33 test cases as JVM/instrumented tests.
6. Add the chat screen only after the tests pass.
