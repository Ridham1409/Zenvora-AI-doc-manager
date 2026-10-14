# Zenvora UI Architecture & Design System Freeze

**Date:** 2026-10-06  
**Status:** FROZEN  
**Framework:** Jetpack Compose + Material 3 (UDF Pattern)

---

## 1. Unidirectional Data Flow (UDF) Architecture

Zenvora enforces strict Unidirectional Data Flow across all screens:

```
┌─────────────────────────────────────────────────────────────┐
│                       COMPOSE SCREEN                        │
│            Renders ScreenUiState · Emits UiEvents           │
└──────────────────────────────┬──────────────────────────────┘
                               │ Emits User Action (e.g. onFavoriteClicked)
┌──────────────────────────────▼──────────────────────────────┐
│                         VIEWMODEL                           │
│     Executes Domain UseCases · Emits Single StateFlow       │
└──────────────────────────────┬──────────────────────────────┘
                               │ StateFlow<ScreenUiState>
┌──────────────────────────────▼──────────────────────────────┐
│                    SCREEN STATE EMISSION                    │
│   Loading · Empty · Success · Processing · Error · PermDenied│
└─────────────────────────────────────────────────────────────┘
```

---

## 2. Universal Screen State Model

Every feature screen implements a typed sealed interface hierarchy:

```kotlin
sealed interface ScreenUiState<out T> {
    data object Loading : ScreenUiState<Nothing>
    data object Empty : ScreenUiState<Nothing>
    data class Success<T>(val data: T) : ScreenUiState<T>
    data class Processing(val progress: Float, val statusMessage: String) : ScreenUiState<Nothing>
    data class Error(val error: ZenvoraError, val canRetry: Boolean) : ScreenUiState<Nothing>
    data class PermissionDenied(val permission: String) : ScreenUiState<Nothing>
}
```

---

## 3. Navigation Graph & Screen Registry (`ZenvoraNavHost`)

```kotlin
sealed interface ScreenRoute {
    // Top-Level Bottom Navigation Tabs
    data object Home : ScreenRoute
    data object Documents : ScreenRoute
    data object Tools : ScreenRoute
    data object Settings : ScreenRoute

    // Sub-Screen Workflows
    data class DocumentDetail(val documentId: String) : ScreenRoute
    data object TargetKbCompressor : ScreenRoute
    data object ImageToPdf : ScreenRoute
    data object PdfTools : ScreenRoute
    data class ClassificationReview(val documentId: String) : ScreenRoute
}
```

### Screen Inventory & Responsibilities
- **S01 Home (`HomeScreen`):** Overview greeting, document count summary, search bar, quick tool actions, horizontal category chips, recent and favorite document feed.
- **S02 Documents (`DocumentsScreen`):** Full document library with tab filters (All, Recent, Favorites, Categories), sorting, and search.
- **S03 Document Detail (`DocumentDetailScreen`):** Document preview canvas, concise metadata pane, bottom action bar (Open, Share, Rename, Favorite, Change Category, Delete).
- **S04 Tools (`ToolsScreen`):** Catalog grouped by user intent (PDF Tools vs. Image Tools vs. Government Presets).
- **S05 Target KB Compressor (`CompressorScreen`):** Source preview, preset selectors (20/50/100/200/500 KB + Custom), live output estimate, and save/share actions.
- **S06 Image to PDF (`ImageToPdfScreen`):** Multi-image selection, drag-and-drop page reordering grid, PDF creation preview.
- **S07 Processing Screen (`ProcessingScreen`):** Non-blocking progress indicator with step description and cancel button.
- **S08 Classification Review Modal (`ClassificationReviewModal`):** Confidence card with suggested category/title and instant user correction options.
- **S09 Settings (`SettingsScreen`):** Theme toggle, default save paths, privacy dashboard, Pro info, About.

---

## 4. Design System Tokens Contract in Compose

### Color Tokens (`ZenvoraColors`)
```kotlin
object ZenvoraColors {
    // Brand Accents
    val PrimaryLight = Color(0xFF2B4C7E)
    val PrimaryDark = Color(0xFF4C72A8)
    
    // Backgrounds & Surfaces
    val BackgroundLight = Color(0xFFF8F9FA)
    val BackgroundDark = Color(0xFF121417)
    val SurfaceLight = Color(0xFFFFFFFF)
    val SurfaceDark = Color(0xFF1E2228)
    
    // Glass Surface Tokens (Translucent Overlays)
    val GlassSurfaceLight = Color(0xD1FFFFFF) // 82% White
    val GlassSurfaceDark = Color(0xD11E2228)  // 82% Dark Slate
    val GlassBorderLight = Color(0x1A000000)
    val GlassBorderDark = Color(0x26FFFFFF)

    // Semantic Status Colors
    val Success = Color(0xFF2E7D32)
    val Error = Color(0xFFC62828)
    val Warning = Color(0xFFEF6C00)
}
```

### Typography Tokens (`ZenvoraTypography`)
- **DisplayLarge:** 32sp / Bold / Letter-spacing -0.5sp
- **TitleLarge:** 22sp / SemiBold
- **TitleMedium:** 18sp / SemiBold
- **BodyLarge:** 16sp / Regular / Line-height 24sp
- **BodyMedium:** 14sp / Regular / Line-height 20sp
- **LabelLarge:** 14sp / Medium (Buttons, Chips)
- **LabelSmall:** 11sp / Regular (Badges, Metadata)

### Spacing & Shape Tokens
- `SpacingTokens`: `ExtraSmall = 4.dp`, `Small = 8.dp`, `Medium = 12.dp`, `Large = 16.dp`, `ExtraLarge = 24.dp`, `Huge = 32.dp`.
- `ShapeTokens`: `Small = RoundedCornerShape(8.dp)`, `Medium = RoundedCornerShape(12.dp)`, `Card = RoundedCornerShape(16.dp)`, `BottomSheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)`, `Pill = CircleShape`.

---

## 5. Accessibility Contract
1. **Touch Target Sizing:** Minimum `48dp × 48dp` for all buttons, chips, and list rows via `Modifier.minimumInteractiveComponentSize()`.
2. **Contrast Standards:** Minimum **4.5:1** contrast ratio for regular body text; **3:1** for large titles and interactive icons against all surfaces.
3. **Screen Reader (TalkBack):** Explicit `contentDescription` on all icon controls; `Modifier.semantics(mergeDescendants = true)` on document cards.
4. **Font Scaling:** Layouts must reflow cleanly without text truncation at 200% Android system font scaling.
