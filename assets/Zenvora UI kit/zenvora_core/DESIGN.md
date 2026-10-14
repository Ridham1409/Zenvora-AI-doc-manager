---
name: Zenvora Core
colors:
  surface: '#faf8ff'
  surface-dim: '#cfd9fd'
  surface-bright: '#faf8ff'
  surface-container-lowest: '#ffffff'
  surface-container-low: '#f2f3ff'
  surface-container: '#eaedff'
  surface-container-high: '#e2e7ff'
  surface-container-highest: '#dae2ff'
  on-surface: '#101a35'
  on-surface-variant: '#434654'
  inverse-surface: '#26304b'
  inverse-on-surface: '#eef0ff'
  outline: '#737685'
  outline-variant: '#c3c6d6'
  surface-tint: '#1f55ce'
  primary: '#0045bc'
  on-primary: '#ffffff'
  primary-container: '#2d5fd8'
  on-primary-container: '#e2e6ff'
  inverse-primary: '#b4c5ff'
  secondary: '#006684'
  on-secondary: '#ffffff'
  secondary-container: '#5fd0fe'
  on-secondary-container: '#005872'
  tertiary: '#005c3e'
  on-tertiary: '#ffffff'
  tertiary-container: '#007751'
  on-tertiary-container: '#83ffc6'
  error: '#ba1a1a'
  on-error: '#ffffff'
  error-container: '#ffdad6'
  on-error-container: '#93000a'
  primary-fixed: '#dbe1ff'
  primary-fixed-dim: '#b4c5ff'
  on-primary-fixed: '#00174b'
  on-primary-fixed-variant: '#003da9'
  secondary-fixed: '#bee9ff'
  secondary-fixed-dim: '#68d3ff'
  on-secondary-fixed: '#001f2a'
  on-secondary-fixed-variant: '#004d64'
  tertiary-fixed: '#6ffbbe'
  tertiary-fixed-dim: '#4edea3'
  on-tertiary-fixed: '#002113'
  on-tertiary-fixed-variant: '#005236'
  background: '#faf8ff'
  on-background: '#101a35'
  surface-variant: '#dae2ff'
typography:
  headline-lg:
    fontFamily: Plus Jakarta Sans
    fontSize: 32px
    fontWeight: '700'
    lineHeight: 40px
  headline-lg-mobile:
    fontFamily: Plus Jakarta Sans
    fontSize: 26px
    fontWeight: '700'
    lineHeight: 34px
  headline-md:
    fontFamily: Plus Jakarta Sans
    fontSize: 22px
    fontWeight: '700'
    lineHeight: 28px
  headline-sm:
    fontFamily: Plus Jakarta Sans
    fontSize: 18px
    fontWeight: '600'
    lineHeight: 24px
  title-md:
    fontFamily: Plus Jakarta Sans
    fontSize: 16px
    fontWeight: '600'
    lineHeight: 22px
  body-lg:
    fontFamily: Plus Jakarta Sans
    fontSize: 16px
    fontWeight: '400'
    lineHeight: 24px
  body-md:
    fontFamily: Plus Jakarta Sans
    fontSize: 14px
    fontWeight: '400'
    lineHeight: 20px
  body-sm:
    fontFamily: Plus Jakarta Sans
    fontSize: 12px
    fontWeight: '400'
    lineHeight: 16px
  label-lg:
    fontFamily: Plus Jakarta Sans
    fontSize: 14px
    fontWeight: '600'
    lineHeight: 20px
  label-md:
    fontFamily: Plus Jakarta Sans
    fontSize: 12px
    fontWeight: '600'
    lineHeight: 16px
  label-sm:
    fontFamily: Plus Jakarta Sans
    fontSize: 10px
    fontWeight: '700'
    lineHeight: 14px
rounded:
  sm: 0.25rem
  DEFAULT: 0.5rem
  md: 0.75rem
  lg: 1rem
  xl: 1.5rem
  full: 9999px
spacing:
  gutter: 1rem
  gutter-sm: 0.75rem
  gutter-lg: 1.5rem
  margin: 1rem
  margin-mobile: 1rem
  margin-tablet: 1.5rem
  space-xs: 0.25rem
  space-sm: 0.5rem
  space-md: 1rem
  space-lg: 1.5rem
  space-xl: 2rem
---

## Brand & Style

This design system embodies the security, clarity, and uncompromising precision of an offline-first, privacy-driven mobile document manager. It bridges fintech-grade reliability with the organic tactility of modern Android Material 3 surfaces.

### Emotional Profile
- **Trust & Sovereign Privacy:** Users feel that their sensitive documents, legal credentials, and biometric vault data are impenetrable and locally controlled.
- **Serenity & Efficiency:** High visual noise is eradicated. Information architecture prioritizes rapid scanning, immediate retrieval, and tactile confirmation of file operations.
- **Precision Craft:** Subtle layered geometry, crisp typography, and luminous cyan-to-royal gradients introduce a high-end, premium utility vibe.

### Design Movement: Modern Tactile Material
The visual language merges Material 3 container paradigms with soft, directional light casting and luminous accents:
- **Atmospheric Blue Shading:** Surfaces do not rely on harsh grey drop shadows; depth is simulated via soft, diffused royal blue occlusion tints (`rgba(45, 95, 216, 0.08)`).
- **Smooth Geometry:** Generous 20–24px container corners provide an ergonomic, touch-friendly canvas that balances formal file metadata with friendly ergonomics.
- **Functional Color Slicing:** Dedicated category accents allow instantaneous cognitive parsing of disparate life files (identity cards, financial statements, educational certificates).

## Colors

The palette is engineered around high legibility, blue-spectrum confidence, and instant file category discrimination.

### Core Brand & Gradients
- **Primary Accent:** `#2D5FD8` (Royal Blue) — interactive elements, active navigation states, primary buttons, and key progress indicators.
- **Secondary Accent:** `#4FC3F0` (Sky Cyan) — highlights, subtle glowing accents, and gradient terminal stops.
- **Brand Signature Gradient:** `linear-gradient(135deg, #2D5FD8 0%, #4FC3F0 100%)` applied to primary actions, floating action buttons (FABs), file scan triggers, and hero vault status cards.

### Text & Neutral Architecture
- **Text Primary (Titles & Headers):** Deep Navy `#1B2540` provides rich contrast without the harshness of pure black.
- **Text Secondary (Subtitles & Meta):** Slate `#64708A` for file sizes, timestamps, and secondary labels.
- **Text Disabled / Border Base:** `#D9E2EC` / `#E8EEF5`.

### Surfaces & Theming Modes
- **Light Mode Canvas:** `#F6F8FC` (Cool Off-White). Surface Cards: `#FFFFFF`.
- **Dark Mode Canvas:** `#0E1424` (Deep Space Navy). Dark Surface Containers: `#161D33`. Elevated Modals: `#1F2947`.

### Semantic State System
- **Success:** `#22C55E` (File synced, encrypted, or saved).
- **Warning:** `#F59E0B` (Low storage, unencrypted backup alert).
- **Error:** `#EF4444` (Corrupted file, failed PIN, deletion alert).

### Categorical Document Chips & Badges
- **Identity & Legal:** `#2D5FD8` (Blue)
- **Finance & Taxes:** `#10B981` (Emerald)
- **Education & Diplomas:** `#8B5CF6` (Violet)
- **Business & Contracts:** `#F59E0B` (Amber)
- **Certificates & Licenses:** `#0D9488` (Teal)
- **Unsorted / Other:** `#64748B` (Slate)

## Typography

Typography is set exclusively in **Plus Jakarta Sans**, utilizing its geometric proportions and humanist curves to convey clarity and contemporary authority.

### Hierarchy Guidelines
- **Vault Numbers & Metrics:** Large numerical counters (e.g., storage capacity, file counters) use `headline-lg` with tabular figures where available.
- **Card Headings & File Names:** Set using `title-md` or `headline-sm` with a semi-bold cut (`fontWeight: 600`) to remain sharp even against dense listings.
- **File Metadata & Timestamps:** Always rendered in `body-sm` using Slate `#64708A` to establish immediate secondary hierarchy beneath primary document titles.
- **Micro Tags & Category Pills:** Rendered in `label-sm` with upper/title casing and tight tracking for instant tag identification.

## Layout & Spacing

The layout model is optimized around mobile ergonomics, vertical single-hand interaction paths, and Android navigation bars.

### Mobile Grid Architecture
- **Primary Grid:** 4-column fluid layout on mobile viewports (<600px), expanding to 8 columns on foldable/tablet screens (600–840px).
- **Horizontal Screen Edge Margins:** Default `16px` (`margin-mobile`), scaled to `24px` on tablet configurations.
- **Gutter Rhythm:** `16px` for main item grids (e.g., 2-column document tile views) and `12px` for compact thumbnail arrangements.

### Vertical Stacking & Spacing
- **Micro Rhythm (`space-xs` = 4px, `space-sm` = 8px):** Used between document titles and file format extensions, or icon-to-label inline pairings.
- **Component Padding (`space-md` = 16px):** Standard internal padding for cards, search input fields, and bottom sheet dialogs.
- **Structural Separation (`space-lg` = 24px, `space-xl` = 32px):** Used to isolate distinct sections, such as "Recent Documents," "Tool Vault," and "Storage Overview."
- **Safe Areas:** Explicit bottom padding of `80px` accommodates navigation bars, floating quick-scan bars, and system gestures.

## Elevation & Depth

Visual depth follows a soft chromatic occlusion strategy, avoiding generic smoky grey shadows in favor of ambient navy/blue lighting.

### Elevation Levels

#### Level 0 (Canvas Base)
- **Light:** `#F6F8FC`, flat.
- **Dark:** `#0E1424`, flat.

#### Level 1 (Resting Cards & File Rows)
- **Light:** Surface `#FFFFFF`, border `1px solid rgba(226, 232, 240, 0.8)`, shadow: `0 4px 16px -2px rgba(45, 95, 216, 0.06), 0 2px 6px -1px rgba(45, 95, 216, 0.04)`.
- **Dark:** Surface `#161D33`, border `1px solid rgba(255, 255, 255, 0.05)`, shadow: `0 4px 20px -2px rgba(0, 0, 0, 0.4)`.

#### Level 2 (Active States, Dropdowns & Scrolled App Bars)
- **Light:** Surface `#FFFFFF`, shadow: `0 8px 24px -4px rgba(45, 95, 216, 0.12), 0 4px 8px -2px rgba(45, 95, 216, 0.06)`.
- **Dark:** Surface `#1B2540`, shadow: `0 8px 24px -4px rgba(0, 0, 0, 0.6)`.

#### Level 3 (Floating Action Button, Modals & Bottom Sheets)
- **Light:** Gradient or White surface, shadow: `0 16px 36px -6px rgba(45, 95, 216, 0.22), 0 6px 12px -3px rgba(45, 95, 216, 0.1)`.
- **Dark:** Surface `#1F2947`, shadow: `0 16px 40px -6px rgba(0, 0, 0, 0.75)`.

### Tactile Edge Lighting
Cards and modal overlays in dark mode incorporate a continuous `1px` top-highlight border with linear opacity (`rgba(255, 255, 255, 0.08)` to `rgba(255, 255, 255, 0.01)`) to preserve clean silhouettes against deep blue-black backdrops.

## Shapes

The design system employs a structured, friendly curvature scale aligned with Material 3 expressive principles.

### Curvature Tokens
- **Pill (9999px):** Applied to category badges, status chips, search bars, filter toggles, and compact action pills.
- **Button / Input Curve (16px):** Applied to interactive buttons, form input fields, selection tiles, and segmented control segments.
- **Card & Container Curve (20px – 24px):** Standard card containers use `20px` border-radius; primary hero cards, file preview widgets, and bottom sheet top sheets utilize `24px` border-radius.
- **Thumbnails & File Icons (12px):** PDF, Image, and Document mime-type preview containers use `12px` to sit cleanly inside outer `20px` parent cards without corner collision.

## Components

### Buttons
- **Primary Action (Brand Gradient):** Background `linear-gradient(135deg, #2D5FD8 0%, #4FC3F0 100%)`, text `#FFFFFF`, border-radius `16px`, height `52px` (mobile touch target), padding horizontal `24px`. Pressed state scales down slightly to `0.98` with enhanced ambient cyan spread.
- **Secondary (Tonal Blue):** Background `rgba(45, 95, 216, 0.08)`, text `#2D5FD8`, border-radius `16px`, height `48px`.
- **Destructive:** Background `rgba(239, 68, 68, 0.1)`, text `#EF4444`, border-radius `16px`.
- **Floating Action Button (Scan / New Tool):** Circle or smooth squircle (`56px × 56px`), primary gradient fill, white icon, Level 3 floating blue shadow.

### Chips & Filter Tags
- **Shape:** Full pill (`9999px`).
- **Category Filter Chips (Inactive):** Background `#FFFFFF` (Dark: `#161D33`), border `1px solid #E2E8F0` (Dark: `rgba(255,255,255,0.08)`), text `#64708A`.
- **Category Filter Chips (Active):** Tinted categorical background at `12%` opacity, colored categorical label, matching `1.5px` border. For example, Finance uses `#10B981` border with text `#059669`.

### Document Cards & List Items
- **Grid File Card:** Radius `20px`, surface white, padding `16px`. Features an upper document preview zone (aspect 4:3) with `12px` rounded corners, lower title in `title-md`, file size/date in `body-sm`, and a top-right overflow action icon.
- **List File Row:** Horizontal flex container, height `72px`, icon avatar `48px × 48px` with rounded `12px` corner, single-line truncated title, subtitle metadata row, and right-aligned security lock or status dot.

### Input Fields & Search Bars
- **Search Surface:** Pill or `16px` rounded container, height `50px`, background `#FFFFFF` (Dark: `#161D33`), leading search magnifying icon in `#64708A`, trailing microphone or QR scan action.
- **Form Inputs:** Border `1.5px solid #E2E8F0` (Dark: `rgba(255,255,255,0.1)`), radius `16px`, inner padding `16px`. Focus state transitions border to `#2D5FD8` with a 3px soft blue glow ring `rgba(45, 95, 216, 0.15)`.

### Checkboxes & Selection Controls
- **Checkbox:** `20px × 20px`, rounded `6px`. Unchecked has `2px` slate border. Checked state morphs into a solid `#2D5FD8` fill with a crisp white check vector.
- **Radio Buttons:** Outer ring `20px`, stroke `2px`. Selected state displays an inner filled circle `#2D5FD8` sized at `10px`.

### Vault & Tool Widgets (Specialized)
- **Security Lock Pill:** Micro-badge indicating "AES-256 Offline Encrypted" with an emerald lock glyph, height `24px`, background `rgba(16, 185, 129, 0.1)`, text `#10B981`, font size `10px`.
- **Storage Meter Bar:** Height `8px`, track background `#E8EEF5` (Dark: `#1F2947`), fill bar rendered with multi-stop categorical gradient reflecting storage breakdown.