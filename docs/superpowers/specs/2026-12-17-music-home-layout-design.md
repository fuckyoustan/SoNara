# Music tab layout: follow YouTube Music / Metrolist

## Intent
The user wants the music tab to look and feel like a real music app (YouTube Music original or
Metrolist) instead of the Flow layout. Today the page order is shuffled every session and the
server shelves of the signed-in YouTube Music home are rendered as one block, so the page does not
read like YTM. A fixed, recognisable order is the goal. This is the first step of a wider UI
overhaul; other tabs come later.

## Goals
- Fixed section order, no per-session shuffle (`sectionOrder` / `sessionSeed` removed from the music home).
- Order from the top: top bar (SoNara mark, search, account avatar), mood chips, speed dial grid,
  "Listen again", then the YouTube Music server shelves in the order the server returned them,
  with SoNara personal shelves (library, on repeat, rediscover, deep cuts, artists for you,
  similar to) inserted between server shelves, then the remaining dedicated shelves
  (charts, moods and genres, new releases, and so on).
- Each server shelf picks its layout from its content, as Metrolist does: albums, playlists and
  artists as a grid or round-artist row, songs as a list or paged song columns, videos as video cards.
- One floating action button: recognize music (already present).

## Non-goals
- No change to recommendations, playback, the Library tab, other tabs, or the data layer beyond
  exposing what the layout needs.
- No Metrolist shuffle FAB, no Wrapped card.
- No new colours, gradients, blur or hex literals; Material 3 tokens only (AGENTS.md).

## Anti-goals
- A page that looks like YTM but loses the account-based recommendations or the shelf-hiding settings
  (`MusicHomeShelf` / `shown(...)` must keep working).
- Any per-frame or extra network work (AGENTS.md performance rules): no new fetches, same
  `sharedMusicViewModel()`.

## Constraints
- Reuse what exists: `MusicHomeFeed.kt`, `MusicHomeFeedShelves.kt` (`dynamicHome`),
  `SpeedDialSection.kt`, `MusicTrackCardShelf`, `FlowTopBar`. Root tabs already get the account
  avatar from `FlowGlobalActions`.
- Strings only in `values/strings.xml` (default locale), new files placed per AGENTS.md package map,
  ktlint clean, files under the size budgets.
- Nothing can be compiled locally; verification is by the user's CI build and device.

## Approaches considered
1. Rework the existing feed in place: drop the shuffle, reorder, add per-shelf layout. Smallest
   risk, keeps all shelf settings and data flow. Chosen.
2. Rewrite the music home as a new screen driven only by the raw YTM home page. Closest to YTM, but
   drops the personal shelves and the hidden-shelf settings. Rejected.
3. Keep layout, only reorder shelves. Does not change how shelves look. Rejected.

The user approved approach 1 and this design in chat on 2026-12-17.

## Left to the builder
- Exact slots where personal shelves interleave between server shelves.
- How shelf item types map to layouts, based on what `MusicSection` already carries.
- Whether the top bar uses the Home logo-leading pattern or a plain title.
- Speed dial grid columns and count.
