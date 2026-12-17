# Music Home Layout Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Give the music tab a fixed YouTube Music / Metrolist style order (no per-session shuffle), with the signed-in server shelves rendered in server order and SoNara personal shelves placed between them.

**Architecture:** A pure policy file decides the fixed section order and splits the server shelves into a head and a tail with globally unique keys. `musicHomeFeed` is reordered to use it and loses its `sectionOrder` parameter. `EnhancedMusicScreen` drops the shuffled order and gets a logo in its top bar.

**Tech Stack:** Kotlin, Jetpack Compose Material 3, JUnit4 + Truth for the policy test.

**Spec:** `docs/superpowers/specs/2026-12-17-music-home-layout-design.md`

## Global Constraints

- Material 3 tokens only; no gradients, blur, hex colours (AGENTS.md anti-slop).
- No new fetches, no new ViewModels; keep `sharedMusicViewModel()`.
- User-facing strings only in `app/src/main/res/values/strings.xml`; this plan adds none.
- Package map: policy file lives next to the feed in `ui/components/music/section/`, `internal`.
- Hidden-shelf settings (`MusicHomeShelf`, `shown(...)`) keep working; `DYNAMIC_HOME` hides both server parts.
- Do not bump versions; do not touch Room schema; touch no other tab.
- ktlint: ASCII-sorted imports, lines up to 140 chars. Nothing compiles locally (no Android SDK): verification is the CI build.
- Commit trailers on every commit:
  `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>` and `Claude-Session: https://claude.ai/code/session_01UzDRV2wSQZvxatz7ZhzURh`

## Review Focus

- Fewer than two server shelves (offline, signed out): head holds what exists, tail is empty, no crash.
- Two server shelves with the same title: keys stay unique across head and tail (duplicate keys crash a `LazyColumn`).
- Every server shelf filtered out as a duplicate of a dedicated shelf: head and tail both empty.
- All shelves hidden in settings: feed draws only the chips, no crash.
- A mood chip is selected: feed still returns early to the chip page, order untouched.

---

### Task 1: Layout policy

**Files:**
- Create: `app/src/main/java/io/github/aedev/flow/ui/components/music/section/MusicHomeLayoutPolicy.kt`
- Test: `app/src/test/java/io/github/aedev/flow/ui/components/music/section/MusicHomeLayoutPolicyTest.kt`

**Interfaces:**
- Produces:
  - `internal object MusicHomeLayout`
    - `val leadingSections: List<HomeSectionType>` = `listOf(QUICK_PICKS)`
    - `val trailingSections: List<HomeSectionType>` = `DAILY_DISCOVER, FROM_COMMUNITY, RECOMMENDED, SIMILAR_TO, MIXED_FOR_YOU, FAVORITE_ARTIST_ALBUMS, TOP_ALBUMS, NEW_RELEASES, LIVE_PERFORMANCES, MUSIC_VIDEOS_FOR_YOU, MUSIC_VIDEOS, GENRES, POPULAR_ARTISTS, CHARTS, MOODS_AND_GENRES`
    - `const val SERVER_HEAD_SHELVES = 2`
    - `fun serverShelves(sections: List<MusicSection>): ServerShelves`
  - `internal data class ServerShelf(val key: String, val section: MusicSection)`
  - `internal data class ServerShelves(val head: List<ServerShelf>, val tail: List<ServerShelf>)`

- [ ] **Step 1: Write the failing tests** in `MusicHomeLayoutPolicyTest` (JUnit4 `@Test`, `com.google.common.truth.Truth.assertThat`, sections built as `MusicSection(title = t, tracks = emptyList())`):
  - `orderCoversEverySectionOnce`: `leadingSections + trailingSections + HomeSectionType.DYNAMIC_HOME` contains each `HomeSectionType.entries` element exactly once.
  - `orderIsStable`: `leadingSections` and `trailingSections` are equal on two reads and `leadingSections.single() == QUICK_PICKS`.
  - `serverShelvesKeepServerOrderAndSplitAtTwo`: titles `A,B,C,D` give head `[A,B]`, tail `[C,D]`.
  - `serverShelvesDropDedicatedDuplicates`: titles `Quick picks,A,Listen again,B,C` give head `[A,B]`, tail `[C]`.
  - `serverShelvesWithFewerThanTwoLeaveTailEmpty`: `[A]` gives head `[A]`, tail empty; `[]` gives both empty.
  - `serverShelfKeysAreUniqueAcrossHeadAndTail`: titles `A,A,A` give three distinct keys over `head + tail`.
  - `allDuplicatesYieldNothing`: titles `Quick picks,Recommended` give both lists empty.

- [ ] **Step 2: Run to verify failure**

Run: `./gradlew :app:testGithubDebugUnitTest --tests '*MusicHomeLayoutPolicyTest'`
Expected: FAIL (compilation error, `MusicHomeLayout` undefined). If no Android SDK is present, skip the run and rely on CI.

- [ ] **Step 3: Implement the policy.** Filter with the existing `String.isDuplicateOfADedicatedShelf()`; build keys with the existing `uniqueItemKeys(bases)` over `"dynamic:${title}"` for the whole filtered list, then `take`/`drop` `SERVER_HEAD_SHELVES`. File header comment style: copy the license block from `MusicHomeFeed.kt`. No new comments except one KDoc line on `serverShelves` saying why the keys are computed over the whole list.

- [ ] **Step 4: Run tests, expect PASS** (same command; or CI).

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/io/github/aedev/flow/ui/components/music/section/MusicHomeLayoutPolicy.kt \
        app/src/test/java/io/github/aedev/flow/ui/components/music/section/MusicHomeLayoutPolicyTest.kt
git commit -m "feat(music): fixed music home order and server shelf split"
```

### Task 2: Reorder the feed

**Files:**
- Modify: `app/src/main/java/io/github/aedev/flow/ui/components/music/section/MusicHomeFeed.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/components/music/section/MusicHomeFeedShelves.kt` (`dynamicHome`)
- Modify: `app/src/androidTest/java/io/github/aedev/flow/ui/components/music/section/MusicHomeFeedKeyTest.kt`

**Interfaces:**
- Consumes: `MusicHomeLayout`, `ServerShelf` from Task 1.
- Produces:
  - `musicHomeFeed(...)` without the `sectionOrder` parameter; every other parameter unchanged.
  - `internal fun LazyListScope.dynamicHome(shelves: List<ServerShelf>, downloaded: Set<String>, onSongClick: (MusicTrack, List<MusicTrack>, String?) -> Unit, onAlbumClick: (String) -> Unit, onTrackMenu: (MusicTrack) -> Unit, onCollectionMenu: (MusicTrack) -> Unit)`; item `key` is `ServerShelf.key`, `keyNamespace` is `"dynamic_${key}"`.

- [ ] **Step 1: Update `MusicHomeFeedKeyTest`** to stop passing `sectionOrder`; add one case with `dynamicSections` of three sections titled `Same`,`Same`,`Same` asserting the feed composes without a duplicate-key crash (reuse the file's existing assertion style).

- [ ] **Step 2: Rewrite `dynamicHome`** to take `shelves: List<ServerShelf>` and emit one `MusicTrackCardShelf` item per shelf, content unchanged from today (cards, artist shape and collection opening are already chosen per item by `MusicTrackCardShelf`).

- [ ] **Step 3: Reorder `musicHomeFeed`.** After the chip row and the chip-page early return, emit in this order, each still behind its existing `shown(...)` check:
  1. `SPEED_DIAL` (`SpeedDialSection`)
  2. `MusicHomeLayout.leadingSections` through the existing `when` (Quick picks)
  3. `LISTEN_AGAIN`
  4. server head: `dynamicHome(serverShelves.head, ...)` gated by `shown(MusicHomeShelf.DYNAMIC_HOME)`
  5. `yourLibrary(...)`, `ON_REPEAT`, `ROTATION`, `REDISCOVER`, `DEEP_CUTS`, `ARTISTS_FOR_YOU`, `similarDiscovery(...)`
  6. server tail, same gate
  7. `MusicHomeLayout.trailingSections` through the existing `when`; the `DYNAMIC_HOME` branch of the `when` is deleted.
  Compute `val serverShelves = MusicHomeLayout.serverShelves(uiState.dynamicSections)` once at the top. Delete the `sectionOrder` parameter and its KDoc mention.

- [ ] **Step 4: Verify no leftovers**

Run: `grep -rn "sectionOrder" app/src` — expected: only `EnhancedMusicScreen.kt` (removed in Task 3).

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/io/github/aedev/flow/ui/components/music/section/MusicHomeFeed.kt \
        app/src/main/java/io/github/aedev/flow/ui/components/music/section/MusicHomeFeedShelves.kt \
        app/src/androidTest/java/io/github/aedev/flow/ui/components/music/section/MusicHomeFeedKeyTest.kt
git commit -m "feat(music): render server shelves in order with personal shelves between"
```

### Task 3: Screen, top bar, note

**Files:**
- Modify: `app/src/main/java/io/github/aedev/flow/ui/screens/music/EnhancedMusicScreen.kt`
- Create: `.github/nightly-notes/2026-12-17-feat-google-login.md`

**Interfaces:**
- Consumes: `musicHomeFeed` without `sectionOrder` (Task 2); `FlowTopBar` slot overload `FlowTopBar(title: @Composable () -> Unit, leading: @Composable (() -> Unit)?, actions: ...)` and `FlowLogo(modifier)` from `ui/components/shared/FlowLogo.kt`.

- [ ] **Step 1: Remove the shuffle.** Delete the `sectionOrder` block, the `java.util.Random` import and the `HomeSectionType` import; stop passing `sectionOrder = ...` to `musicHomeFeed`.

- [ ] **Step 2: Top bar.** Use the slot-based `FlowTopBar` with `leading = { FlowLogo(Modifier.size(32.dp)) }`, title `Text(stringResource(R.string.screen_title_music), style = MaterialTheme.typography.titleLarge)`, and the existing search action. Imports sorted ASCII.

- [ ] **Step 3: Nightly note** `.github/nightly-notes/2026-12-17-feat-google-login.md`:

```
## Improved
- The music tab now keeps a fixed order like YouTube Music: speed dial, quick picks, listen again, then your shelves.
```
Check with `python3 .github/scripts/nightly_notes.py --check` — expected: exit 0.

- [ ] **Step 4: Verify no leftovers**

Run: `grep -rn "sectionOrder\|java.util.Random" app/src/main/java/io/github/aedev/flow/ui/screens/music/EnhancedMusicScreen.kt` — expected: no output.

- [ ] **Step 5: Commit and push**

```bash
git add app/src/main/java/io/github/aedev/flow/ui/screens/music/EnhancedMusicScreen.kt .github/nightly-notes/2026-12-17-feat-google-login.md
git commit -m "feat(music): drop shuffled order, add logo to music top bar"
git -c push.negotiate=true push -q origin feat/google-login
```
Then the user runs CI from `feat/google-login` and checks on device: order is identical across two app launches, speed dial and quick picks lead, server shelves follow the YouTube Music order, mood chip still opens its page.
