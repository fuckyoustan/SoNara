# Design — Shorts tab trap, comment posting fix, bottom M3E composer, mini player restore + previous button

Date: 2026-12-18 · Branch: `feat/google-login-v3` · Status: approved

## Intent

Five small improvements reported from `log.txt` (app 3.0.0-nightly.61+6e9fa4e, the just-shipped build):

1. **BUG** — Opening a Short from the Home feed (not from the Shorts tab) breaks navigation: the Home tab can no longer be tapped; only the system back button returns home.
2. **BUG** — Comment posting still fails with `IllegalStateException: YouTube did not provide a comment composer for this video`.
3. Move the comment input field to the **bottom** of the comment surfaces and restyle it with Material 3 Expressive.
4. When a mini player (video or music) is active, **hide it on opening Shorts and restore it on leaving**.
5. Give the mini player a **previous** button so it has three: previous, play/pause, next.

## Constraints (standing)

- Edit locally and push; build/verify ONLY on GitHub Actions (never run Gradle/tests locally).
- Material 3 / M3 Expressive (material3 1.5.0-alpha26) for UI; theme tokens only.
- Strings in `app/src/main/res/values/strings.xml` (default locale only).
- No Room schema changes; no new Gson.
- Preserve signed-out/local behavior and existing comment read/pagination/reply/timed behavior.
- One nightly note per PR.

## Findings that shaped the design

### #1 Root cause
A Short tapped on Home opens `shorts?src=seeded`. `flowTabForDestination` returns `FlowTab.Shorts` only when `src == Feed`, so `src=seeded` yields `currentTab == null`. Then `navigationBarShown` returns false (no current tab and shorts is not in `PAGES_WITH_NAVIGATION_BAR`), so `barComposed = false`, and `isNavigationRailVisible` is false too (`currentDestinationRoute == SHORTS_ROUTE_PATTERN && currentTab == null`). Result: the whole nav bar/rail disappears; the only way home is the system back gesture. (There is no "unclickable tab" state — the bar simply stops composing.)

### #2 Root cause
`YouTube.postComment` reads `createCommentParams` from the comment placeholder `commentSimpleboxRenderer` in the watch response (`videoCommentsSection()`). On the real endpoint the composer only arrives as the first item of the **first comment page** (`reloadContinuationItemsCommand.continuationItems[0]`), which is fetched by `YouTube.comments(continuation, ownVideoId)` → `toVideoCommentsPage`. The parser never extracts `createCommentParams` from that page, so `postComment` throws.

### #3 Current state
`CommentComposer` renders above the list in both `FlowCommentsBottomSheet` and `PlayerCommentsPanel`. Both are `Column { composer; list(weight 1f) }`.

### #4 Current state
`resolveActiveMiniPlayer` already returns `None` on Shorts for video, AND `FlowApp`'s `LaunchedEffect(isShortsPlayerRoute)` calls `GlobalPlayerState.hideMiniPlayer()` + `pause()` on enter — but nothing restores it on exit. Music is not suppressed on Shorts by `resolveActiveMiniPlayer` (no `onShortsPlayer` branch for `hasMusic`).

### #5 Current state
All plumbing exists: `MiniPlayerControls` renders Previous/±10s/Next only when `showSkipControls || showNextPrevControls` (both preference-backed, default false). `onPrevious = playPrevious()` already wired. So: make the previous button reachable by default.

## Approaches considered

### #1 — two options
- **A (recommended): keep the bar/rail on non-Feed Shorts, highlight `ownerTab`.** Treat `currentTab == null && route == SHORTS_ROUTE_PATTERN` as "inner page with navigation bar", highlight `ownerTab` (Home) in chrome, and let the existing `tabTapAction` POP_TO_ROOT (`tapped == ownerTab && currentTab == null` → `popBackStack(tab.route)`) return home. Smallest change, reuses every existing navigation rule, reaches into `FlowApp` bar/rail flags and chrome `selectedTab`.
- **B: change the Shorts route source mapping** so seeded Shorts keep `currentTab == Home`. Larger semantic change; a Short opened over a non-home tab would then highlight wrong tab. Rejected.

### #2 — two options
- **A (recommended): extract `createCommentParams` from the first comment page and fetch it in `postComment`.** Add `createCommentParams: String?` to `VideoCommentsPage`, extract from `toVideoCommentsPage`, and rewrite `YouTube.postComment` to: watch → section continuation token → first comment page → params → `createComment`. Signatures of `CommentsPager`/`CommentsSource`/`YouTubeRepository` unchanged.
- **B: hoist params to `CommentsPageResult`/`CommentsSource` and pass through pager.** More surface area for no benefit; posting is a cold `postComment` call. Rejected.

### #3 — two options
- **A (recommended): move composer after the list in both surfaces (`Column { list(weight 1f); composer }`), restyle composer with M3E.** Keeps the shared composer; docking at bottom is one relocation per surface.
- **B: rewrite composer as a bottom app-bar.**
- Style: keep M3 library components (OutlinedTextField or FilledTextField with `TextFieldDefaults` / `FilledTextFieldDefaults` from the M3 alpha) + theme tokens; no hand-rolled field.

### #4 — two options
- **A (recommended): remember pre-Shorts mini player; restore on exit + suppress music on Shorts.** Add an `onShortsPlayer -> None` branch for music in `resolveActiveMiniPlayer`, and change the FlowApp effect to remember whether video mini was visible / music was unsuppressed before entering, restoring on leave (`GlobalPlayerState.showMiniPlayer()` when `currentVideo != null`; music resumes via the music sheet logic). Avoids permanent `hideMiniPlayer()`.
- **B: only stop calling `hideMiniPlayer()` and rely on `resolveActiveMiniPlayer`.** Since resolution already returns None for video on Shorts, this restores video automatically on exit — but leaves music unresolved and changes pause behavior. Partial; rejected in favor of A.
- Decision within A: whether the media **pauses** on entering Shorts stays as-is today (pause has shipped behavior) — only *visibility* hides/restores; playback state is not forced either way beyond what exists.

### #5 — two options
- **A (recommended): make previous reachable by default without new plumbing.** Flip the mini-player control presentation so Previous | Play/Pause | Next render by default (play/pause already always present at top; the bottom row shows Previous/±10s/Next). Keep `showSkipControls`/`showNextPrevControls` preferences available; default `miniPlayerShowNextPrevControls` to true, OR render Previous unconditionally. Simplest user-visible fix: default the existing `miniPlayerShowNextPrevControls` preference to `true` so the bottom row (SkipPrevious, ±10s, SkipNext) appears on the video mini player. Play/pause already exists at top; combined that is previous + play/pause + next.
- **B: redesign mini player into a single 3-button row.** More visual change than requested; rejected.

## The design (as approved above)

1. **#1** — In `FlowApp.kt`: make `barOnScreen`/`isNavigationRailVisible` treat `currentTab == null && currentDestinationRoute == SHORTS_ROUTE_PATTERN` as a bar/rail-visible route; pass `selectedTab = if (currentTab == null && route == SHORTS_ROUTE_PATTERN) ownerTab else highlightedTab(...)` into `FlowNavigationChrome`. Existing `tabTapAction`/`tapTab` handle the tap (POP_TO_ROOT).
2. **#2** — `VideoCommentsPage` gains `createCommentParams: String? = null`; `toVideoCommentsPage` extracts it from `commentSimpleboxRenderer` in `continuationItems()`; `YouTube.postComment` fetches watch → section continuation → first comment page → params, then posts; falls back to the existing clear error when params are absent.
3. **#3** — In `FlowCommentsBottomSheet` and `PlayerCommentsPanel`, move `CommentComposer` below the list; restyle `CommentComposer` with M3E field (theme tokens).
4. **#4** — `resolveActiveMiniPlayer`: add music suppression on Shorts; FlowApp stores pre-Shorts mini-player presence and restores video mini on exit; no permanent `hideMiniPlayer()`.
5. **#5** — Default `miniPlayerShowNextPrevControls` to true (previous/next visible on video mini player); keep preferences/settings intact.

## Files touched (expected)

- `app/src/main/java/io/github/aedev/flow/ui/FlowApp.kt` (#1, #4)
- `app/src/main/java/io/github/aedev/flow/ui/NavigationDestinations.kt` (`ownerTab`/highlight helpers reused, may only need small change) (#1)
- `app/src/main/java/io/github/aedev/flow/innertube/pages/VideoCommentsPage.kt` (#2)
- `app/src/main/java/io/github/aedev/flow/innertube/YouTube.kt` (#2)
- `app/src/main/java/io/github/aedev/flow/ui/components/shared/CommentComposer.kt` (#3)
- `app/src/main/java/io/github/aedev/flow/ui/components/shared/FlowCommentsBottomSheet.kt` (#3)
- `app/src/main/java/io/github/aedev/flow/ui/components/videoplayer/sheet/PlayerCommentsPanel.kt` (#3)
- `app/src/main/java/io/github/aedev/flow/utils/ActiveMiniPlayer.kt` (#4)
- `app/src/main/java/io/github/aedev/flow/data/local/PlayerPreferences.kt` (+ default flip) (#5)
- `app/src/main/java/io/github/aedev/flow/player/GlobalPlayerState.kt` (restore helper if needed) (#4)
- tests: `VideoCommentsPageTest`, pager test additions (#2)
- `app/src/main/res/values/strings.xml` (only if a new string is needed)
- `.github/nightly-notes/2026-12-18-shorts-tab-comments-miniplayer-fixes.md` (one note)

## Non-goals / anti-goals

- No redesign of Shorts player or navigation model; no new tabs; no bottom-sheet rewrite.
- No forced resume of paused playback on leaving Shorts beyond current behavior.
- No removal of existing ±10s skip or mini-player preferences.
- No change to comment paging/replies/timed behavior or signed-out flows.
