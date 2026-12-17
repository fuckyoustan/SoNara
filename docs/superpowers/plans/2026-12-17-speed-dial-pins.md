# Speed Dial Pins Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Metrolist-style paged speed dial with pinnable playlists, and a title-only music header.

**Architecture:** A pure policy file builds the tile list and pages and toggles pins. Pins are a list of ids in the player preferences DataStore, exposed through the library view model and the collection actions view model. `SpeedDialSection` is rewritten around the policy.

**Tech Stack:** Kotlin, Compose Material 3 Expressive, DataStore Preferences, Hilt, JUnit4 + Truth.

**Spec:** `docs/superpowers/specs/2026-12-17-speed-dial-pins-design.md`

## Global Constraints

- No Room schema change; no gradient, blur, translucent panel, or hex colour; theme tokens only.
- Strings only in `app/src/main/res/values/strings.xml`. No new comments except non-obvious WHY.
- At most 8 pins; at most 2 pages of 9 cells; dice tile is the last cell of page one.
- Keep item key `speed_dial` and the `shown(MusicHomeShelf.SPEED_DIAL)` gate.
- Commit trailers: `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>` and `Claude-Session: https://claude.ai/code/session_01UzDRV2wSQZvxatz7ZhzURh`. Nothing compiles locally; CI is the check.

## Review Focus

- A pinned playlist that was deleted or is no longer in the library: its tile is dropped, no crash, pin id kept.
- Pinning the 9th playlist: rejected, list unchanged, user told.
- Zero pins, zero ranked songs: the dice tile alone is not shown (section hidden as today).
- Fewer than 8 entries: dice follows the last entry on page one; no second page, one page dot row hidden.
- A ranked song that duplicates another (same videoId): shown once.

---

### Task 1: Speed dial policy

**Files:**
- Create: `app/src/main/java/io/github/aedev/flow/ui/components/music/section/SpeedDialPolicy.kt`
- Test: `app/src/test/java/io/github/aedev/flow/ui/components/music/section/SpeedDialPolicyTest.kt`

**Interfaces:**
- Produces (all `internal`):
  - `const val SPEED_DIAL_MAX_PINS = 8`, `const val SPEED_DIAL_PAGE_SIZE = 9`, `const val SPEED_DIAL_MAX_ENTRIES = 17`
  - `sealed interface SpeedDialCell` with `data class Song(val track: MusicTrack)`, `data class Playlist(val playlist: MusicPlaylist, val pinned: Boolean)`, `data object Shuffle`
  - `fun speedDialEntries(pinnedIds: List<String>, library: List<MusicPlaylist>, songs: List<MusicTrack>): List<SpeedDialCell>`: pinned first in pin order, only ids found in `library`, then songs distinct by `videoId`, capped at `SPEED_DIAL_MAX_ENTRIES`; never contains `Shuffle`.
  - `fun speedDialPages(entries: List<SpeedDialCell>): List<List<SpeedDialCell>>`: empty list for no entries; page one holds up to 8 entries followed by `Shuffle`; page two holds the next up to 9.
  - `fun togglePin(pinned: List<String>, id: String): PinResult` with `sealed interface PinResult { data class Changed(val ids: List<String>); data object Full }`: removes `id` if present, appends if absent and fewer than 8, else `Full`.

- [ ] **Step 1: Write failing tests** in `SpeedDialPolicyTest` (JUnit4, Truth): `pinnedComeFirstInPinOrder`, `unresolvedPinsAreDropped`, `songsFillAfterPinsAndDedupe`, `entriesAreCappedAtSeventeen`, `noEntriesNoPages`, `firstPageHoldsEightEntriesThenShuffle`, `fewEntriesPutShuffleAfterTheLastEntry`, `secondPageHoldsTheNextNine`, `toggleAddsThenRemoves`, `ninthPinIsRejected`.
- [ ] **Step 2: Run** `./gradlew :app:testGithubDebugUnitTest --tests '*SpeedDialPolicyTest'`. Expected: FAIL (undefined). No Android SDK here: skip the run, CI is the check.
- [ ] **Step 3: Implement** the signatures above in `SpeedDialPolicy.kt` (license header copied from `MusicHomeFeed.kt`).
- [ ] **Step 4: Run again.** Expected: PASS (via CI).
- [ ] **Step 5: Commit** `feat(music): speed dial entries, pages and pin toggle policy`.

### Task 2: Pin storage, view models, menu action

**Files:**
- Modify: `app/src/main/java/io/github/aedev/flow/data/local/PlayerPreferences.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/screens/music/MusicHomeLibraryViewModel.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/components/music/section/MusicHomeLibraryShelves.kt` (`MusicHomeLibrary`)
- Modify: `app/src/main/java/io/github/aedev/flow/ui/screens/music/MusicCollectionActionsViewModel.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/components/music/sheet/MusicCollectionQuickActionsSheet.kt`
- Modify: `app/src/main/res/values/strings.xml`

**Interfaces:**
- Consumes: `togglePin`, `PinResult` from Task 1.
- Produces:
  - `PlayerPreferences.pinnedSpeedDialPlaylists: Flow<List<String>>` and `suspend fun setPinnedSpeedDialPlaylists(ids: List<String>)` (key `stringPreferencesKey("speed_dial_pinned_playlists")`, ids joined by `"\n"`, blank entries dropped).
  - `MusicHomeLibraryViewModel.pinnedPlaylistIds: StateFlow<List<String>>` and `pinnablePlaylists: StateFlow<List<MusicPlaylist>>` (all music playlists with no 20 limit, plus the Liked music card first), both `WhileSubscribed(5_000)`.
  - `MusicHomeLibrary` gains `pinnedIds: List<String> = emptyList()` and `pinnable: List<MusicPlaylist> = emptyList()`.
  - `MusicCollectionActionsViewModel.pinnedIds: StateFlow<List<String>>` and `fun togglePin(id: String, announce: (Int) -> Unit)`.
  - Strings `speed_dial_pin` "Pin to Quick play", `speed_dial_unpin` "Unpin from Quick play", `speed_dial_pins_full` "You can pin up to 8 playlists".

- [ ] **Step 1: Add the preference key and accessors** in `PlayerPreferences` next to `HIDDEN_MUSIC_HOME_SHELVES`.
- [ ] **Step 2: Extend the library view model and `MusicHomeLibrary`**, and wire both into the `remember` key list of `EnhancedMusicScreen` where `MusicHomeLibrary(...)` is built.
- [ ] **Step 3: `togglePin` in the actions view model** using `togglePin`; on `Full` call `announce(R.string.speed_dial_pins_full)`.
- [ ] **Step 4: Add the pin row** to `MusicCollectionQuickActionsSheet` in the second group, shown only when `!item.isAlbum && isSaved` (verify `isSaved` is true for the viewer's own playlists; if not, also show it when the playlist is user-created and rule it in the ledger). Label is Unpin when `item.id in pinnedIds`.
- [ ] **Step 5: Commit** `feat(music): pin playlists to quick play`.

### Task 3: Speed dial UI, header, note

**Files:**
- Modify: `app/src/main/java/io/github/aedev/flow/ui/components/music/section/SpeedDialSection.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/components/music/section/MusicHomeFeed.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/screens/music/EnhancedMusicScreen.kt`
- Modify: `.github/nightly-notes/2026-12-17-feat-google-login.md`

**Interfaces:**
- Consumes: `speedDialEntries`, `speedDialPages`, `SpeedDialCell` (Task 1); `MusicHomeLibrary.pinnedIds/pinnable/onPlaylistClick` (Task 2).
- Produces: `SpeedDialSection(speedDialTracks: List<MusicTrack>, library: MusicHomeLibrary, onSongClick: (MusicTrack, List<MusicTrack>, String?) -> Unit, modifier: Modifier = Modifier, downloadedTrackIds: Set<String> = emptySet(), onTrackMenu: (MusicTrack) -> Unit = {}, onPlaylistMenu: (MusicPlaylist) -> Unit = {})`.

- [ ] **Step 1: Rewrite `SpeedDialSection`**: `HorizontalPager` over `speedDialPages(...)`; each page is 3 rows of 3 equal square tiles (`weight(1f).aspectRatio(1f)`), `MaterialTheme.shapes.extraLarge` clip, `AsyncImage` Crop artwork, title in a bottom strip using a solid `surfaceContainerHighest` colour and `labelLargeEmphasized`; pinned playlist tiles carry a small pin icon in a `secondaryContainer` circle; song tiles keep the now-playing overlay and downloaded badge; the dice tile uses `tertiaryContainer` and calls the existing shuffle behaviour (shuffled songs). Dots below only when there is more than one page, built from `Box` + `CircleShape` in `primary` / `outlineVariant`; use a Material 3 page indicator instead if the resolved artifact has one. Section header unchanged. Hide the section when `speedDialEntries(...)` is empty.
- [ ] **Step 2: Feed wiring** in `musicHomeFeed`: pass `library`, and `onPlaylistMenu = { collectionMenu(it, isAlbum = false) }`.
- [ ] **Step 3: Header**: in `EnhancedMusicScreen` delete `leading = { FlowLogo(...) }` and the now-unused `FlowLogo` and `size` imports.
- [ ] **Step 4: Nightly note**: add under `## Improved` one bullet each: quick play paged artwork grid; pin playlists to quick play; music header shows only the title. Run `python3 .github/scripts/nightly_notes.py --check`. Expected: exit 0.
- [ ] **Step 5: Verify** `grep -rn "SpeedDialSection(" app/src` shows only the feed call; then commit `feat(music): paged speed dial with pins, title-only music header` and push.
