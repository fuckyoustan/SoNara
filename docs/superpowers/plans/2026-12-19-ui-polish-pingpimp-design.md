# SoNara UI Polish (Music Header, About, Telegram, Website, PingPimp Nav) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** After the carousel/CI fix (`fdb3b3a6b`), apply five user-requested UI changes on `feat/google-login-v3`: sentence-case the Music tab header title (only first letter capitalized) without touching other locale files; fold the A-EDev creator card into the same signed-in creator block directly below fuckyoustan and change its role text to "Creator of Flow"; replace the Reddit row with Telegram pointing at `https://t.me/EverythingAboutArchive`; point the Website row/subtitle at the SoNara GitHub repo until a real website exists; and restyle the floating bottom navigation + selected-tab labels to match the PingPimp floating nav (pill per item, selected = primary fill + onPrimary label beside icon, unselected = icon-only on surfaceContainerLow).

**Architecture:** All five changes are contained, additive edits:
1. Music header — add a small `String` sentence-case helper (mirror of `LocaleCatalogs.kt:262` `String.capitalized(locale)`) in `EnhancedMusicScreen.kt` (or the shared place it belongs), apply to `stringResource(R.string.screen_title_music)` at `EnhancedMusicScreen.kt:172` so every locale's caps value renders sentence-cased. Default string stays "MUSIC"; locale files stay untouched (AGENTS.md rule).
2. About creators — group both `CreatorRow`s under `about.creator` in `AboutScreen.kt`; delete the separate `about.other` group. Change `about_original_creator_role` default value to "Creator of Flow" (keeps A-EDev name "A-EDev", overline "Original creator").
3. Telegram — add `IconTelegram` ImageVector to `BrandIcons.kt` (copy `IconReddit`/`IconPatreon` Builder pattern; Telegram plane path in 24x24 viewport), swap `AboutIndex.reddit` → `AboutIndex.telegram` (label "Telegram", subtitle/summary pointing to `t.me/EverythingAboutArchive`), swap the `nav(...)` row in `AboutScreen.kt`, add default strings, update `settings_keywords_about` (replace `reddit` with `telegram`).
4. Website — set `WEBSITE_URL` value to `https://github.com/fuckyoustan/SoNara` (repo URL), update `about_website_address` subtitle string accordingly.
5. PingPimp nav — restyle `FlowFloatingNavigationBar`'s item rendering (via `FloatingNavItem`) to per-item pills while keeping the existing geometry/motion/labels setting behavior (ALWAYS → BELOW labels, SELECTED → beside-icon label only on selected, NEVER → icon-only), the `HorizontalFloatingToolbar` stadium container, scrub, fold-on-shrink, overflow More, and all preferences. Pure Geometry logic (`FloatingNavGeometry`) must remain bit-compatible so `FloatingNavGeometryTest` stays green.

**Tech Stack:** Kotlin, Jetpack Compose (compose BOM `compose-bom-alpha` `2026.11.00`: Compose 1.13.0-rc01, Material3 1.5.0-rc01), M3 Expressive `HorizontalFloatingToolbar`, `SegmentedListItem`/`ListItemDefaults.segmentedColors`, `animateColorAsState`/`animateFloatAsState` + `spring(MediumBouncy, ...)` motion tokens, GitHub Actions.

**Spec:** `docs/superpowers/specs/2026-12-19-ui-polish-pingpimp-design.md` (approved by user 2026-12-19).

**Execution status:** Not started. Local Gradle/tests are prohibited; verify build + tests only through GitHub Actions. Non-Gradle checks available locally: `git diff --check`, `python .github/scripts/nightly_notes.py --check`.

## Global Constraints

- Edit locally and push to `feat/google-login-v3`; run builds/tests ONLY on GitHub Actions. Never run Gradle or tests locally.
- Use Material 3 / M3 Expressive components and theme tokens only; no inline hex colors, gradients, or hand-rolled controls.
- New user-facing strings go in `app/src/main/res/values/strings.xml` (default locale only). Do NOT touch any `values-*/strings.xml`.
- No Room schema changes; no new Gson or any new dependency.
- Preserve signed-out/local launch behavior, comment paging/reply/timed behavior, card click/long-click/menu/focusLift/sharedArtwork/download/now-playing behavior, and all existing nav preferences (labels ALWAYS/SELECTED/NEVER, scrub, scroll, miniBeside, standard-vs-floating style).
- One nightly note per PR: append to `.github/nightly-notes/2026-12-18-feat-google-login-v3.md`; valid sections `New`, `Improved`, `Fixed`; no em-dashes.
- `FlowFloatingNavigationBar` keeps its signature and the `HorizontalFloatingToolbar` stadium container; only the per-item pill rendering and per-item colors change. `FloatingNavGeometryTest` must stay bit-compatible (do not change geometry constants/logic).
- Do not restyle the standard (non-floating) `FlowNavigationBar` — PingPimp style applies to floating style only.

## Review Focus

- **Locale fidelity:** the sentence-case helper must use the user's display locale (`Locale.Category.DISPLAY`) so Indonesian shows "Musik" (values-in has "MUSIK"), not English "Music"; guard against null/blank/whitespace strings.
- **About grouping:** `row` for `originalCreator` must be added INSIDE the `about.creator` group via `AboutIndex.originalCreator.key` so the two rows share the grouped card; the `about.other` group must be fully removed (no orphan header). Role text for A-EDev must read "Creator of Flow", not "Creator of Flow, the app..." or any SoNara mention.
- **Telegram everywhere:** no leftover `reddit`/`IconReddit`/`AboutIndex.reddit` references in code, AboutIndex, strings, or keywords. `settings_keywords_about` must no longer contain `reddit` and must include `telegram`.- **URL targets:** Website row opens the GitHub repo URL (`https://github.com/fuckyoustan/SoNara`); Telegram row opens `https://t.me/EverythingAboutArchive`; `about_website_address` subtitle reflects the repo URL.
- **Nav pill state:** selected pill shows primary fill + onPrimary content + beside-icon label (only when labels=SELECTED mode and room permits); unselected shows icon-only on `surfaceContainerLow`; pressed/selection scale animations match PingPimp; traveling indicator removed at rest (kept only during scrub); labels ALWAYS mode keeps BELOW arrangement; `labels=NEVER` stays icon-only.

---

### Task 1: Music header sentence-case

**Files:**
- Edit: `app/src/main/java/io/github/aedev/flow/ui/screens/music/EnhancedMusicScreen.kt`
- Test: `app/src/test/java/io/github/aedev/flow/ui/components/shared/TitleCapTest.kt` (new, pure JVM)

**Interfaces:**
- Produces: `internal fun String.firstUppercaseOnly(): String` (sentence-case: first char uppercase of its script, rest unchanged/lowercased per source), and a `Locale`-aware overload using `Locale.Category.DISPLAY`.
- Consumes: `R.string.screen_title_music` at line 172; result rendered through existing `FlowTopBar`.

- [ ] **Step 1: Write the pure tests** (`TitleCapTest.kt`, JUnit4, package `io.github.aedev.flow.ui.components.shared`): `"MUSIC"`→`"Music"` (en), `"MUSIK"`→`"Musik"` (id), `"MÚSICA"`→`"Música"` (es), blank/whitespace unchanged, already-sentence-cased string unchanged, single char `"A"`→`"A"`, lowercase `"music"`→`"Music"`.
- [ ] **Step 2:** Place helper (likely inside `EnhancedMusicScreen.kt` as `internal` in `ui.components.shared` via a small new file `SentenceCase.kt` if shared elsewhere; otherwise file-local). Apply at `EnhancedMusicScreen.kt:172`: `FlowTopBar(title = stringResource(R.string.screen_title_music).firstUppercaseOnly())`.
- [ ] **Step 3:** Non-Gradle checks; commit `fix(music): sentence-case music tab header title`.

### Task 2: About creator cards merge + role text

**Files:**
- Edit: `app/src/main/java/io/github/aedev/flow/ui/screens/settings/about/AboutScreen.kt`
- Edit: `app/src/main/res/values/strings.xml`
- Check: `app/src/main/java/io/github/aedev/flow/ui/screens/settings/index/AboutIndex.kt` (only if needed for grouping/key)

- [ ] **Step 1:** In `AboutScreen.kt`, inside `group(key="about.creator")`, add `row(AboutIndex.originalCreator.key) { shape -> CreatorRow(...) }` for A-EDev below the fuckyoustan row. Delete the `group(key="about.other", header=...)` block and its row (or move the existing `row` into the creator group).
- [ ] **Step 2:** Change default `about_original_creator_role` to `Creator of Flow`. Keep `about_original_creator`, `about_original_creator_name` ("A-EDev"), avatar, and `ORIGINAL_CREATOR_URL` as-is.
- [ ] **Step 3:** Non-Gradle checks; commit `feat(about): merge a-edev card under creator and retitle it`.

### Task 3: Reddit → Telegram

**Files:**
- Edit: `app/src/main/java/io/github/aedev/flow/ui/screens/settings/about/BrandIcons.kt` (add `IconTelegram`)
- Edit: `app/src/main/java/io/github/aedev/flow/ui/screens/settings/index/AboutIndex.kt` (reddit → telegram entry)
- Edit: `app/src/main/java/io/github/aedev/flow/ui/screens/settings/about/AboutScreen.kt` (swap nav row; add `TELEGRAM_URL`)
- Edit: `app/src/main/res/values/strings.xml` (labels/summaries/keywords)

- [ ] **Step 1:** Add `internal val IconTelegram: ImageVector by lazy { ... }` to `BrandIcons.kt` (24x24 viewport, plane/paper-plane path, `SolidColor(Color.Black)`, `NonZero` fill — same conventions as `IconReddit`).
- [ ] **Step 2:** `AboutIndex.kt`: rename/replace `reddit` entry key (`about.telegram`), label `R.string.about_telegram`, summary `R.string.about_telegram_subtitle` (e.g. "t.me/EverythingAboutArchive"), same `section_contact`.
- [ ] **Step 3:** `AboutScreen.kt`: add `private const val TELEGRAM_URL = "https://t.me/EverythingAboutArchive"`, swap `nav(AboutIndex.reddit, icon=IconReddit, ...)` → `nav(AboutIndex.telegram, icon=IconTelegram, onClick={open(TELEGRAM_URL)})`. Remove `REDDIT_URL` + `IconReddit` usage.
- [ ] **Step 4:** `strings.xml`: add `about_telegram`="Telegram", `about_telegram_subtitle`="t.me/EverythingAboutArchive"; set `settings_keywords_about` to drop `reddit`, include `telegram`; delete `about_reddit`/`about_reddit_subtitle` (or leave unused — prefer delete). If a reddit string is referenced elsewhere, keep it only where wired.
- [ ] **Step 5:** grep for stray `reddit`/`IconReddit`/`REDDIT_URL` references; non-Gradle checks; commit `feat(about): replace reddit row with telegram link`.

### Task 4: Website → GitHub repo

**Files:**
- Edit: `app/src/main/java/io/github/aedev/flow/ui/screens/settings/about/AboutScreen.kt`
- Edit: `app/src/main/res/values/strings.xml`

- [ ] **Step 1:** Set `WEBSITE_URL` to `"https://github.com/fuckyoustan/SoNara"` (the repo; drop standalone `GITHUB_URL` if redundant or keep both pointing at repo). Website `nav` row still opens this now-repo URL.
- [ ] **Step 2:** Update `about_website_address` subtitle to the repo URL string.
- [ ] **Step 3:** Non-Gradle checks; commit in Task 3's commit or standalone `chore(about): point website row at github repo`.

### Task 5: PingPimp-style floating nav pills

**Files:**
- Edit: `app/src/main/java/io/github/aedev/flow/ui/components/layout/navigation/FlowFloatingNavigationBar.kt`
- Edit: `app/src/main/java/io/github/aedev/flow/ui/components/layout/navigation/FloatingNavItem.kt`
- Tests: existing `FloatingNavGeometryTest.kt` must remain bit-compatible; add/extend pure tests only if pill geometry adds pure logic.

- [ ] **Step 1:** In `FloatingNavItem`, switch from single `contentColor` + traveling indicator to PingPimp pill colors: compute per-item `containerColor` (selected → `MaterialTheme.colorScheme.primary`, else `surfaceContainerLow`) and `contentColor` (selected → `onPrimary`, else `onSurfaceVariant`), animated with `animateColorAsState` (tween ~320ms). Add `selectionScale` animation (selected → ~1.1f, spring MediumBouncy) and `pressScale` (~0.95f) combined in `graphicsLayer`. Give the item a stadium background: `.clip(RoundedCornerShape(24.dp)).background(containerColor).height(FloatingNavItemHeight).defaultMinSize(minWidth=48.dp)`, and for bespoke beside-label mode add horizontal padding (~12dp) only when selected-and-labelled.
- [ ] **Step 2:** `FlowFloatingNavigationBar`/`FloatingNavRow`: stop drawing the traveling indicator at rest (keep drawBehind indicator ONLY while `scrubbing`); colors previously passed via `when{...}` simplify to `FloatingNavItem`'s internal mapping. Keep `HorizontalFloatingToolbar` stadium container, geometry, scrub, fold, overflow.
- [ ] **Step 3:** Verify labels mode: `BESIDE_OPEN` (labels=SELECTED) → selected item shows beside-icon label with expand-animation; `BELOW` (labels=ALWAYS) → labels under icons unchanged; `NONE` (labels=NEVER) → icon-only pills.
- [ ] **Step 4:** Non-Gradle checks; commit `feat(nav): float bar pills with pingpimp selected labels`.

---

### Task 6: Nightly note + wrap-up

- [ ] **Step 1:** Append to `.github/nightly-notes/2026-12-18-feat-google-login-v3.md` `## Improved` bullets: music header title now capitalized per locale (first letter only); About merges A-EDev under the creator card with "Creator of Flow"; Reddit row replaced by Telegram link; website row now points at the GitHub repo; floating nav restyled with PingPimp-style selected pills/labels.
- [ ] **Step 2:** `git diff --check`, `python .github/scripts/nightly_notes.py --check`, review full diff, commit any note bump.
- [ ] **Step 3:** Push all commits to `feat/google-login-v3`; verify remote SHA; report that local Gradle/tests were not run and CI must be triggered/verified on GitHub Actions (feature-branch pushes do not auto-trigger). Do not claim compile/tests pass without CI evidence.
