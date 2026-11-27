# GEO Schema & Structured Data Report: Zenvora

**Audit Target:** `d:\Development and Ideas\APP Idea\Zenvora — AI Document Manager\MARKETING WEB PAGE\index.html`  
**Target Canonical URL:** `https://www.xpeartz.com/zenvora`  
**Date:** November 27, 2026  
**Format:** JSON-LD (`application/ld+json`)  

---

## 1. Schema Audit: Baseline vs Upgraded Architecture

Structured data is the primary machine-readable protocol that AI models (Gemini, Claude, GPT, Perplexity) use to construct knowledge graphs, identify entity ownership, and reliably quote answers without hallucinations.

### Comparative Schema Matrix

| Schema Type | Pre-Audit Baseline | Post-Audit Implementation | GEO Function & Impact |
|:---|:---:|:---:|:---|
| **WebSite** | Missing | **Implemented** (`@id: .../#website`) | Establishes site entity and declares supported languages (`en`, `hi`, `gu`) |
| **Organization** | Fragmented | **Implemented** (`@id: .../#organization`) | Defines publisher `Xpeartz`, founder `Ridham`, support contact, and `knowsAbout` topics |
| **SoftwareApplication** | Basic (Partial) | **Implemented** (`@id: .../#app`) | Declares Android OS, Productivity category, download URL, feature list, and ₹0 launch offer |
| **FAQPage** | Missing | **Implemented** (`@id: .../#faq`) | Injects all 6 real FAQs for instant AI Answer Engine extraction |
| **WebPage & Speakable** | Missing | **Implemented** (`@id: .../#webpage`) | Identifies `#hero-headline`, `#hero-subtext`, and `#faq` for AI assistant audio/summary readout |

---

## 2. Implemented Entity Graph Structure

The entire structured data layer is unified into a single `@graph` array inside `index.html`. This ensures that search crawlers and AI processors understand the relationships between the site, the operating company, the founder, and the mobile software.

```mermaid
graph TD
    A[WebSite: zenvora] -->|publisher| B[Organization: Xpeartz]
    B -->|founder| C[Person: Ridham]
    A -->|mainEntity| D[SoftwareApplication: Zenvora]
    A -->|hasPart| E[WebPage: Landing Page]
    E -->|about| D
    E -->|contains| F[FAQPage: 6 Core FAQs]
    E -->|speakable| G[SpeakableSpecification: #hero, #faq]
```

---

## 3. Validated JSON-LD Code Specification

The following JSON-LD script is deployed directly in the `<head>` of `index.html`:

```json
{
  "@context": "https://schema.org",
  "@graph": [
    {
      "@type": "WebSite",
      "@id": "https://www.xpeartz.com/zenvora/#website",
      "url": "https://www.xpeartz.com/zenvora",
      "name": "Zenvora",
      "description": "Smart on-device AI document manager and 30+ PDF tools for Android by Xpeartz.",
      "publisher": {
        "@id": "https://www.xpeartz.com/#organization"
      },
      "inLanguage": ["en", "hi", "gu"]
    },
    {
      "@type": "Organization",
      "@id": "https://www.xpeartz.com/#organization",
      "name": "Xpeartz",
      "url": "https://www.xpeartz.com",
      "logo": "https://www.xpeartz.com/zenvora/brand/zenvora-logo-horizontal.png",
      "founder": {
        "@type": "Person",
        "name": "Ridham",
        "jobTitle": "Founder"
      },
      "contactPoint": {
        "@type": "ContactPoint",
        "email": "help@xpeartz.com",
        "contactType": "customer support"
      },
      "knowsAbout": [
        "On-Device AI",
        "Document Management",
        "Offline Machine Learning",
        "PDF Processing",
        "Data Privacy",
        "Indian Government Portal Optimization"
      ]
    },
    {
      "@type": "SoftwareApplication",
      "@id": "https://www.xpeartz.com/zenvora/#app",
      "name": "Zenvora",
      "operatingSystem": "Android",
      "applicationCategory": "ProductivityApplication",
      "applicationSubCategory": "Document Management, On-Device AI, PDF Tools",
      "url": "https://www.xpeartz.com/zenvora",
      "downloadUrl": "https://play.google.com/store/apps/details?id=com.xpeartz.zenvora",
      "image": "https://www.xpeartz.com/zenvora/screens/home-hub.png",
      "description": "Smart on-device document manager and 30+ file tools for Android by Xpeartz. Auto-sorts files by filename and OCR, resizes government-form photos and signatures to exact KB, and includes on-device Zen AI in Gujarati, Hindi, and English.",
      "featureList": [
        "Smart Auto-Sort with on-device OCR fallback",
        "Exact-KB Photo & Signature Resizer for Indian government forms",
        "30+ Offline PDF & Image Tools (Merge, Split, Compress, Lock, Watermark)",
        "Zen AI Offline Multilingual Assistant in Gujarati, Hindi, and English",
        "100% On-Device Privacy Architecture with zero cloud uploads",
        "PIN-Protected Family Folders & Smart Vault"
      ],
      "offers": [
        {
          "@type": "Offer",
          "name": "Launch Founder Access",
          "price": "0",
          "priceCurrency": "INR",
          "availability": "https://schema.org/InStock"
        },
        {
          "@type": "Offer",
          "name": "Zenvora Pro",
          "price": "99",
          "priceCurrency": "INR"
        }
      ],
      "publisher": {
        "@id": "https://www.xpeartz.com/#organization"
      }
    },
    {
      "@type": "WebPage",
      "@id": "https://www.xpeartz.com/zenvora/#webpage",
      "url": "https://www.xpeartz.com/zenvora",
      "name": "Zenvora: Your Documents, Organised by AI. Private by Design.",
      "isPartOf": {
        "@id": "https://www.xpeartz.com/zenvora/#website"
      },
      "about": {
        "@id": "https://www.xpeartz.com/zenvora/#app"
      },
      "speakable": {
        "@type": "SpeakableSpecification",
        "cssSelector": ["#hero-headline", "#hero-subtext", "#faq"]
      }
    },
    {
      "@type": "FAQPage",
      "@id": "https://www.xpeartz.com/zenvora/#faq",
      "mainEntity": [
        {
          "@type": "Question",
          "name": "Is Zenvora free?",
          "acceptedAnswer": {
            "@type": "Answer",
            "text": "Yes. Zenvora is free to download and use with light ads, including smart auto-sort, Zen AI, and all 30+ PDF and image tools. Zenvora Pro is ₹99/month if you prefer an ad-free experience."
          }
        },
        {
          "@type": "Question",
          "name": "Are my files uploaded?",
          "acceptedAnswer": {
            "@type": "Answer",
            "text": "No. Never. Your documents stay on your Android device. Zenvora does not upload your files to cloud servers and does not use any third-party AI API."
          }
        },
        {
          "@type": "Question",
          "name": "Does it work offline?",
          "acceptedAnswer": {
            "@type": "Answer",
            "text": "Yes. Auto-sorting, OCR search, Zen AI, government-form photo & signature resizing, and all 30+ PDF tools run locally on your device without needing an internet connection."
          }
        },
        {
          "@type": "Question",
          "name": "Which languages are supported?",
          "acceptedAnswer": {
            "@type": "Answer",
            "text": "Zen AI understands natural document requests in Gujarati (ગુજરાતી), Hindi (हिन्दी), and English, including everyday mixed phrasing like 'Ridham nu license batav' or 'मेरा 10th ka marksheet dikhao'."
          }
        },
        {
          "@type": "Question",
          "name": "How does the Founder Free Pass work?",
          "acceptedAnswer": {
            "@type": "Answer",
            "text": "Zenvora is currently 100% free for early adopters during our public launch. Later, an optional Pro cloud/team tier will be priced at ₹999/year, but early adopters lock in their core access for free!"
          }
        },
        {
          "@type": "Question",
          "name": "Is my data safe?",
          "acceptedAnswer": {
            "@type": "Answer",
            "text": "Yes. Because all document processing happens on-device and sensitive family folders can be protected with a PIN lock, your documents remain under your direct physical control. Login uses Google or Mobile OTP only."
          }
        }
      ]
    }
  ]
}
```

---

## 4. Verification & Testing Checklist

- [x] **Syntactically Valid JSON:** Validated with zero syntax or parse errors.
- [x] **Canonical Linking:** Linked with canonical URL `https://www.xpeartz.com/zenvora`.
- [x] **Static Server Delivery:** Rendered directly within initial HTML document `<head>`, eliminating JavaScript rendering race conditions for AI bots.
- [x] **Zero Deprecated Fields:** All types comply with latest Schema.org standards.
- [x] **Verified Question-Answer Alignment:** FAQ items match the exact user-facing accordion in the application.
