# Coi Thi — Material Design 3 Brand Specification (`v1.2.2`)

## 1. Brand & Visual Identity
- **App Name:** `Coi Thi` (concise launcher, splash, and TopBar identity).
- **Logo Mark:** Tight-cropped `coithi_mark.png` (`503×304`), displayed prominently in the `TopAppBar` (`56×38 dp`), Splash (`136×88 dp`), Login (`118×76 dp`), Navigation Rail (`52×36 dp`), and Drawer (`58×40 dp`).
- **Color Strategy:** Tri-color brand identity extracted directly from the **THi** logo (`#007EF6` Azure · `#E04038` Crimson · `#F8B000` Solar Amber) grounded in **Academic Navy (`#002147`)**:
  - Primary: `#0B63D6` (Light) / `#8ECAFF` (Dark)
  - Secondary / Academic Navy: `#002147` (Light) / `#B4C7E7` (Dark)
  - Tertiary / Solar Amber: `#C27200` (Light) / `#FFCA57` (Dark)
  - Default theme uses the Coi Thi Brand Palette out of the box; optional **Wallpaper Dynamic Color** is toggleable in Settings on Android 12+.
  - Tonal Surfaces: Full M3 `surfaceContainerLowest` → `surfaceContainerHighest` hierarchy eliminating heavy nested borders.

## 2. Adaptive Navigation (`ScreenWidthTier`)
- **Compact (`< 600dp`):** Bottom `NavigationBar` with 4 primary destinations (`Lịch thi`, `Thống kê`, `Thu nhập`, `Cài đặt`), paired with `TopAppBar` quick actions (`?` Hướng dẫn & OneUni, `⋮` Excel/ICS tools).
- **Medium (`600–839dp`):** Left `NavigationRail` + 2-column summary grids.
- **Expanded (`>= 840dp`):** `PermanentNavigationDrawer` + 2-pane Master–Detail layout on Dashboard (left: Hero countdown & stats, right: segmented filter & grouped schedule cards).

## 3. Expressive Motion & Accessibility Guardrails
- **Components:** M3 `TopAppBar`, `SingleChoiceSegmentedButtonRow`, `PrimaryTabRow`, `ExtendedFloatingActionButton` (`16dp` shape, collapses on scroll), `FilterChip`, and `ModalBottomSheet`.
- **Touch Targets:** Every interactive control strictly meets Android's **`>= 48×48 dp`** minimum touch target.
- **Typography:** Mapped to Material 3 Type Scale (`sp` scaling verified at `1.3x`) with `tnum` on counters, periods, and currency values.
- **Predictive Back & Reduce Motion:** `android:enableOnBackInvokedCallback="true"` + Compose `BackHandler`; honors system `TRANSITION_ANIMATION_SCALE == 0` for transitions and splash.
