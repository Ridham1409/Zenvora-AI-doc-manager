# AI / ML Architecture

## Principle
Use AI only where it creates real value.

## Pipeline
Input → preprocessing → OCR/vision signals → classification → metadata extraction → confidence → user confirmation → local metadata.

## OCR
Select an on-device/open-source approach after validating language support, Android compatibility, model size and license.

## Classification
Possible categories:
Identity, Education, Finance, Business, Government, Certificate, Receipt, Other.

## Confidence
Never present uncertain classification as fact. Use a confidence threshold and request user confirmation below it.

## Metadata extraction
Extract only fields that are useful and supported by reliable detection. Avoid storing unnecessary sensitive information.

## Local-first
No cloud AI is required for MVP.

## Model policy
Do not bundle a model until license, size, runtime compatibility and performance have been verified.
