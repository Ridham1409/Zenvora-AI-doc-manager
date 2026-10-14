# Zenvora Document Taxonomy — Pilot Research Notes

Dataset: `document_taxonomy.json` v0.1.0-pilot, created 2026-10-12.
Scope: India only; 9 document types in 4 of 16 categories. This is a **pilot to validate schema, source quality and classification logic**, not the full database.

## Methodology
- Web searches per document family; source URLs recorded only if returned by a search in this session.
- Pages were read as search-result excerpts, **not** fetched in full. URL liveness was **not** independently checked.
- Source tiers used in `document_taxonomy_sources.json`: official_issuer / official_regulator / official_government_portal, then secondary_* (news, professional, commercial).
- `verification_status` = confidence in the core claims (existence, issuer, primary purpose). `detail_verification` states which finer details rest on secondary sources. A type is only marked `verified` if at least one official-tier source supports it (enforced by the validation script).

## Validation result
7 verified, 2 partially verified, 0 unverified. Errors: 0. Warnings: 0. Checks: JSON parses, unique IDs and canonical names, required fields, category/subcategory/secondary references, country-code format, HTTPS URLs, source-registry consistency, no PAN-like or 12-digit sample values.

## Major classification decisions
1. **PAN card → taxation (secondary: identity).** Follows the Prompt 1 principle. This conflicts with the Prompt 3 example, which expects PAN in an "identity documents" query. The taxonomy keeps the principled primary category; Prompt 3 must decide how identity queries treat secondary categories (see open questions).
2. **Aadhaar forms are variants of one type**, not separate types (letter, PVC, eAadhaar, Aadhaar App).
3. **Passport → identity / travel_identity.** Kept per the project's stated principle even though MEA has described the passport as a travel document that does not by itself prove citizenship (news-reported, 2026).
4. **Passbook and statement → banking**, as two distinct types (RBI circular treats them separately). Identity-like details printed on a passbook do not change its category.
5. **Driving licence → vehicle_transport** with no secondary category yet, because no source in this pilot establishes identity use.

## Coverage limitations
- Not researched: all categories without document types (immigration_residency, education, employment, insurance, property, medical, legal, business, utility_address, government_benefits, travel_bookings, personal_family). They exist only to reserve stable category IDs.
- No countries other than India. No translated names (`language_names` is empty everywhere). No OCR layouts or field labels (needed for Prompt 2).
- Voter ID and Form 16 rely on secondary sources only.

## Unresolved questions
- Should identity queries in Zen AI include documents whose *secondary* category is identity (PAN)? If yes, define it explicitly per document type rather than globally.
- Should driving licence carry `identity` as a secondary category? Needs an official source on its use as ID proof.
- Aadhaar App vs "mAadhaar": the official FAQ excerpt lists mAadhaar, a secondary reproduction lists "Aadhaar App". Confirm current official naming.
- Form 16 → "Form 130": reported by one commercial source only; confirm on incometax.gov.in before adding any alias.
- Official ECI page for EPIC/e-EPIC still to be read.
- Should passport remain under identity or move to a dedicated travel-identity category?

## Suggested next step
Review this pilot's schema and decisions, then expand India coverage category by category (education, insurance, medical, property, utilities, employment), reusing the same schema and IDs.
