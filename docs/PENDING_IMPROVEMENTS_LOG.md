# Zenvora — Pending Improvements & UX Enhancements Log

This document tracks all real-world issues, UX friction points, and feature adjustments observed by the founder during hands-on testing.

---

## 📋 Status Overview
- **Completed in v1.0.11**: Items 1, 2, 4, 5, 6, 7, 9
- **Completed in v1.0.12 (Current Build)**:
  - **Item 10 & 15**: 7-Checkpoint Expiry Reminders (30d, 15d, 7d, 3d, 2d, 1d, 0d) + Firestore Cloud Metadata Sync (`users/{uid}/reminders`) + Admin Panel `UserDetailsModal` Active Expiry Reminders & 1-click Nudge
  - **Item 13**: Folder / Subfolder Hierarchical Back Navigation & State Preservation Fix (`DocumentsScreen.kt`)
  - **Item 16**: Navigation Drawer Clean-up (Removed redundant Import & Scan options)
  - **Agency Polish (v12)**: Haze Real Frosted Glass Blur (`dev.chrisbanes.haze:haze:1.5.3`) on Bottom Navbar, Drawer & Onboarding + Tactile Haptics & Spring Physics (`bouncyClick`) + Onboarding CTA & Safe-Area Fix + Dark Mode Sign-In Fix
- **Remaining / Targeted Next**: Items 3, 8, 11, 12, 14
- **Major Milestone v2.1 (Production & Marketing Launch)**:
  - Agency-grade Motion/Physics Overhaul (`Compottie`/Lottie micro-animations, `SharedTransitionLayout`), Contextual Paywall Psychology, Tier-based Golden/Ambient Glows, and Revenue Hooks (Branding on PDF, Lifetime VIP, Govt Exam Vault).

---

## 📋 Identified Improvement Items

### Item 1: Onboarding Mandatory Login Friction (Critical Conversion Fix)
* **Status**: ✅ **COMPLETED IN v1.0.11** (Added "Continue as Guest" flow with confirmation dialog & deferred auth for premium features).

---

### Item 2: Login Screen Profile Data (Remove Birth Date & Add International Country Code Selector)
* **Status**: ✅ **COMPLETED IN v1.0.11** (Removed Date of Birth field; added dynamic international dialing code helper with flexible phone validation).

---

### Item 3: Universal Responsive Layout & System Window Insets Overhaul (Zero Crop, Zero Unwanted Gaps)
* **Problem**:
  * Inconsistent visual hierarchy, system status bar overlaps, and awkward gaps on various device aspect ratios.
* **Required Solution**:
  * Comprehensive safe-area insets audit across all screens (`statusBarsPadding`, `navigationBarsPadding`).
* **Status**: ⏳ Pending batch implementation.

---

### Item 4: Target-KB Compression Engine Bug (File Size Bloating Instead of Reducing)
* **Status**: ✅ **COMPLETED IN v1.0.11** (Implemented multi-pass resolution downscaling with high JPEG quality, strict mathematical ceiling `compressedBytes <= min(originalBytes, targetBytes)`, eliminating file inflation).

---

### Item 5: Rate Us Play Store Redirection & Navigation Drawer Footer Branding
* **Status**: ✅ **COMPLETED IN v1.0.11** (Direct Play Store intent `market://` with web fallback added; official Xpeartz attribution badge placed in navigation drawer).

---

### Item 6: Push Notification Inbox Synchronization & Mock Data Removal
* **Status**: ✅ **COMPLETED IN v1.0.11** (Purged hardcoded welcome notices; integrated Firestore cloud sync for announcements and background FCM payloads into in-app notification center).

---

### Item 7: PDF Viewer AI Experience & "Xpeartz AI" Rebranding
* **Status**: ✅ **COMPLETED IN v1.0.11** (Clean 0.88f swipeable sheet with instant open, compact `✨ 3` credit chip, transparent Xpeartz AI logo, and unified Xpeartz branding).

---

### Item 8: Offline AI Graceful Notice & Local Privacy Status Banner
* **Problem**:
  * When offline, generic network timeouts appear instead of highlighting 100% on-device OCR privacy.
* **Required Solution**:
  * Show sleek status banner: `"🛡️ Offline Mode: On-Device Local OCR active. Extracted 100% privately."`
* **Status**: ⏳ Pending batch implementation.

---

### Item 9: Elegant Clickable Zenvora Logo Badge on Exported PDFs
* **Status**: ✅ **COMPLETED IN v1.0.11** (Added 10% larger minimalist `[Logo] Zenvora - AI Document Manager` badge stamped on all exported/shared pages with clickable Play Store link; internal viewer remains 100% clean).

---

### Item 10: 100% Offline Document Expiry & Renewal Alert Engine
* **Problem**:
  * Documents (PUC, Driving Licence, Insurance, Passport) expire without user awareness, leading to fines.
* **Required Solution**:
  * On-device OCR expiry detection + manual expiry scheduling via Android `AlarmManager` and Room DB (`document_reminders`) with 7-day, 3-day, and same-day notifications.
* **Status**: ⏳ Database models and scheduler code created; UI integration on Document Detail Screen pending.

---

### Item 11: Scanned Document Aspect Ratio Distortion & Image Stretching Bug (Critical)
* **Problem**:
  * When scanning a document (e.g. parent's ID / paperwork), the photo appears normal in the initial camera preview, but when reopening or sharing the cropped result later, the image is severely **stretched and distorted**.
  * The aspect ratio of the cropped quadrilateral is not preserved; perspective homography forces arbitrary output dimensions without respecting the true physical aspect ratio (e.g., A4: 1:1.414, ID card: 1.586).
* **Root Cause Diagnosis**:
  * **Coordinate Space Mismatch**: CameraX `ImageAnalysis` (used for edge detection) runs at a different aspect ratio / resolution (e.g. 4:3 or 1280x720) compared to `ImageCapture` (e.g. full-sensor 16:9 or 4000x3000). Applying normalized (0..1) corners from analysis directly to the captured image distorts the quadrilateral.
  * **Perspective Rectification Distortion in `DocumentScanProcessor.kt`**: `applyPerspectiveCorrection` computes `destWidth = max(topWidth, bottomWidth)` and `destHeight = max(leftHeight, rightHeight)`. Under angled/tilted shots, optical perspective foreshortening makes top width smaller than bottom width and compresses vertical height, resulting in unnatural squishing or stretching when mapped to a rectangle.
  * **Viewer ContentScale**: Viewing screens or thumbnail views may apply `ContentScale.FillBounds` or improper aspect constraints instead of `ContentScale.Fit`.
* **Required Solution**:
  * **Strict Sensor-to-Capture Matrix Mapping**: Normalize detected quadrilateral corners precisely against the high-resolution capture bitmap's actual pixel dimensions.
  * **Aspect-Ratio Preserving Homography**: Implement geometric deskewing that calculates true aspect ratio using intrinsic camera projection or snaps to standard document ratios (A4 / Letter / ID) when detected.
  * **Universal `ContentScale.Fit` Verification**: Ensure all preview, detail, and sharing viewers maintain strict aspect ratio without stretching.
* **Status**: ⏳ Pending batch implementation.

---

### Item 12: Smart Scanner Document Edge Detection & Boundary Precision Overhaul
* **Problem**:
  * The automatic edge detector in `SmartScannerScreen` frequently fails to detect document boundaries accurately, especially under uneven lighting, textured table backgrounds, or soft paper edges.
* **Required Solution**:
  * **Enhanced Adaptive Edge Detection**: Combine Otsu/adaptive thresholding with morphological closing and Canny edge detection.
  * **Convex Hull & Quadrilateral Fitting**: Fit 4-point convex hulls with geometric plausibility checks (minimum 15% frame area, valid angles between 60° and 120°).
  * **Smooth Corner Stabilization**: Apply exponential moving average (EMA) to detected corners between preview frames to stop jittering.
  * **Clear Fallback Guide Overlay**: When confidence is low, gracefully display a standard document frame guide (A4 rectangle) so the user captures cleanly without manual struggle.
* **Status**: ⏳ Pending batch implementation.

---

### Item 13: Folder Back Navigation Stack Bug (Unexpected Pop to Home)
* **Problem**:
  * When a user navigates into a subfolder or folder view in the Documents/Folders section and presses the device back button or top back arrow, the app pops the entire navigation stack and jumps straight to the Home screen instead of returning to the root/parent folder level.
* **Root Cause Diagnosis**:
  * In `ZenvoraNavHost.kt` or `DocumentsScreen.kt`, folder navigation uses a flat route or lacks intermediate backstack entries, or the `BackHandler` does not consume the back event when `currentFolderId != null`.
* **Required Solution**:
  * In `DocumentsScreen.kt`, add an explicit `BackHandler(enabled = currentFolder != null)` that sets `currentFolder = null` (or navigates to parent folder) instead of delegating to system back.
  * Verify top-bar back arrow logic so it always navigates hierarchically: `Subfolder -> Root Folder -> Home`.
* **Status**: ⏳ Pending batch implementation.

---

### Item 14: Notifications Screen Inbox Card Layout & Action Button Placement Polish
* **Problem**:
  * In `NotificationsScreen.kt`, the layout and visual hierarchy of notification cards in v1.0.11 look unpolished.
  * Interactive action buttons (e.g. "Open Link", "View Update") and Delete/Mark as Read buttons are awkwardly placed, causing uneven card padding and visual clutter.
* **Required Solution**:
  * **Polished Card Design**: Restructure notification cards with clean visual hierarchy: distinct unread indicator dot, bold title, timestamp badge, clean body text.
  * **Proper Button Placement**: Position the primary action CTA button cleanly at the bottom right of the card, with secondary icon actions (Delete / Mark as Read) neatly placed in the top right corner.
  * **Consistent Responsive Spacing**: Standardize padding (`16.dp` card padding, `8.dp` item spacing) and elevation to match the app's 10x design system.
* **Status**: ⏳ Pending batch implementation.

---

### Item 15: Document Expiry Reminder Cloud Sync & Admin Panel Visibility (v12 Core Feature)
* **Problem**:
  * Currently, when users schedule an expiry alert for a document (e.g. PUC, Driving License, Insurance, Passport, or custom certificates), the data is stored **only inside their local phone SQLite database (`document_reminders`)**.
  * The cloud database and Admin Panel have zero visibility into which documents have active expiry deadlines, when they expire, or which users are nearing expiry. This prevents the admin from tracking renewal retention, assessing document usage, and sending proactive push reminders.
* **Required Solution**:
  1. **Android App Telemetry Sync (`DocumentDetailViewModel.kt` & `UserTelemetryManager.kt`)**:
     * When an expiry reminder is created or updated, sync its metadata to Firebase Firestore under `users/{uid}/reminders/{reminderId}`.
     * Stored fields:
       * `id`: Unique reminder UUID.
       * `documentId`: Local document reference ID.
       * `documentTitle`: Document display name (e.g., "Car_Insurance_2025.pdf", "Driving_License.pdf").
       * `reminderType`: Category tag (`"PUC"`, `"DRIVING_LICENSE"`, `"INSURANCE"`, `"PASSPORT"`, `"CUSTOM"`).
       * `expiryTimestamp`: Epoch millisecond timestamp of expiry.
       * `expiryDateFormatted`: Human-readable date string (e.g., `"14 Oct 2026"`).
       * `createdAt`: Creation epoch millisecond.
       * `isDismissed`: Boolean flag.
     * When deleted or dismissed in the app, delete/mark the corresponding Firestore document.
     * **Strict Privacy Assertion**: Zero binary document contents, zero photos, and zero raw OCR text are transmitted. Only lightweight metadata is synchronized.
  2. **Admin Dashboard Visibility (`UserDetailsModal.tsx` & `/api/users`)**:
     * Add a dedicated **"⏰ Active Expiry Reminders"** section inside `UserDetailsModal.tsx`.
     * Render each reminder with:
       * Document Title & Type badge.
       * Expiry date and dynamic countdown badge (e.g., `⚠️ Expiring in 4 days` or `🟢 120 days left`).
       * 1-Click Action: **"⚡ Send Renewal Nudge"** pre-filling a targeted push notification directly to that user.
* **Target Version**: 🚀 **Release v12 (v1.0.12 / versionCode 12)**.
* **Status**: ⏳ Queued for v12 implementation.

---

### Item 16: Navigation Drawer Cleanup (Remove Redundant Import & Scan Options)
* **Problem**:
  * In `HomeNavigationDrawerContent.kt`, "Import Documents" and "Scan Document" duplicate the primary `+` FAB action on the Home screen, wasting prime top-level sidebar real estate.
* **Required Solution**:
  * Remove `Import Documents` and `Scan Document` from `HomeNavigationDrawerContent.kt` so the freed space can highlight high-value features (e.g. Pro/VIP Pass or Contextual Tools).
* **Target Version**: 🚀 **Release v12 (v1.0.12 / versionCode 12)**.
* **Status**: ⏳ Queued for v12 implementation.

---
