# Design — Carousel album/playlist shelves and varied artist shapes (Metrolist-style)

Date: 2026-12-19 · Branch: `feat/google-login-v3` · Status: approved

## Intent

Two visual improvements requested after the Home navigation fix:

1. **Every album and playlist shelf uses the Material 3 carousel motion when swiped** (the
   multi-browse carousel feel of Metrolist's home carousel shelves): items shift/lift, the artwork
   mask slides and clips, captions stay readable, and a hard swipe advances a few items instead of
   jumping to the end.
2. **Artist profile shapes are more varied per artist and use the same sliding carousel animation
   like Metrolist**: instead of every artist portrait wearing the same `Cookie9Sided` shape, each
   artist gets a deterministic shape from a palette of MaterialShapes polygons plus rotation steps
   (Metrolist's `artistArtworkShape(seed)`), and artists inside shelves animate with the carousel
   mask when swiped.

## Constraints (standing)

- Edit locally and push; build/verify ONLY on GitHub Actions (never run Gradle/tests locally).
- Material 3 / M3 Expressive (material3 1.5.0-rc01) and theme tokens only; no inline hex colours or
  hand-rolled controls.
- No new user-facing strings expected; if one is needed it goes in `app/src/main/res/values/strings.xml`.
- No Room schema changes; no new Gson.
- Preserve existing click/long-click/menu behaviour, focus/keyboard lift (`focusLift`), shared artwork
  cache (`sharedArtwork`), download badges, now-playing overlays, section headers/actions and
  hidden-shelf settings.
- One nightly note per PR (append to the existing `2026-12-18-feat-google-login-v3.md`).

## Current state (what the code does today)

- `MusicShelf<T>` (`ui/components/music/section/MusicShelf.kt`) is a plain `LazyRow` of cards with a
  `MusicSectionHeader`. It is the shared lane behind:
  - `MusicCollectionShelf` — every album/playlist shelf (Home Top Albums, New Releases,
    Community chart playlists, Your Playlists, artist page Singles/Albums/Artist playlists/Featured
    on, collection "Other versions").
  - `MusicArtistShelf` — artist shelves (Your Subscriptions, Top/Chart artists, Fans also like).
  - `MusicTrackCardShelf(Cards)` — card lanes of tracks/collections used by Home sections
    (Listen again, On Repeat, Recommended, etc.).
  - `YouTubeBrowseScreen` mixed shelves, `MusicSearchResults`/`ArtistPageSections` 16:9 video shelves.
- `MusicHeroLane` already uses `HorizontalMultiBrowseCarousel` for hero cards; `FeedShelfItems.PostsShelf`
  already does for community posts. There is no other carousel usage in music shelves.
- `MusicCollectionCard` (also used by `MusicVideoCard`) draws artwork with `.clip(shape)` at a fixed
  width (`thumbnailHeight * aspectRatio` or `fillMaxWidth`). It has no `CarouselItemDrawInfo` hook.
- `FlowShapes.kt` has `flowArtistShape(): Shape = MaterialShapes.Cookie9Sided.toShape()` — the same
  shape for every artist; used at 12+ portrait call sites.
- Metrolist reference (downloaded locally): `ShapeUtils.kt` `artistArtworkShape(seed)` picks one of
  9 MaterialShapes polygons + rotation step 0..7×45° from `seed.hashCode()`, fits the rotated path
  bounds into the target size (`FittedPolygonShape`), caches by polygon/rotation;
  `CarouselCaption.kt` shifts/fades captions from `maskRect`; `CarouselScroll.kt` caps fling velocity
  at 1500.dp/s; `YTItemCards.kt` uses `.maskClip(carouselArtworkShape(item))` and `carouselCaption`;
  `HomeContent.kt` `HomeCarouselShelf` is `HorizontalMultiBrowseCarousel`.

## Approaches considered

### A1 — Carousel shelves

- **A (recommended): upgrade the shared `MusicShelf` to `HorizontalMultiBrowseCarousel` and make cards
  carousel-aware.** One lane implementation; every album/playlist/artist card shelf — plus mixed and
  16:9 card shelves — gets the M3 carousel motion. Add optional `preferredItemWidth: Dp? = null`
  (defaulting to `currentGridThumbnailHeight()`; 16:9 video shelves pass the video card width).
  `itemContent` gains a `CarouselItemScope` receiver so cards receive `carouselItemDrawInfo`.
  Add shared `Modifier.carouselCaption(info)` (Metrolist port), capped `rememberGalleryFlingBehavior`
  (1500.dp/s cap wrapped around `CarouselDefaults.multiBrowseFlingBehavior(state)`), and `maskClip`
  artwork on cards inside carousels.
- **B: only `MusicCollectionShelf` carousel; other shelves stay `LazyRow`.** Smaller blast radius but
  mixed/video/community shelves with albums or playlists stay plain, and the lane code is duplicated.
- **C: full-screen pager per shelf.** Not multi-card, breaks tablet grids and existing shelf layout;
  rejected.

### A2 — Artist shapes

- **A (recommended): Metrolist-style deterministic per-artist shape.** `flowArtistShape(seed: String?)`
  selects from 9 polygons × 8 rotations by `seed.hashCode()` (falling back to `Cookie9Sided` when the
  seed is null/blank), using a small `FittedPolygonShape` that fits the rotated `MaterialShapes` path
  bounds into the composable's size and caches per polygon/rotation. All artist portrait call sites
  pass a stable seed (channel id / artist id, or the thumbnail URL when only that is in scope); artist
  shelves (A1) animate with the carousel mask. Metrolist's `ArtistScreen` uses the same
  `artistArtworkShape(item.id)` palette.
- **B: random shape per composable.** Shapes change across recomposition/scroll and an artist loses
  recognisable identity; rejected.
- **C: only swap the single fixed polygon for another fixed one.** Still identical for every artist;
  doesn't satisfy "lebih beragam".

## The design (as recommended)

1. **Shared carousel lane** in `MusicShelf.kt`:
   - `MusicShelf<T>` becomes `HorizontalMultiBrowseCarousel(state = rememberCarouselState { uniqueItems.size }, preferredItemWidth = itemWidth, itemSpacing = Dimensions.ItemSpacing, contentPadding = PaddingValues(horizontal = Dimensions.ContentPaddingHorizontal), modifier = Modifier.fillMaxWidth().padding(bottom = Dimensions.ContentPaddingVertical), flingBehavior = cappedFling) { index -> itemContent(uniqueItems[index]) }`.
   - `itemContent: @Composable CarouselItemScope.(T) -> Unit` (existing lambdas with one parameter stay
     source-compatible; callers that want the mask read `carouselItemDrawInfo`).
   - Hallmark requirements: M3 multi-browse carousel motion (items scale/mask on swipe, snap to item),
     capped fling (Metrolist's `GalleryMaxFlingVelocity = 1500.dp` converted with density) so hard
     swipes advance a few items not to the end, `rememberCarouselState` keyed by item count.
   - `MusicHeroLane` unchanged (already carousel).
2. **Card integration**:
   - `MusicCollectionCard` gains `carouselItemDrawInfo: CarouselItemDrawInfo? = null`. When non-null:
     the card fills the carousel item width (like `fillMaxWidth`), the artwork uses
     `Modifier.maskClip(shape)` instead of `.clip(shape)` so the mask slides with the carousel, and the
     caption `Column` applies the shared `carouselCaption(info)` (shift to `maskRect.left`, min width
     half the item, alpha fade as the item leaves). `MusicVideoCard` forwards the parameter, and when
     non-null uses `fillMaxWidth = true` inside the carousel.
   - Existing non-carousel callers (grids, `fillMaxWidth` grids, etc.) keep `.clip(shape)` and layout.
   - Callers updated to pass `carouselItemDrawInfo` in carousel content:
     `MusicTrackCardShelf(Cards)`, `MusicCollectionShelf`, `MusicArtistShelf` (each passes
     `carouselItemDrawInfo` to its `MusicCollectionCard`), `YouTubeBrowseScreen`'s mixed shelf
     (passes drawInfo + artist shape seed per item), `ArtistPageSections`/`MusicSearchResults` video
     shelves (pass `carouselItemDrawInfo` + video preferred width).
   - `CommunityPlaylistsSection` (plain LazyRow playlist shelf, "From the community") is folded onto
     the shared carousel lane/card treatment if its `CommunityPlaylistCard` can accept drawInfo;
     otherwise its playlist row is converted to the same carousel with a card-drawInfo parameter
     (kept consistent so every playlist shelf swipes the same way).
   - `MusicTrackShelf` (Quick Picks / Charts grouped rows) and vertical grids (Playlists tab, Library
     grids, search grid) are not horizontal card shelves; they stay as they are.
3. **Artist shape variation** in `FlowShapes.kt` (new `ArtistShape.kt` or same file):
   - Polygon palette: `Sunny, Cookie4Sided, Cookie6Sided, Cookie7Sided, Cookie9Sided, Cookie12Sided,
     Clover8Leaf, Puffy, Bun`; rotation steps 0..7 × 45°.
   - `@Composable fun flowArtistShape(seed: String? = null): Shape` — null/blank → existing
     `Cookie9Sided.toShape()`; otherwise hash seed, pick polygon and rotation, build/cache a fitted
     shape (`Path` from `MaterialShapes` `toPath(startAngle = rotationStep * 45)` copied into a
     private path, fitted to the layout bounds inside `createOutline` so rotated polygons never clip
     or cover captions). Uses only Compose/MaterialShapes APIs — no new dependencies.
   - Call sites pass a stable seed: `MusicArtistShelf` adds `seed: (T) -> String` (call sites pass
     channel id), `MusicTrackCardShelf` artist tracks use `track.videoId`, `YouTubeBrowseScreen`
     artists use `item.id`, `MusicCollectionRow` uses the artist/channel id, `TopResultCard`/
     `RecognitionResultCard`/`ArtistItemsScreen`/`RecapListCards`/`SubscriptionAvatars`/
     `MediaChannelSubscribeRow`/`MediaArtistToggleRow`/`TasteComponents` use the artist/channel id in
     scope, `MusicSeedThumbnail` gains a seed (thumbnail URL or name) where no id is available.
   - In artist shelves the artwork mask animates through `Modifier.maskClip(flowArtistShape(seed))`
     inside the carousel item, so the varied shapes participate in the slide animation like
     Metrolist's artist carousel items.
4. **Tests** (pure, no Android UI tests):
   - Add unit tests for the shape selection/fitting helper (e.g. same seed → same polygon/rotation;
     different seeds across the palette produce varied shapes; fitted outline fills target bounds)
     and for `carouselCaptionLayout` (left/width clamp and alpha curve). If the existing test setup
     cannot compile Shape/Outline on JVM without Android, keep the selection function pure
     (`artistShapeSelection(seed)` returning polygon index + rotation step) and test that.
   - No local Gradle/tests; verification is `git diff --check`, nightly notes check, and GitHub CI.

## Files expected

- `ui/components/music/section/MusicShelf.kt` (carousel lane, fling cap)
- `ui/components/shared/FlowShapes.kt` (+ new artist shape helper/port)
- `ui/components/shared/CarouselCaption.kt` (new shared caption modifier, Metrolist port)
- `ui/components/music/item/MusicCollectionCard.kt`, `MusicVideoCard.kt`
- `ui/components/music/section/MusicHomeSections.kt`, `MusicHomeFeedShelves.kt`, `MusicHomeLibraryShelves.kt` (call-site drawInfo/seed)
- `ui/screens/music/YouTubeBrowseScreen.kt`, `MusicSearchResults.kt`, `ArtistPageSections.kt`, `ArtistPage.kt`
- `ui/components/music/section/CommunityPlaylistsSection.kt` (if folded onto carousel)
- `ui/components/music/item/MusicCollectionRow.kt`, `ui/components/music/card/TopResultCard.kt`, `ui/screens/recognition/RecognitionResultCard.kt`, `ui/screens/music/ArtistItemsScreen.kt`, `ui/screens/recap/RecapListCards.kt`, `ui/components/music/...` for avatar/rows (artist shape seeds)
- `.github/nightly-notes/2026-12-18-feat-google-login-v3.md`
- `docs/superpowers/plans/2026-12-19-music-carousel-artist-shapes.md` (after this design is approved)

## Non-goals / anti-goals

- No redesign of `ArtistHero` banner or artist page header layout.
- No changes to Quick Picks/Charts row grids, Moods grid, track list rows or vertical grids.
- No new carousel dependency: only existing Material3 carousel APIs (already used by
  `MusicHeroLane` and `PostsShelf`).
- No settings/preferences changes; no new strings; no database or parser changes.
- No shape animation beyond the slide/mask/caption motion provided by the carousel.
