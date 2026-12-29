# Design — SoNara visual identity overhaul (familiar layouts, own character, M3 Expressive)

Date: 2026-12-20 · Branch: `feat/google-login` · Status: approved by the user in conversation

## Intent

SoNara is a fork of Flow and still looks like it: Flow Default is a YouTube-red palette, shapes are
Material defaults, and the type scale is Flow's. The user wants SoNara to look different from Flow, stay
familiar to people who use YouTube and YouTube Music every day, and carry a Material 3 touch.

## Decisions already made by the user

- Navigation style stays as SoNara ships it (SoNara already has several navigation styles). Not part of this work.
- The music player layout stays; it only gets a small SoNara signature so it stops reading as Flow's.
- Every other item from the proposal is approved: theme foundation, video cards, video player, Library as
  "Kamu", search, settings, small details.
- Work lands on `feat/google-login` first.

## Goals

- A SoNara palette that is the default for anyone who never chose a theme, distinct from YouTube red.
- One shape family (corners) and one type scale that belong to SoNara.
- Screens that follow the layout patterns of YouTube and YouTube Music, built from M3 components and theme tokens.

## Non-goals and anti-goals

- No new navigation style, no layout change to the music player.
- No copy of YouTube's brand colours, logo or wording. Familiar means layout, not branding.
- No gradients, blur or translucent panels (AGENTS.md); no hex colours outside palette files.
- No Room schema changes, no new dependencies, no bundled binary assets in this phase.

## Constraints

- Nothing compiles locally; CI on GitHub Actions is the only build and test run.
- Existing stored theme names must keep working: `ThemeMode` is stored by name, so names are only added.
- Strings only in default `values/strings.xml`. File size budgets in AGENTS.md. One nightly note per PR.

## Approaches considered

1. **Foundation first, then screens (chosen).** Palette, shapes and type change every screen at once, so
   later screen work inherits them. Cost: the first push changes look without changing layout.
2. Screens first, theme last. Each screen would be restyled twice.
3. One big-bang branch. Cannot be verified in pieces on CI.

## How it is split

- **Plan A (this phase):** theme foundation: SoNara palette as default, shape scale, type scale, thumbnail radius.
- **Plan B:** video feed, video cards, search.
- **Plan C:** video player info area and comments layout.
- **Plan D:** Library as "Kamu", settings grouping.
- **Plan E:** music player signature touch and music home polish.
Plans B to E are written after Plan A is on the branch, from a fresh read of the screens they touch.

## Calls made without the user (can be reversed)

- Palette character: a warm coral-red derived from the SoNara logo red, tonal rather than pure `#FF0000`,
  with warm neutral surfaces. Reason: stays recognisable next to the logo and launcher icon, no longer reads as YouTube.
- Font: stays the system font in Plan A. Reason: bundling a font means committing binary files that cannot be
  checked locally. Identity comes from weights and tracking. A bundled font can be a later, separate change.
- Existing explicit theme choices are untouched. Only unset choices fall back to the SoNara palette.
