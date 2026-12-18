# Typed pins, Metrolist fade, shelf swipe, artist shapes, mini player previous

## Intent
Pinning must work for songs, albums and playlists, anywhere their menu opens. The speed dial, shelves, artist portraits and mini player follow Metrolist.

## Why pins failed
The pin row only showed for playlists already in the library and never for albums or songs. Tiles also resolved ids against the library, so a pin on anything else could not draw.

## Design
- A pin stores kind (song, album, playlist), id, title, subtitle and thumbnail as JSON in the existing player DataStore (`speed_dial_pins`). No Room change. Old `speed_dial_pinned_playlists` ids are ignored.
- Menus for songs, albums and playlists always offer Pin or Unpin. Limit stays 8 pins.
- Tap: song plays, album and playlist open. Long press opens the item's own menu.
- Speed dial tile title sits on Metrolist's scrim (transparent to 80% black from mid-height). This is the one waived exception to the no-gradient rule.
- Music shelves use snap fling capped at 1500dp/s.
- Artist portraits pick one of nine polygons and a rotation from the artist id.
- Mini player always shows previous.

## Non-goals
Artist pins, per-shelf pagers for track grids, migrating old pins.
