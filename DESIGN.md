# Coi Thi — Material Design 3 Expressive Specification (`v1.2.0`)

## 1. Brand & Visual Identity
- **App Name:** `Coi Thi` (concise launcher, splash, and TopBar identity).
- **Color Strategy:** Supports **Material You Dynamic Color** on Android 12+ (`dynamicLightColorScheme` / `dynamicDarkColorScheme`, user-toggleable in Settings) paired with the static brand fallback **Academic Navy & Google Blue**:
  - Primary: `#1A73E8` (Light) / `#A8C7FA` (Dark)
  - Secondary / Academic Navy: `#002147` (Light) / `#9ECAFF` (Dark)
  - Tertiary / Amber Gold: `#B45309` (Light) / `#FBBF24` (Dark)
  - Tonal Surfaces: Full M3 `surfaceContainerLowest` → `surfaceContainerHighest` hierarchy eliminating heavy nested `1dp` borders.

## 2. Adaptive Navigation (`ScreenWidthTier`)
- **Compact (`< 600dp`):** Bottom `NavigationBar` with 4 primary destinations (`Lịch thi`, `Thống kê`, `Thu nhập`, `Cài đặt`), paired with `TopAppBar` quick actions (`?` Hướng dẫn & OneUni, `⋮` Excel/ICS tools).
- **Medium (`600–839dp`):** Left `NavigationRail` + 2-column summary grids.
- **Expanded (`>= 840dp`):** `PermanentNavigationDrawer` + 2-pane Master–Detail layout on Dashboard (left: Hero countdown & stats, right: segmented filter & grouped schedule cards).

## 3. Expressive Motion & Accessibility Guardrails
- **Components:** M3 `TopAppBar`, `SingleChoiceSegmentedButtonRow`, `PrimaryTabRow`, `ExtendedFloatingActionButton` (`16dp` shape, collapses on scroll), `FilterChip`, and `ModalBottomSheet`.
- **Touch Targets:** Every interactive control strictly meets Android's **`>= 48×48 dp`** minimum touch target.
- **Typography:** Mapped to Material 3 Type Scale (`sp` scaling verified at `1.3x`) with `tnum` on counters, periods, and currency values.
- **Predictive Back & Reduce Motion:** `android:enableOnBackInvokedCallback="true"` + Compose `BackHandler`; honors system `TRANSITION_ANIMATION_SCALE == 0` for transitions and splash.
