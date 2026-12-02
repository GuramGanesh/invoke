# GEMINI.md — Invoke Launcher

This file documents the architecture, conventions, system integrations, and invariants of **Invoke** (`org.invokevirtual.launcher`), a Material 3 Expressive Android launcher built with Jetpack Compose.

---

## 1. Project Overview & Tech Stack

- **Package / Application ID**: `org.invokevirtual.launcher`
- **Module Structure**: Single-module Android Gradle project (`:app`)
- **SDK Targets** (`app/build.gradle.kts`):
  - `compileSdk`: Android 17 (`release(37)` with `minorApiLevel = 2`, using `Build.VERSION_CODES.CINNAMON_BUN` APIs with backward-compatible fallbacks)
  - `minSdk`: `26` | `targetSdk`: `37`
  - `JavaVersion.VERSION_17` source/target compatibility (`gradle/gradle-daemon-jvm.properties` specifies daemon toolchain JVM 25)
- **Key Versions** (`gradle/libs.versions.toml`):
  - AGP `9.6.0-alpha06`, Kotlin `2.4.21` (Compose compiler plugin)
  - Compose BOM `2026.11.01`, Material 3 `1.5.0`, Material 3 Adaptive `1.3.0`
  - `androidx.graphics:graphics-shapes` `1.1.0`
  - `androidx.navigationevent:navigationevent-compose` `1.2.0`
  - `androidx.datastore:datastore-preferences` `1.3.0`
- **Kotlin Compiler Opt-Ins** (configured globally in `app/build.gradle.kts`):
  - `androidx.compose.material3.ExperimentalMaterial3Api`
  - `androidx.compose.material3.ExperimentalMaterial3ExpressiveApi`
  - `androidx.compose.foundation.ExperimentalFoundationApi`
  - `androidx.compose.ui.text.ExperimentalTextApi`
- **Dependency Injection**: None—`InvokeApplication` acts as a lightweight manual dependency container exposing lazy singletons (`settingsStore`, `homeCanvasStore`, `quickContactsStore`, `appCatalog`, `widgetHost`, `notificationBadgeStore`).

---

## 2. Core Features & UX Architecture

1. **Living Home Canvas (`ui/home/HomeCanvas.kt`)**
   - Adaptive `LazyVerticalGrid`: `4` columns (compact), `5` columns (medium width), `6` columns (expanded / tablet / unfolded foldable).
   - Mixes **Apps** (`AppTile`), **App Shortcuts** (`ShortcutTile`), **Quick Contacts** (`ContactTile`), **Folders** (`FolderTile`), **Empty Spacers** (`SpacerBlock`), and **Native Android Widgets** (`WidgetBlock`).
   - Supports **Edit Mode** (long-press empty canvas or via dock menu) with live block selection, reordering, preset/custom sizing (`1×1`..`4×2` or custom column/dp sliders), shape morphing, tone/custom color picking, and reset-to-defaults.
   - Gestures: Swipe up anywhere on the home grid to open the **Invoke Sheet**; swipe down to expand the system notification shade (`EXPAND_STATUS_BAR`); optional **Double-Tap to Sleep** on empty space (excluding regions registered in `DoubleTapExclusions`).
   - Handles system pin requests (`ACTION_CONFIRM_PIN_SHORTCUT`, `ACTION_CONFIRM_PIN_APPWIDGET`) in `MainActivity`.

2. **13 Morphing Shapes (`ui/theme/Shapes.kt`)**
   - `TileShapePreset`: `SQUIRCLE`, `CIRCLE`, `PILL`, `LEAF`, `LEAF_ALT`, `ARCH`, `TEARDROP`, `GEM`, `HEXAGON`, `COOKIE`, `CLOVER`, `SOFT_BURST`, `RECTANGLE`.
   - Powered by `androidx.graphics.shapes` (`RoundedPolygon` + `Morph`) via `toAspectPolygon`, `toPressedAspectPolygon`, and `rememberAnimatedContainerMorphShape` so tiles and widgets morph smoothly across both touch press states and arbitrary aspect ratios without allocating `Morph`/`Path` per frame.

3. **Universal Search & App Drawer (`ui/invoke/`)**
   - `InvokeSearchEngine`: Pure-Kotlin ranking & utilities:
     - **App fuzzy matching**: Exact (`110`) → Prefix (`100`) → Word-boundary/camelCase initials (`92`/`88`, e.g., `yt` → YouTube, `gm` → Google Maps) → Word-start (`80`) → Substring (`60–74`) → Ordered subsequence (`20–56`).
     - **Inline Math Evaluator**: Recursive-descent `MathParser` (`+`, `-`, `*`, `/`, `×`, `÷`, parentheses) requiring at least one operator so plain numbers (e.g., `"2026"`) remain normal searches; tap card to copy result.
     - **Quick People Natural Verbs**: Strips prefixes (`call `, `dial `, `text `, `msg `, `sms `, `message `) or matches intent keywords to surface pinned `QuickContact`s with 1-tap Call (`ACTION_DIAL`) and Message (`ACTION_SENDTO`).
     - **Live App Shortcuts**: Debounced (`110ms`) `LauncherApps.ShortcutQuery` search across Personal and Work profiles.
   - **A–Z Segmented List & Haptic Scrubber**: `SegmentedListItem` sections (`#`, `A`–`Z`) with a fast-scroll scrubber rail and morphing letter bubble; `All` / `Pinned` / `Work` filter strip (`InvokeFilter`).
   - **Private Space Vault (`PrivateSpaceCard.kt`)**: Anchored at the bottom of the drawer for Android 15–17 Private Space profiles (`UserManager.USER_TYPE_PROFILE_PRIVATE`).

4. **Workspace Modes (`data/LauncherSettings.kt`)**
   - **Everyday** (`EVERYDAY`): Full Home Canvas.
   - **Deep Focus** (`DEEP_FOCUS`): Outside edit mode, limits `visibleBlocks` to the first `4` blocks and shows a tap-to-return-to-Everyday pill.
   - **Night OLED** (`NIGHT_AMOLED`): Sets `effectiveDarkMode = DARK` and `effectiveAmoledBlack = true`, applying `ColorScheme.toAmoledBlack()` (`#000000` background/surfaces, tonal elevation disabled) without overwriting the user's daytime `darkMode` or `amoledBlack` settings.

5. **Customization Studio (`ui/studio/CustomizationStudioSheet.kt`)**
   - **Color & Palettes**: Material You dynamic wallpaper color (`API 31+`), 4 curated expressive palettes (`TANGERINE`, `SAGE`, `COBALT`, `PLUM`), 2D HSV `InteractiveColorPicker`, and Android 17 system EyeDropper (`Intent.ACTION_OPEN_EYE_DROPPER`).
   - **Timepiece Monument (`TimepieceMonument.kt`)**: 4 clock styles (`EDITORIAL_STACKED`, `KINETIC_SPLIT`, `SHAPE_DIAL`, `MINIMAL_INLINE`), 3 sizes, alignment, tone/custom color, emblem shape, 24h/seconds/AM-PM/date/mode badge, plus live battery & next-alarm glance bar.
   - **Typography**: 4 `LauncherFontPreset` Google Font pairings (`GOOGLE_SANS_FLEX`, `BRICOLAGE`, `PLUS_JAKARTA`, `ROBOTO_FLEX`) mapped across display, headline, and body tokens (`Type.kt`).
   - **Dock, Drawer & System**: Monochrome vs. Full Color icons, label visibility, expressive vs. calm motion, dock style (`TOOLBAR` / `MINIMAL_SEARCH`), up to 4 custom dock apps, drawer transparency, bottom search bar mode (`reverseLayout`), Quick People toggle, notification badge style (`OFF` / `DOT` / `COUNT`), double-tap to sleep, and default launcher prompt.

---

## 3. Directory & File Map

```text
app/src/main/java/org/invokevirtual/launcher/
├── InvokeApplication.kt                 # Manual DI container (stores, AppCatalog, WidgetHostController)
├── MainActivity.kt                      # Single-activity HOME entry point, pin item requests, dialog wiring
├── data/
│   ├── LauncherSettings.kt              # Settings DataStore ("invoke_launcher_settings") & enums
│   ├── HomeCanvasStore.kt               # CanvasBlock/FolderItem models & DataStore ("invoke_home_canvas")
│   ├── QuickContactsStore.kt            # Zero-permission contacts DataStore ("invoke_quick_contacts", max 12)
│   ├── NotificationBadgeStore.kt        # Process-wide StateFlow<Map<BadgeKey, Int>>
│   ├── BentoLayoutStore.kt              # Legacy/auxiliary 5-slot Bento DataStore ("invoke_bento_layout")
│   └── WidgetBoardStore.kt              # Lightweight widget ID DataStore ("invoke_widget_board")
├── system/
│   ├── AppCatalog.kt                    # LauncherApps + UserManager repo, LRU icon cache (96), shortcuts, launch
│   ├── WidgetHostController.kt          # AppWidgetHost (HOST_ID = 0x494E564B) & AppWidgetManager wrapper
│   ├── ContactsPickerHelper.kt          # Android 17 ContactsPickerSessionContract + ACTION_PICK fallback
│   ├── DefaultLauncherHelper.kt         # RoleManager.ROLE_HOME check & settings fallback
│   ├── GooglePageLauncher.kt            # Opens Google Discover/Search page with slide-from-left anim
│   ├── NotificationBadgeListener.kt     # NotificationListenerService with 250ms debounced recount
│   ├── NotificationBadges.kt            # BadgeKey, Launcher3-aligned countBadges(), formatting helpers
│   ├── NotificationAccess.kt            # Notification listener permission check & settings intent
│   ├── ScreenLock.kt                    # DoubleTapAction decision helper & Accessibility settings intent
│   ├── ScreenLockService.kt             # Minimal AccessibilityService for GLOBAL_ACTION_LOCK_SCREEN
│   └── WallpaperScrim.kt                # WallpaperColors observer for bar contrast & scrim calibration
└── ui/
    ├── components/
    │   ├── AppActionSheet.kt            # Long-press sheet: folders, drawer pin, shortcuts, freeform, info, uninstall
    │   ├── ColorPicker.kt               # 2D SV + Hue HSV canvas picker + Android 17 EyeDropper button
    │   ├── MorphingAppTile.kt           # Morphing Bento tile / Focus Capsule primitives
    │   └── NotificationBadge.kt         # LocalNotificationBadges CompositionLocal & dot/count badge UI
    ├── home/
    │   ├── HomeCanvas.kt                # Root Home screen, gestures, grid, edit/inspector bars, sheets
    │   ├── CanvasBlockItem.kt           # App, Shortcut, Contact, Spacer, Folder, Widget block renderers
    │   ├── InvokeDock.kt                # Bottom Toolbar/Search Pill, Vertical Dock, Edit Dock, Block Inspector
    │   ├── TimepieceMonument.kt         # 4 clock faces + live battery/alarm glance bar
    │   ├── FolderModalDialog.kt         # Folder bottom sheet (Bento & Grid modes, inline grid editor) & picker
    │   ├── AddCanvasAppSheet.kt         # Sheet to add Apps, Shortcuts, Folders, or Spacers to Home
    │   ├── DoubleTapExclusions.kt       # Tracks bounds excluded from double-tap-to-sleep
    │   └── BentoStage.kt                # Legacy 2x2 Focus Capsule + 4 Tactile Tiles stage component
    ├── invoke/
    │   ├── InvokeSearchEngine.kt        # Fuzzy app ranking, A-Z grouping, math parser, contact verb ranker
    │   ├── InvokeViewModel.kt           # Combines query, filter, catalog, shortcuts, contacts, pinned apps
    │   ├── InvokeSheet.kt               # Search & App Drawer modal bottom sheet + A-Z scrubber
    │   ├── QuickPeopleSection.kt        # Quick People header, SegmentedListItem rows, contact action sheet
    │   └── PrivateSpaceCard.kt          # Expandable Private Space vault card
    ├── studio/
    │   └── CustomizationStudioSheet.kt  # Full customization sheet (colors, clock, fonts, dock, drawer, gestures)
    ├── widgets/
    │   └── WidgetBoardSheet.kt          # App-grouped native Android widget picker & bind/configure flow
    └── theme/
        ├── Theme.kt                     # InvokeTheme, MaterialExpressiveTheme, LocalReducedMotion, system bars
        ├── Palettes.kt                  # Curated palettes, WCAG-checked seedColorScheme(), toAmoledBlack()
        ├── Shapes.kt                    # 13 TileShapePreset polygons, aspect-aware Morph, InvokeShapes
        ├── Type.kt                      # Google Fonts Dynamic typography presets
        ├── Color.kt                     # Default template color constants
        └── InvokeIcons.kt               # Custom ImageVector icon set (no material-icons-extended dep)
```

---

## 4. Views, Widgets & End-to-End User Journeys

All UI lives inside `MainActivity` (`MainActivity.kt`) over a transparent wallpaper-backed window (`res/values/themes.xml`), with `HomeCanvas` (`ui/home/HomeCanvas.kt`) coordinating overlays and predictive back unwinding (`NavigationBackHandler`):
`AppActionSheet` / `QuickContactActionSheet` → `FolderAppsPickerSheet` → `FolderBottomSheet` → `AddCanvasAppSheet` → `WidgetPickerSheet` → `CustomizationStudioSheet` → Dock Mode Menu → Home Edit Mode → `InvokeSheet`.

### 4.1 Home Screen & Ambient Infos (`ui/home/HomeCanvas.kt`)
- **First Launch / Default Launcher Prompt**: `MainActivity.kt` checks `DefaultLauncherHelper.isDefaultLauncher()` (`system/DefaultLauncherHelper.kt`) on `ON_RESUME` and shows `SetDefaultLauncherDialog`, which launches `RoleManager.ROLE_HOME` or falls back to system Home/Default Apps settings.
- **Timepiece & System Glance** (`ui/home/TimepieceMonument.kt`):
  - Renders 4 clock styles (`Stacked`, `Kinetic`, `Dial`, `Inline`) updating on `ACTION_TIME_TICK` (and 1s loop when seconds are enabled). Tapping the clock opens system alarms (`AlarmClock.ACTION_SHOW_ALARMS`).
  - `LiveGlanceBar` listens to `ACTION_BATTERY_CHANGED` and `ACTION_NEXT_ALARM_CLOCK_CHANGED` to show battery percentage, a wavy charging indicator (`LinearWavyProgressIndicator`), next alarm time, and an optional `SplitButtonLayout` mode switcher (cycle modes or open dropdown with `Edit Home Canvas`).
- **Home Canvas Blocks** (`ui/home/CanvasBlockItem.kt`, `data/HomeCanvasStore.kt`):
  - `CanvasAppBlockCard` (`AppTile`), `CanvasShortcutBlockCard` (`ShortcutTile`), `CanvasContactBlockCard` (`ContactTile`): `1×1` tiles without custom backgrounds render as floating morphing icons (`60dp`); larger/custom-colored tiles render as aspect-aware morphing containers with `NotificationBadgeBox` (`ui/components/NotificationBadge.kt`).
  - `CanvasFolderBlockCard` (`FolderTile`): Compact tiles show a 2×2 mini-grid icon; `2×2+` (`>= 136dp`) tiles render a live `FolderBentoMosaic` (1–4 apps + folder badge total).
  - `CanvasSpacerBlockCard` (`SpacerBlock`): Invisible thumb-reachability gap in normal mode; dashed selectable card in Edit Mode.
  - `CanvasWidgetBlockCard` (`WidgetBlock`): Hosts native `AppWidgetHostView` via `AndroidView` (`system/WidgetHostController.kt`), clipped to `TileShapePreset.toContainerShape(...)` and calling `updateWidgetSize()` on size changes.
- **Dock & Mode Menu** (`ui/home/InvokeDock.kt`):
  - Compact/Medium screens show `InvokeBottomDock` (`Toolbar` with a Google `'G'` quick-search button via `GooglePageLauncher.openSearchBar()`, up to 4 configured/default quick-launch apps + **Invoke** settings button opening Customization Studio, or `Minimal Search` pill only) plus the bottom-right `FloatingActionButtonMenu` (`Edit Home`, `Add Widget`, `Studio`, `Everyday`, `Deep Focus`, `Night OLED`).
  - Expanded/tablet screens show `InvokeVerticalDock` on the left rail.
- **Home Gestures**:
  - **Swipe up** (`> 48dp` or fast fling `> 900px/s`) → opens `InvokeSheet` with search focused and the keyboard open (`autoFocusSearch = true`).
  - **Swipe down** → expands system notification panel (`StatusBarManager.expandNotificationsPanel`).
  - **Swipe right** (left-to-right `> 56dp`, configurable via `swipeRightForGoogle`) → reveals a left-edge Google peek pill and opens the Google Discover/Search page (`GooglePageLauncher` in `system/GooglePageLauncher.kt`, `res/anim/google_enter_from_left.xml`, `res/anim/home_exit_to_right.xml`).
  - **Double-tap empty space** (outside `DoubleTapExclusions` in `ui/home/DoubleTapExclusions.kt`, such as dock and widgets) → locks screen via `ScreenLockService` (`system/ScreenLockService.kt`, `system/ScreenLock.kt`) or opens Accessibility settings if ungranted.
  - **Long-press empty space** → toggles Home Edit Mode.

### 4.2 Opening Apps & Universal Search (`ui/invoke/`)
1. **Home / Dock (1 tap)**: Tap any `AppTile` or dock button → `AppCatalog.launch()` (`system/AppCatalog.kt`) with `ActivityOptions.makeClipRevealAnimation`. Tap `ShortcutTile` → `startShortcutById()`. Tap `ContactTile` → opens dialer (`ACTION_DIAL`).
2. **Folders (2 taps)**: Tap `FolderTile` → opens `FolderBottomSheet` (`ui/home/FolderModalDialog.kt`) in **Bento** (asymmetric 1/2/3/4+ clusters with spacers) or **Grid** (2/3/4 columns) mode → tap app to dismiss folder and launch.
3. **App Drawer Browse**: Open `InvokeSheet` (`ui/invoke/InvokeSheet.kt`) and dismiss the keyboard (or tap a placeholder tile):
   - Scroll through the **Recent** 4-app row (`SettingsStore.MAX_RECENT_APPS = 4`, populated on non-Private-Space launches), **Quick People** (`ui/invoke/QuickPeopleSection.kt`), **Pinned** drawer apps, **`#` & `A–Z` segmented sections** (`SegmentedListItem`), and **Private Space Vault** (`ui/invoke/PrivateSpaceCard.kt`) at the bottom.
   - Drag the right-side **Alphabet Scrubber Rail** (`AlphabetScrubberRail` + morphing `ScrubberMorphBubble`) to jump directly to any letter section with haptic feedback.
   - Switch drawer tabs (`All`, `Pinned`, `Work`) via `InvokeFilterStrip`.
4. **Universal Search**: Tap the **Invoke** dock pill or swipe up → opens `InvokeSheet` with `autoFocusSearch = true` (if `bottomSearchBar` is enabled in Studio, the search field stays at the bottom and results grow upward via `reverseLayout`). When the query is empty, up to `5` recent searches (`SettingsStore.MAX_RECENT_SEARCHES`) appear as 1-tap `RecentSearchesRow` pills (with per-chip remove and `Clear` all). Typing updates `InvokeViewModel` (`ui/invoke/InvokeViewModel.kt`) and `InvokeSearchEngine` (`ui/invoke/InvokeSearchEngine.kt`):
   - **Fuzzy App Search**: Matches exact, prefix, word/camelCase initials (`yt` → YouTube, `gm` → Google Maps), word-start, substring, and subsequence (`clndr` → Calendar). Top match shows an **`Enter`** pill and launches on keyboard IME Search/Enter.
   - **Google App Search**: Every active search query also surfaces a `GoogleSearchCard` (*"Search \"…\" in Google"*, launching via `GooglePageLauncher.search()` using `ACTION_WEB_SEARCH` targeted at `com.google.android.googlequicksearchbox` with browser fallback), and pressing keyboard Search/Enter launches Google directly when no app matches.
   - **Inline Math**: Expressions containing an operator (`145 * 1.18`, `(480 + 120) / 4`) surface `InlineMathCard` with a 1-tap **Copy** button.
   - **Verb-first App Shortcuts**: Debounced (`110ms`) `LauncherApps.ShortcutQuery` matches shortcuts across Personal and Work profiles.
   - **Quick People Natural Verbs**: Queries like `call maya`, `text alex`, or `call` surface matching `QuickContact`s with 1-tap **Message** (`ACTION_SENDTO`) and **Call** (`ACTION_DIAL`), or a prompt to pick contacts via Android 17's zero-permission Contacts Picker (`system/ContactsPickerHelper.kt`, `data/QuickContactsStore.kt`).
5. **Private Space (`ui/invoke/PrivateSpaceCard.kt`)**: Anchored at the bottom of `InvokeSheet`. Tapping **Unlock** triggers `UserManager.requestQuietModeEnabled(false, handle)` (system biometric/PIN); once unlocked, Private Space apps render exclusively inside the vault card and tap **Lock** re-locks them.

### 4.3 Long-Press Action Sheets
- **Long-press App** (Home, Folder, or Drawer) → `AppActionSheet` (`ui/components/AppActionSheet.kt`): Launch up to 4 live **Shortcuts**, toggle **Folder** membership or **New folder** (from Home/Folder), **Pin/Unpin in drawer**, **Open in floating window** (`launchInFloatingWindow`), **App info**, and **Uninstall** (non-system apps).
- **Long-press Quick Contact** (Drawer or Home `ContactTile`) → `QuickContactActionSheet` (`ui/invoke/QuickPeopleSection.kt`): **Call**, **Message**, **Pin to Home** (`1×1`..`4×2`), **Customize tile on Home** (jumps into Edit Mode with that contact selected), **Remove from Home**, and **Remove from Quick People**.

### 4.4 Widget Hosting & Pinning Journey (`ui/widgets/WidgetBoardSheet.kt`, `system/WidgetHostController.kt`)
1. **Open Widget Picker**: Mode FAB → `Add Widget`, Edit Dock → `Widget`, or Tablet Vertical Dock → Widgets. (External apps can also trigger `PinItemConfirmDialog` via `ACTION_CONFIRM_PIN_APPWIDGET` / `ACTION_CONFIRM_PIN_SHORTCUT` in `MainActivity.kt`.)
2. **Pick, Bind & Configure**: Filter widgets, expand an app accordion, tap a widget → `WidgetHostController.allocateWidgetId()` → `tryBindWidget()` (or `ACTION_APPWIDGET_BIND` consent) → optional `ACTION_APPWIDGET_CONFIGURE` activity → inserts `WidgetBlock` (`4×2` Medium, `SQUIRCLE`) at the top of `HomeCanvas` and enters Edit Mode with it selected.
3. **Edit, Drag & Resize**: In Edit Mode, a transparent overlay intercepts widget touches so tapping selects the widget in `CanvasBlockInspectorBar` (`ui/home/InvokeDock.kt`) to reorder, resize (`2×1`, `2×2`, `4×1`, `4×2`, `4×3`, or Custom `1–4 col × 88–380dp`), pick any of the 13 shapes, re-open widget configuration (`onEditWidget`), or delete (`widgetHost.deleteWidgetId`), and long-pressing + dragging any widget or tile in `HomeCanvas` reorders it directly on the grid.

### 4.5 Editing Home Canvas & Folders
- **Home Canvas Editor** (`ui/home/HomeCanvas.kt`, `ui/home/InvokeDock.kt`, `ui/home/AddCanvasAppSheet.kt`):
  - Bottom `CanvasEditDock` provides **Widget**, **Add** (`AddCanvasAppSheet` with 4 tabs: `Apps`, `Shortcuts`, `Folder`, `Space`), **Style** (`CustomizationStudioSheet`), and **Done**; top banner offers **Reset** when `isCustomized == true`.
  - Selecting a block slides up `CanvasBlockInspectorBar` with **Move ↑/↓**, **Size** (`TileSpan` presets + Custom column/height sliders), **Shape** (13 `TileShapePreset` chips), **Color** (`TileTone` chips + `InteractiveColorPicker` in `ui/components/ColorPicker.kt` with Android 17 EyeDropper), **Edit Widget / Manage Folder**, and **Delete**.
- **Folder Editor** (`ui/home/FolderModalDialog.kt`):
  - Tapping the pencil icon inside `FolderBottomSheet` enables inline folder editing: switch layout (`Bento`, `2 Col`, `3 Col`, `4 Col`), insert folder **Space**, open `FolderAppsPickerSheet` (**Apps**) to rename or multi-select apps, or tap any folder item to edit its order, size, shape, or color via `CanvasBlockInspectorBar`.

### 4.6 Workspace Modes & Customization Studio (`ui/studio/CustomizationStudioSheet.kt`)
- **Workspace Modes** (switchable from Mode FAB, Vertical Dock, or Clock `SplitButtonLayout`):
  - `Everyday` (full canvas), `Deep Focus` (shows top `4` blocks outside Edit Mode + *"Tap for Everyday"* footer pill), and `Night OLED` (forces dark + `#000000` AMOLED via `toAmoledBlack()` in `ui/theme/Palettes.kt` without overwriting daytime prefs).
- **Customization Studio**: Live clock/font/palette preview banner, Set Default Launcher & Sponsor cards, Wallpaper picker + Dynamic Color + 4 curated palettes + Custom Accent Seed (`InteractiveColorPicker`), Clock & Header controls, 4 Font Pairings (`ui/theme/Type.kt`), Bottom Dock style & up to 4 custom slots (`DockAppPickerDialog`), App Drawer (`Bottom Search Bar`, `Quick People`, `Drawer Transparency`), Theme & True-Black OLED, Icons (`Monochrome`/`Full Color`) & Labels, Expressive vs. Calm motion, Notification Badges (`Off`/`Dot`/`Count` via `system/NotificationBadgeListener.kt` + `system/NotificationAccess.kt`), and Double-Tap to Sleep (`system/ScreenLock.kt`).

---

## 5. Key Architectural Rules & Invariants

- **DataStore Custom Delimiter Serialization (No JSON/Protobuf)**:
  - `HomeCanvasStore`, `SettingsStore`, and `QuickContactsStore` persist structured data in Preferences DataStore using ASCII control delimiters (`RECORD_SEP = '\u001E'`, `FIELD_SEP = '\u001F'`, `ITEM_SEP = '\u001D'`, `SUBFIELD_SEP = '\u001C'`).
  - Always sanitize user strings (`.clean()` / `sanitize()`) against these characters, append new fields to the end with `.getOrNull(...)` defaults so legacy records decode cleanly, and cover round-trips in `HomeCanvasStoreTest` / `InvokeSearchEngineTest`.
- **Implicit Default Canvas Seeding**:
  - `HomeCanvasStore` emits `isCustomized = false` until the user performs an explicit edit. `HomeCanvas` falls back to `buildDefaultCanvasBlocks(installedApps)`. Every mutating action passes `fallbackDefaults` so the first edit materializes defaults into DataStore seamlessly. Total blocks are capped at `MAX_BLOCKS = 32`.
- **Privacy & Profile Isolation**:
  - **Private Space**: `AppCatalog.apps` contains only Personal and Work apps. Locked or unlocked Private Space apps must **never** leak into global app search or `AppCatalog.searchShortcuts` (which skips `AppProfile.PRIVATE`), and are rendered solely inside `PrivateSpaceCard`.
  - **Contacts**: Never add `READ_CONTACTS` or `CALL_PHONE`. Contacts are acquired solely via Android 17 `ContactsPickerSessionContract.ACTION_PICK_CONTACTS` (with `ACTION_PICK` fallback), queried without `selection`/`selectionArgs` per Session URI rules, persisted immediately in `QuickContactsStore`, and launched with `ACTION_DIAL` / `ACTION_SENDTO`.
  - **Screen Lock Accessibility**: `ScreenLockService` ignores all accessibility events and calls `disableSelf()` immediately when the user toggles double-tap-to-sleep off in Studio.
- **Performance & Recomposition Boundaries**:
  - Icon bitmaps in `AppCatalog` use an `LruCache<AppKey, AppIconAsset>(96)` decoded on `Dispatchers.Default`.
  - Notification badges use `LocalNotificationBadges` (`compositionLocalOf`) so active notification updates recompose only `NotificationBadge` leaves rather than tile icons.
  - `InvokeTheme` exposes `LocalReducedMotion` (`ANIMATOR_DURATION_SCALE == 0f` or `!settings.expressiveMotion`); custom morphs and `animateItem` specs must snap/disable motion when `LocalReducedMotion.current` is `true`.
- **Activity & Window Behavior**:
  - `MainActivity` is `singleTask`, `excludeFromRecents="true"`, `stateNotNeeded="true"`, `windowSoftInputMode="adjustResize"`, and `Theme.Invoke.Launcher` enables `windowShowWallpaper` with transparent window background.
  - Predictive back (`NavigationBackHandler` from `navigationevent-compose`) unwinds overlays in strict priority order: action sheets → folder picker → open folder → add sheet → widget picker → studio → mode menu → edit mode → Invoke sheet.

---

## 6. Build & Verification

Run unit tests (JVM) and builds via the Gradle wrapper from the repository root:

```bash
# Run all JVM unit tests
./gradlew testDebugUnitTest

# Assemble debug APK
./gradlew assembleDebug

# Run Android instrumented tests (requires connected device/emulator)
./gradlew connectedDebugAndroidTest
```

### Existing Unit Test Suites (`app/src/test/java/org/invokevirtual/launcher/`)
- `data/HomeCanvasStoreTest.kt`: Block/folder/spacer/contact/dock serialization round-trips, legacy fallbacks, enum cycling.
- `ui/invoke/InvokeSearchEngineTest.kt`: Prefix/initials/fuzzy ranking, A–Z grouping, math expression parser, contact verb parsing, `QuickContactsStore` & `SettingsStore` key serialization.
- `ui/theme/ShapesMorphTest.kt`: Verifies all 13 `TileShapePreset`s produce valid `Morph` cubics across rest/pressed, preset-to-preset, and cross-aspect (`0.4f`–`4.2f`) transitions.
- `ui/theme/PalettesTest.kt`: Palette and seed color scheme contrast/AMOLED checks.
- `ui/home/FolderBentoTest.kt`: Bento folder row clustering and spacer segmentation logic.
- `ui/home/DoubleTapExclusionsTest.kt`: Double-tap exclusion hit-testing.
- `system/NotificationBadgesTest.kt`: Badge counting, ongoing/group-summary filtering, `99+` formatting.
- `system/GooglePageLauncherTest.kt`: Horizontal swipe-right gesture threshold and LTR/RTL decision tests.
- `system/ScreenLockTest.kt`: Double-tap action state machine.

---

## 7. Licensing & Redistribution Notes (`README.md`)

- Licensed under the **MIT License** with two explicit conditions in `README.md`:
  1. **Mandatory Attribution**: Derivative works/forks must include a visible link back to the original repository in the app's UI.
  2. **Trademark & Branding**: The name **"Invoke"**, official app icon, and package ID `org.invokevirtual.launcher` are reserved for the original project; forks must change the app name, icon, and package ID.
