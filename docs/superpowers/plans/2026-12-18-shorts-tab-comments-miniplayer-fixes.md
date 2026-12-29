# Shorts Tab Trap, Comment Posting Fix, Bottom M3E Composer, Mini Player Restore + Previous Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Fix five reported issues from `log.txt` (build 3.0.0-nightly.61+6e9fa4e): (1) tapping Home/Sort entry from the Home feed leaves no working navigation tab when the Short is a seeded (non-Feed) source; (2) comment posting still fails because the composer token is never read from the first comment page; (3) the comment composer should dock at the bottom and follow Material 3 Expressive; (4) the mini player must hide while Shorts is open and restore after leaving, for video and music; (5) the mini player needs a Previous button in addition to Play/Pause/Next.

**Architecture:** All five fixes operate inside existing navigation, comment, and mini-player machinery — no new subsystems. #1 changes only the bar/rail visibility and highlighted-tab logic in `FlowApp`. #2 reuses the authenticated comments page fetch that already loads the composer. #3 relocates the existing shared composer below the comment list. #4 makes mini-player resolution hide-and-restore instead of permanently hiding. #5 flips an existing preference default so the already-wired Previous/Next row renders.

**Tech Stack:** Kotlin, Jetpack Compose Material 3 Expressive (material3 1.5.0-alpha26), Hilt, kotlinx.serialization, Kotlin coroutines/Flow, existing InnerTube client, GitHub Actions.

**Spec:** Approved design: `docs/superpowers/specs/2026-12-18-shorts-tab-comments-miniplayer-fixes-design.md`.

## Global Constraints

- Edit the local repository and push the completed work to `feat/google-login-v3`.
- Do not run Gradle builds or tests locally; use GitHub Actions for build verification.
- Use flavor-prefixed Gradle tasks in CI, never bare Android tasks.
- Do not change the Room schema; do not add Gson.
- New user-facing strings belong in `app/src/main/res/values/strings.xml` (default locale only).
- Use Material 3 / M3 Expressive theme tokens only — never inline hex colors, gradients, or hand-rolled controls.
- Preserve signed-out browsing, existing comment pagination/reply/timed behavior, and current mini-player preferences/settings.
- One nightly note file per PR; keep existing note files untouched.

## Review Focus

- **#1**: A seeded Short (from Home or any tab's inner page) still shows the navigation bar/rail with the correct owner tab highlighted, and tapping that tab returns via the existing POP_TO_ROOT path; a Feed (tab-root) Short keeps today's tab behavior. Signed-out and rail vs. bottom-bar layouts both considered.
- **#2**: `YouTube.postComment` obtains `createCommentParams` from the first comment page, not the watch placeholder; blank/absent params fall back to the existing clear `error(...)`; comments pager/source/repository signatures unchanged.
- **#3**: Composer renders below the list on both `FlowCommentsBottomSheet` and `PlayerCommentsPanel`; M3E styling uses library text-field styles and theme tokens; no layout regression to sort/pagination/replies/timed controls.
- **#4**: Entering Shorts hides both video and music mini players without corrupting state; leaving restores the video mini when a video is still active and resumes music mini behavior from before; no forced playback state change beyond today's pause-on-enter.
- **#5**: Video mini player shows Previous; Play/Pause remains; Next remains; the existing `miniPlayerShowNextPrevControls`/`miniPlayerShowSkipControls` preferences and settings UI still work.

---

### Task 1: Keep navigation usable on seeded Shorts (#1)

**Files:**
- Modify: `app/src/main/java/io/github/aedev/flow/ui/FlowApp.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/NavigationDestinations.kt` (only if a shared predicate is cleaner; otherwise keep changes to FlowApp)

**Interfaces:**
- Consumes: `barOnScreen`/`barComposed`/`isNavigationRailVisible`/`selectedTab` computation in `FlowApp`, `ownerTab`, `highlightedTab`, `tabTapAction` (POP_TO_ROOT for `tapped == ownerTab && currentTab == null`).
- Produces: bar/rail visibility on `currentTab == null && currentDestinationRoute == SHORTS_ROUTE_PATTERN` and `selectedTab = ownerTab` there.

- [x] **Step 1: Reproduce and pin current behavior.** Confirm from `FlowApp` lines 376-421: `barOnScreen` returns false for a null tab on the Shorts route (not in `PAGES_WITH_NAVIGATION_BAR`), and rail visibility explicitly hides on `SHORTS_ROUTE_PATTERN && currentTab == null`. Record the exact predicates to change.
- [x] **Step 2: Extend bar visibility to seeded Shorts.** Update `barOnScreen` (and the equivalent rail predicate at 385-389) so `currentTab == null && currentDestinationRoute == SHORTS_ROUTE_PATTERN` keeps the bar/rail composed. Reuse the existing `navigationBarShown` or add a targeted `onInnerPage`-style clause — prefer the smallest change (a dedicated `showingShortOverTab` boolean) over touching `PAGES_WITH_NAVIGATION_BAR` semantics.
- [x] **Step 3: Highlight the owner tab on seeded Shorts.** Pass `selectedTab = if (showingShortOverTab) ownerTab else highlightedTab(currentTab, navigationTabs)` into `FlowNavigationChrome`. The existing `tabTapHandler`'s POP_TO_ROOT branch then makes the highlighted tab tap return to that tab's root.
- [x] **Step 4: Check content padding consistency.** Verify the Shorts content padding at FlowApp 439-449 still leaves room for the newly visible bar and adjust only if bars would overlap content.
- [x] **Step 5: Review the diff and rely on GitHub CI.** Confirm no `NavigationDestinations` change is needed beyond what exists; do not run local builds or tests.

### Task 2: Fix comment posting by reading the composer from the first comment page (#2)

**Files:**
- Modify: `app/src/main/java/io/github/aedev/flow/innertube/pages/VideoCommentsPage.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/innertube/YouTube.kt`
- Test: `app/src/test/java/io/github/aedev/flow/innertube/pages/VideoCommentsPageTest.kt`
- Test: `app/src/test/java/io/github/aedev/flow/data/comments/CommentsPagerTest.kt` (if a posting path test fits; optional)

**Interfaces:**
- Consumes: `toVideoCommentsPage`'s `continuationItems()` flattening, `YouTube.comments(continuation, ownVideoId)` authenticated path, `InnerTube.createComment(client, createCommentParams, commentText)` (already exists).
- Produces: `VideoCommentsPage.createCommentParams: String? = null`; `toVideoCommentsPage` extracts it from a `commentSimpleboxRenderer` item in the continuation items; `YouTube.postComment` fetches watch → section continuation token → first comment page → params → `createComment`.

- [x] **Step 1: Extract `createCommentParams` in the page parser.** Add `createCommentParams: String? = null` to `VideoCommentsPage`; in `toVideoCommentsPage` (179-218), scan the flattened `continuationItems()` for a `commentSimpleboxRenderer.submitButton.buttonRenderer.serviceEndpoint.createCommentEndpoint.createCommentParams`, mirroring the existing extractor at 95-111.
- [x] **Step 2: Rewrite `YouTube.postComment` to source params from the first comment page.** Sequence: `check(useLoginForBrowse)`; `require(text.isNotBlank())`; `nextWatch(videoId, authenticated=true).parsedJson().videoCommentsSection()` → cast to `Open` and read `.token` (the section continuation); `nextWatch(continuation = token, authenticated = true).parsedJson().toVideoCommentsPage(videoId).createCommentParams?.takeIf(String::isNotBlank)` else the existing `error("YouTube did not provide a comment composer for this video")`; finally `innerTube.createComment(currentMusicClient(), params, text.trim())`. Keep a single `runCatching` Result wrapper.
- [x] **Step 3: Extend the parser test with the composer-in-first-page fixture.** Add a `reloadContinuationItemsCommand` fixture whose `continuationItems[0]` carries the `commentSimpleboxRenderer` with `createCommentParams`, and assert `toVideoCommentsPage` yields that param. Assert the watch placeholder path still yields null where no composer exists.
- [x] **Step 4: Keep pager/source/repository signatures unchanged.** Confirm `CommentsPager.postComment` still calls `source.postComment(videoId, text.trim())` and `VideoCommentsSource` still delegates to `YouTubeRepository.postComment` → `YouTube.postComment`. No interface change.
- [x] **Step 5: Review the diff and rely on GitHub CI.** Do not run local builds or tests.

### Task 3: Dock the composer at the bottom with M3E styling (#3)

**Files:**
- Modify: `app/src/main/java/io/github/aedev/flow/ui/components/shared/CommentComposer.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/components/shared/FlowCommentsBottomSheet.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/components/videoplayer/sheet/PlayerCommentsPanel.kt`

**Interfaces:**
- Consumes: existing `CommentComposer` callbacks/state contract (text, isPosting, error, onChange, onSubmit).
- Produces: composer rendered below `FlowCommentsList` in both surfaces, styled via M3E `OutlinedTextField`/`TextField` + `TextFieldDefaults` + theme tokens; no new parameters to callers.

- [x] **Step 1: Relocate the composer below the list.** In `FlowCommentsBottomSheet` (100-107) and `PlayerCommentsPanel` (87-94), move the `CommentComposer` after `FlowCommentsList` so it docks at the bottom of the sheet/panel column.
- [x] **Step 2: Restyle `CommentComposer` with M3 Expressive.** Keep the shared composable's API; switch the field to the M3E look (rounded `FilledTextField`-or-outlined via `TextFieldDefaults`/`FilledTextFieldDefaults` from material3 alpha, `MaterialTheme.shapes`, error colors from `MaterialTheme.colorScheme`). Preserve `singleLine = false`, `maxLines = 4`, placeholder, and the disabled/loading send button. No inline hex colors, no gradients.
- [x] **Step 3: Verify all call sites still compile.** Confirm both host surfaces pass the same parameters after relocation; no other callers exist (the community `MediaPostCommentsSheet` stays read-only and untouched).
- [x] **Step 4: Review the diff and rely on GitHub CI.** Do not run local builds or tests.

### Task 4: Hide and restore the mini player across Shorts (#4)

**Files:**
- Modify: `app/src/main/java/io/github/aedev/flow/ui/ActiveMiniPlayer.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/FlowApp.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/player/GlobalPlayerState.kt` (only if a restore helper is needed)

**Interfaces:**
- Consumes: `resolveActiveMiniPlayer(hasVideo, videoVisible, videoInBackground, onShortsPlayer, hasMusic, musicSuppressed, remoteSession)`, `GlobalPlayerState.showMiniPlayer()/hideMiniPlayer()/isMiniPlayerVisible`, the existing `LaunchedEffect(isShortsPlayerRoute)` at FlowApp 235-242.
- Produces: music suppression on Shorts inside `resolveActiveMiniPlayer`; a remembered pre-Shorts mini-player state in FlowApp that restores the video mini (`showMiniPlayer()` when `currentVideo != null`) and leaves music restoration to the existing sheet logic on exit.

- [x] **Step 1: Suppress music mini player on Shorts.** Add an `onShortsPlayer` guard for the `hasMusic` branch in `resolveActiveMiniPlayer` so music mini does not compose over Shorts (mirroring the existing video `hasVideo && onShortsPlayer -> None` case).
- [x] **Step 2: Preserve and restore player visibility through route resolution.** Keep the existing pause-on-entry effect, remove the permanent `hideMiniPlayer()` mutation, and let `resolveActiveMiniPlayer` suppress both video and music while Shorts is active. The existing player visibility state then naturally composes the mini player again after leaving and survives composition recreation.
- [x] **Step 3: Gate the restore against real exit.** Verify the effect re-runs on the Shorts-route value change (route pattern is `shorts?src={src}`; `isShortsPlayerRoute` derives from `currentRoute == SHORTS_ROUTE_KEY`), not against back-stack pops below the Short.
- [x] **Step 4: Review the diff and rely on GitHub CI.** Do not run local builds or tests.

### Task 5: Show the Previous button on the mini player (#5)

**Files:**
- Modify: `app/src/main/java/io/github/aedev/flow/data/local/PlayerPreferences.kt` (default flip)

**Interfaces:**
- Consumes: `miniPlayerShowNextPrevControls` preference Flow (default false today), `MiniPlayerControls`' `showNextPrevControls` row (SkipPrevious/±10s/SkipNext), `MiniPlayerSlot`'s `onPrevious = playPrevious()`.
- Produces: video mini player renders Previous, Play/Pause, and Next by default; `miniPlayerShowNextPrevControls` stays configurable via the existing settings.

- [x] **Step 1: Flip the default.** Change `miniPlayerShowNextPrevControls`'s default to `true` so the already-wired Previous row shows without user action. Confirm no other default-false consumers depend on the old default (settings screen reads the Flow value, so a default change propagates cleanly).
- [x] **Step 2: Verify the 3-button layout reads as Previous | Play/Pause | Next.** Confirm `MiniPlayerControls` renders Play/Pause (top-center) plus the bottom row (SkipPrevious, ±10s, SkipNext) — the combination yields previous/next around play-pause as requested. Do not redesign the row.
- [x] **Step 3: Review the diff and rely on GitHub CI.** Do not run local builds or tests.

### Task 6: Integrate, verify, and push

**Files:**
- Create: `.github/nightly-notes/2026-12-18-shorts-tab-comments-miniplayer-fixes.md`
- Generated/changed files from Tasks 1–5
- Modify: `docs/superpowers/plans/2026-12-18-shorts-tab-comments-miniplayer-fixes.md` (this plan, kept current)

- [x] **Step 1: Inspect the complete diff and repository status.** Confirm only the five requested fixes, required resources, tests, and the nightly note are changed; preserve unrelated user work.
- [x] **Step 2: Run repository-prescribed non-build checks only if available without Gradle.** `git diff --check`, nightly-notes `--check`, and any static checks that do not require Gradle; otherwise record GitHub CI as the verification source.
- [x] **Step 3: Commit the implementation.** Use a focused message such as `fix(player): restore user navigation on seeded shorts, wire comment posting, dock comment composer, restore mini player, add previous button`.
- [x] **Step 4: Push `feat/google-login-v3` and inspect GitHub Actions.** Report the commit plus CI result; do not claim success until GitHub reports it. The feature branch push did not trigger a workflow for the new SHA.
