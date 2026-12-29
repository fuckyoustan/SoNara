# SoNara Theme Foundation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Give SoNara its own default palette, shape scale and type scale so every screen stops reading as Flow's YouTube-red look, without changing any layout.

**Architecture:** Add one palette (`ThemeMode.SONARA`) to the existing palette catalogue and make it the fallback for unset theme slots; pass a SoNara `Shapes` and a retuned type scale into the existing `FlowTheme`; raise the two thumbnail radius tokens. Stored theme names are only added, never renamed, so existing choices keep working.

**Tech Stack:** Kotlin, Jetpack Compose Material3 1.5.0-rc01 (M3 Expressive), JUnit4 + Truth, GitHub Actions.

**Spec:** `docs/superpowers/specs/2026-12-20-sonara-visual-identity-design.md`

## Global Constraints

- Edit locally and push to `feat/google-login`; run Gradle and tests ONLY on GitHub Actions, never locally.
- Theme tokens only outside palette files: no inline hex colours, no gradients, blur or translucent panels.
- New strings only in `app/src/main/res/values/strings.xml` (default locale).
- Do not change the Room schema; add no dependencies and no binary assets.
- `ThemeMode` is stored by name: add `SONARA`, never rename or remove an entry.
- ktlint (Spotless): ASCII-sorted imports with `javax` last, 140-column lines, no unused imports, no consecutive blank lines.
- File size budgets from AGENTS.md. No new comments except a non-obvious WHY.
- One nightly note: `.github/nightly-notes/2026-12-17-feat-google-login.md` (the branch's existing note, appended) (sections `New`, `Improved`, `Fixed`), checked with `python3 .github/scripts/nightly_notes.py --check`.
- Commit messages end with `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>` and `Claude-Session: https://claude.ai/code/session_01UzDRV2wSQZvxatz7ZhzURh`.

## Review Focus

- **Existing explicit choices:** a user who stored `DARK` (Flow Default), `MATERIAL_YOU` or a custom theme keeps exactly that; only unset slots fall back to `SONARA`. A stored `SONARA` read back by `ThemeMode.fromStored` returns `SONARA`.
- **Contrast of the new palette:** `primary` against `background` at least 3:1 and `onPrimary` against `primary` at least 4.5:1 in light and dark; AMOLED derives from dark and must still pass.
- **Rows stand apart from the page:** `surfaceContainerHigh` differs from `background` in every variant of the new palette (the existing all-palettes test must keep passing with 27 palettes).
- **Palette uniqueness:** the 27 catalogued palettes keep 27 distinct ids.
- **Type scale sanity:** every role and its emphasized form still uses the chosen family (30 roles) after the retune.
- **Shape scale order:** corner sizes never decrease from extraSmall to extraLarge.

---

### Task 1: SoNara palette as the default

**Files:**
- Modify: `app/src/main/java/io/github/aedev/flow/ui/theme/Theme.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/theme/FlowPalettes.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/theme/ThemeCatalog.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/startup/ThemeSettings.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/screens/settings/appearance/theme/ThemeViewModel.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/data/local/LocalDataManager.kt`
- Modify: `app/src/main/res/values/strings.xml`
- Test: `app/src/test/java/io/github/aedev/flow/ui/theme/PaletteColorsTest.kt`
- Test: `app/src/test/java/io/github/aedev/flow/ui/theme/ThemeMigrationTest.kt`

**Interfaces:**
- Consumes: `PalettePair`, `PaletteSeed`, `FlowPalettes.forMode`, `ThemeCatalogEntry`, `ThemeMode.resolveSystemDefault`.
- Produces: `ThemeMode.SONARA`; `FlowPalettes` entry with id `"sonara"`; `ThemeCatalog.palettes` leading entry for `SONARA`; strings `theme_name_sonara`, `theme_desc_sonara`; every unset system-slot default is `ThemeMode.SONARA`.

- [ ] **Step 1: Write the failing tests**

In `PaletteColorsTest.kt`: change both `hasSize(26)` to `hasSize(27)`; add `ThemeMode.SONARA` to the list in ``the palettes Android keeps meet contrast minimums in both styles``. Add:

```kotlin
@Test
fun `sonara amoled keeps the dark accents`() {
    val dark = FlowPalettes.forMode(ThemeMode.SONARA).colorsFor(ThemeVariant.DARK)
    val amoled = FlowPalettes.forMode(ThemeMode.SONARA).colorsFor(ThemeVariant.AMOLED)
    assertThat(amoled.primary).isEqualTo(dark.primary)
    assertThat(contrast(amoled.primary, amoled.background)).isAtLeast(3f)
}
```

In `ThemeMigrationTest.kt` add:

```kotlin
@Test
fun `an unset system theme resolves to sonara and a stored sonara reads back`() {
    assertEquals(ThemeMode.SONARA, ThemeMode.SYSTEM.resolveSystemDefault(isSystemDark = true))
    assertEquals(ThemeMode.SONARA, ThemeMode.SYSTEM.resolveSystemDefault(isSystemDark = false))
    assertEquals(ThemeMode.SONARA, ThemeMode.fromStored("SONARA"))
    assertEquals(ThemeMode.DARK, ThemeMode.DARK.resolveSystemDefault(isSystemDark = true))
}
```

- [ ] **Step 2: Confirm the tests cannot pass yet**

Run: `grep -n "SONARA" app/src/main/java/io/github/aedev/flow/ui/theme/Theme.kt`
Expected: no output (the entry does not exist, so the tests would not compile). Real test execution happens on CI in Step 7.

- [ ] **Step 3: Add `SONARA` to `ThemeMode` in `Theme.kt`**

Insert `SONARA,` directly after `DARK,` in the enum. Change the default parameter `ThemeMode.DARK` to `ThemeMode.SONARA` for `systemLightThemeMode` and `systemDarkThemeMode` in `resolveSystemDefault`, `isEffectivelyDark` and `FlowTheme`. Leave the `if (selectedMode == ThemeMode.SYSTEM) ThemeMode.DARK` guard in `resolveSystemDefault` unchanged (it only guards a slot that points at SYSTEM).

- [ ] **Step 4: Add the palette to `FlowPalettes.kt`**

Add `ThemeMode.SONARA to PalettePair(id = "sonara", light = ..., dark = ...)` before `ThemeMode.MONOCHROME`, with these seeds (all other fields as listed; hex values are the spec of the palette):

- light: primary `0xFFC8323C`, onPrimary `0xFFFFFFFF`, secondary `0xFF6B5A5C`, background `0xFFFFFBFA`, surface `0xFFF7EFEE`, onSurface `0xFF1F1A1A`, onSurfaceVariant `0xFF554B4B`, outline `0xFFE2D4D3`, error `0xFFB3261E`
- dark: primary `0xFFFF8A80`, onPrimary `0xFF4A0A0F`, secondary `0xFFD0B4B1`, background `0xFF141011`, surface `0xFF1E1819`, onSurface `0xFFF3E9E8`, onSurfaceVariant `0xFFC9BAB9`, outline `0xFF3D3334`, error `0xFFFFB4AB`

Update the class comment to say SONARA is SoNara's own default. Do not change `forMode`'s fallback or `default` (they stay on `DARK`, which custom-theme cloning and tests rely on).

- [ ] **Step 5: Catalogue entry, strings and stored defaults**

- `ThemeCatalog.palettes`: first entry `ThemeCatalogEntry(ThemeMode.SONARA, R.string.theme_name_sonara, R.string.theme_desc_sonara)`; fix the doc comment ("after SoNara").
- `strings.xml`: `theme_name_sonara` = `SoNara`; `theme_desc_sonara` = `Warm coral on soft neutral surfaces. SoNara's own look.` Also change `theme_desc_classic_dark` text only if it still calls itself "the original SoNara palette".
- Replace the `ThemeMode.DARK` defaults with `ThemeMode.SONARA` in: `ThemeSettings.kt` (`systemLightThemeMode`, `systemDarkThemeMode`), `ThemeViewModel.kt` (`systemLightMode`, `systemDarkMode`), `LocalDataManager.kt` (`parseThemeMode` fallbacks of `SYSTEM_LIGHT_THEME_MODE` and `SYSTEM_DARK_THEME_MODE`, both in the flows and in the backup-export lines that write `.name`). Do not touch `CustomThemeDialogs.kt` or the custom-theme removal line that resets a deleted custom theme to `DARK`.
- Run `grep -rn "ThemeMode.DARK" app/src/main/java --include=*.kt` and confirm each remaining hit is a deliberate Flow Default reference, not an unset-slot default.

- [ ] **Step 6: Commit**

```bash
git add app/src docs
git commit -m "feat(theme): add the SoNara palette and make it the default"
```

- [ ] **Step 7: Push and read CI**

Push `feat/google-login`, run workflow `build.yml` via `workflow_dispatch` or ask the user for the log. Expected: Checks, Unit tests, Lint pass. A failure is fixed before Task 2.

### Task 2: SoNara shape scale and thumbnail radius

**Files:**
- Create: `app/src/main/java/io/github/aedev/flow/ui/theme/SonaraShapes.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/theme/Theme.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/theme/Dimensions.kt`
- Test: `app/src/test/java/io/github/aedev/flow/ui/theme/SonaraShapesTest.kt`

**Interfaces:**
- Consumes: `MaterialExpressiveTheme(shapes = ...)`.
- Produces: `val sonaraShapes: Shapes` and `object SonaraCorners { val ExtraSmall: Dp; Small; Medium; Large; ExtraLarge }`; `Dimensions.ThumbnailCornerRadius = 12.dp`, `Dimensions.CardCornerRadius = 14.dp`.

- [ ] **Step 1: Write the failing test**

`SonaraShapesTest.kt`:

```kotlin
class SonaraShapesTest {
    private val density = Density(1f)
    private val box = Size(100f, 100f)

    private fun corner(shape: Shape): Float = (shape as RoundedCornerShape).topStart.toPx(box, density)

    @Test
    fun `corner sizes never decrease from extra small to extra large`() {
        val sizes = listOf(sonaraShapes.extraSmall, sonaraShapes.small, sonaraShapes.medium, sonaraShapes.large, sonaraShapes.extraLarge).map(::corner)
        assertThat(sizes).isInOrder()
    }

    @Test
    fun `the scale uses the SoNara corner tokens`() {
        assertThat(corner(sonaraShapes.medium)).isEqualTo(SonaraCorners.Medium.value)
        assertThat(corner(sonaraShapes.extraLarge)).isEqualTo(SonaraCorners.ExtraLarge.value)
    }
}
```

Expected failure before Step 2: `sonaraShapes` unresolved (compile error on CI).

- [ ] **Step 2: Implement `SonaraShapes.kt`**

`SonaraCorners` holds ExtraSmall 6.dp, Small 10.dp, Medium 14.dp, Large 18.dp, ExtraLarge 28.dp. `val sonaraShapes = Shapes(extraSmall = RoundedCornerShape(SonaraCorners.ExtraSmall), small = ..., medium = ..., large = ..., extraLarge = ...)` using named arguments, leaving the other Shapes parameters at their defaults.

- [ ] **Step 3: Wire it in**

In `Theme.kt`, pass `shapes = sonaraShapes` to `MaterialExpressiveTheme`. In `Dimensions.kt` set `ThumbnailCornerRadius` to `12.dp` and `CardCornerRadius` to `14.dp`. Run `grep -rn "ThumbnailCornerRadius\|CardCornerRadius" app/src` and confirm no test asserts the old 6 dp / 8 dp values.

- [ ] **Step 4: Commit and CI**

```bash
git add app/src
git commit -m "feat(theme): SoNara shape scale and rounder thumbnails"
```

Push; Expected CI: Checks, Unit tests, Lint pass.

### Task 3: SoNara type scale and nightly note

**Files:**
- Modify: `app/src/main/java/io/github/aedev/flow/ui/theme/Type.kt`
- Modify: `app/src/test/java/io/github/aedev/flow/ui/theme/FlowTypographyTest.kt`
- Create: `.github/nightly-notes/2026-12-17-feat-google-login.md` (the branch's existing note, appended)

**Interfaces:**
- Consumes: `flowTypography(family)`, `Typography.cardTitle`, `Typography.cardTitleSmall`.
- Produces: the same API with new metrics: display roles letterSpacing `-0.5.sp`; headline large and medium `-0.25.sp`; `titleLarge` and `titleMedium` weight `SemiBold`; `bodyLarge` letterSpacing `0.3.sp`; `bodyMedium` letterSpacing `0.2.sp`. Sizes and line heights do not change.

- [ ] **Step 1: Update the test first**

In ``the system font scale keeps today's values`` (rename to ``the system font scale is SoNara's``): keep the size assertions; replace `bodyMedium.letterSpacing 0.25.sp` with `0.2.sp`; add `displayLarge.letterSpacing == (-0.5).sp`, `headlineMedium.letterSpacing == (-0.25).sp`, `titleLarge.fontWeight == FontWeight.SemiBold`, `titleMedium.fontWeight == FontWeight.SemiBold`. Keep the 30-role and Material-metric tests as they are.

- [ ] **Step 2: Apply the retune in `Type.kt`**

Change only the values listed under Produces. `displaySmall` and `headlineSmall` keep Material's metrics (the existing test pins them).

- [ ] **Step 3: Nightly note**

Create `.github/nightly-notes/2026-12-17-feat-google-login.md` (the branch's existing note, appended) in the format of the existing notes, with `New`: the SoNara palette (default for unset themes); `Improved`: rounder shapes and thumbnails, retuned type weights. Run `python3 .github/scripts/nightly_notes.py --check` and expect exit 0.

- [ ] **Step 4: Commit and CI**

```bash
git add app/src .github docs
git commit -m "feat(theme): SoNara type scale and nightly note"
```

Push; Expected CI: Checks, Unit tests, Lint pass.
