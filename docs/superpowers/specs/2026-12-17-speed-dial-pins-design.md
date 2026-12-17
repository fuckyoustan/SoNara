# Speed dial in the Metrolist style, with pinned playlists

## Intent
The user wants the music home "Putar cepat" (speed dial) to look like Metrolist's: pages of large
square artwork tiles, and wants to pin playlists so they sit in the speed dial. The music header
shows only the word "MUSIC", no logo. The look stays SoNara's Material 3 Expressive, no gradients.

## Goals
- Speed dial is a horizontally paged 3x3 grid. Each tile is square artwork with the title in a flat
  solid strip at the bottom of the tile. The last cell of page one is a shuffle ("dice") tile.
  Page dots sit below. At most two pages.
- Pinned playlists take the first tiles, in pin order, then the ranked songs fill the rest.
- Pin and unpin from the playlist long-press menu (the existing collection quick actions sheet).
  Long-pressing a pinned tile opens that same menu, which then offers "Unpin".
- Tapping a playlist tile opens the playlist; tapping a song tile plays it; the dice tile plays shuffled.
- Pinnable: own playlists, saved music playlists, Liked music. At most 8 pins.
- Music header: title only, the logo added earlier is removed.

## Non-goals
- No Room schema change (AGENTS.md). Pins live in the existing player preferences DataStore.
- No gradient, blur or translucent panel. No hex colours: theme tokens only.
- No change to how the ranked songs are chosen, nor to other music shelves.

## Constraints
- Reuse `SpeedDialSection`, `MusicHomeLibrary`, `MusicHomeLibraryViewModel`,
  `MusicCollectionQuickActionsSheet` / `MusicCollectionActionsViewModel`, `PlayerPreferences`.
- Strings only in `values/strings.xml`. ktlint clean. Nothing compiles locally: CI is the check.
- The speed dial item keeps the key `speed_dial` and the `shown(MusicHomeShelf.SPEED_DIAL)` gate.

## Approaches considered
1. Pins as ids in the existing preferences DataStore, tile data resolved from the library. Chosen:
   no schema change, small, survives renames.
2. A Room table like Metrolist's `speed_dial`. Rejected: schema change is forbidden without instruction.
3. A pinned flag column on `playlists`. Rejected for the same reason.

The user approved this design in chat on 2026-12-17, adding: header title only, M3E look, no gradient.

## Left to the builder
- Exact icons (pin, dice) that exist in the project's icon set; shuffle icon is the fallback.
- Page dots built from primitives unless a Material 3 page indicator exists in the resolved artifact.
- Whether the pin row shows for non-library playlists (rule: only playlists in the library).
