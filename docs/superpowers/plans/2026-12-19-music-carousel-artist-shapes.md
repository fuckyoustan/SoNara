# Music Carousel Shelves & Varied Artist Shapes Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make every horizontal album/playlist/artist/video card shelf animate as a Material 3 multi-browse carousel when swiped, including sliding artwork masks and captions, and give artist portraits deterministic, varied Material 3 Expressive polygon shapes (Metrolist-style) instead of one fixed shape.

**Architecture:** Build on the existing shared `MusicShelf` and `MusicCollectionCard`/`MusicVideoCard` components: port two small pure helpers (caption layout and restrained fling), switch `MusicShelf` from `LazyRow` to `HorizontalMultiBrowseCarousel` so all its callers inherit carousel motion, and have cards opt into carousel masking/caption placement through an optional `CarouselItemDrawInfo`. Replace the single-shape `flowArtistShape()` with a deterministic hash over nine `MaterialShapes` polygons and eight rotations, applied at every existing artist-portrait call site with a stable seed. No new dependencies, preferences, strings, database changes, or network parsing.

**Tech Stack:** Kotlin, Jetpack Compose (compose BOM `compose-bom-alpha` `2026.11.00`: Compose 1.13.0-rc01, Material3 1.5.0-rc01), Material 3 Expressive `CarouselItemDrawInfo`/`maskClip`/`MaterialShapes`/`RoundedPolygon.toPath`, GitHub Actions.

**Spec:** `docs/superpowers/specs/2026-12-19-music-carousel-artist-shapes-design.md`

**Execution status:** Implemented locally on `feat/google-login-v3`. Final API passes the carousel item's `CarouselItemScope` into `MusicCollectionCard`/`MusicVideoCard` because `maskClip` is a `CarouselItemScope` member; `CommunityPlaylistsSection` applies `maskClip` directly in its carousel item lambda. Render-phase review corrections included. Non-Gradle checks (`git diff --check`, `python .github/scripts/nightly_notes.py --check`) passed. GitHub Actions does not run on feature-branch pushes (triggers are `main` push, PR to `main`, `v*` tags, or `workflow_dispatch`), so build and unit tests have not run yet; verify through CI before merging.

## Global Constraints

- Edit locally and push to `feat/google-login-v3`; run builds/tests ONLY on GitHub Actions. Never run Gradle or tests locally.
- Use Material 3 / M3 Expressive components and theme tokens only; no inline hex colors, gradients, or hand-rolled controls.
- New user-facing strings belong in `app/src/main/res/values/strings.xml` (default locale only); this change expects none.
- Do not change the Room schema; do not add Gson or any new dependency.
- Preserve existing click, long-click, menu, `focusLift`, `sharedArtwork`, download badge, now-playing overlay, headers, actions, and hidden-shelf settings.
- One nightly note per PR: append to the existing `.github/nightly-notes/2026-12-18-feat-google-login-v3.md`; valid sections are `New`, `Improved`, `Fixed`.
- Do not change Quick Picks/Charts grids, mood grids, vertical track lists, or `ArtistHero`.

## Review Focus

- **Carousel lambda receiver:** `MusicShelf`'s `itemContent` is now `@Composable CarouselItemScope.(T) -> Unit`. Every direct caller must forward `carouselItemDrawInfo` to its card, and video shelves must pass `preferredItemWidth = MusicVideoCardWidth`; a missed caller produces fixed-width cards without mask/caption animation.
- **Caption layout at mask edges:** captions slide with `maskRect.left`, keep at least half the item width, and fade alpha to 0 as less than half the item is visible; masks outside item bounds and `itemWidth <= 0` must not crash or overflow.
- **Empty/single/duplicate shelves:** `uniqueItems` is still de-duplicated and empty lists return early before creating carousel state; a single item still renders at the preferred item width; duplicate keys never collide.
- **Shape seed stability and fallback:** the same seed always selects the same polygon and rotation, different artist ids vary across the palette, `Int.MIN_VALUE` hashes are handled by `and Int.MAX_VALUE`, and null/blank seeds fall back to the previous `Cookie9Sided` shape.
- **Non-carousel cards unchanged:** when `carouselItemDrawInfo == null`, cards keep their existing width rules and `.clip(shape)` artwork behavior; in a carousel they fill the item width and use `.maskClip(shape)`. `CommunityPlaylistCard` fills its carousel item without breaking its previous card width outside carousels.

---

### Task 1: Shared carousel caption and fling helpers

**Files:**
- Create: `app/src/main/java/io/github/aedev/flow/ui/components/shared/CarouselCaption.kt`
- Create: `app/src/main/java/io/github/aedev/flow/ui/components/shared/CarouselFling.kt`
- Test: `app/src/test/java/io/github/aedev/flow/ui/components/shared/CarouselCaptionTest.kt`

**Interfaces:**
- Consumes: `androidx.compose.material3.carousel.CarouselItemDrawInfo` (`maskRect`), `androidx.compose.foundation.gestures.TargetedFlingBehavior`, `CarouselDefaults.multiBrowseFlingBehavior(state)`.
- Produces: `internal data class CarouselCaptionLayout(val left: Int, val width: Int, val alpha: Float)`; `internal fun carouselCaptionLayout(mask: Rect, itemWidth: Int): CarouselCaptionLayout`; `internal fun Modifier.carouselCaption(info: CarouselItemDrawInfo?): Modifier`; `@Composable internal fun rememberGalleryFlingBehavior(delegate: FlingBehavior = ScrollableDefaults.flingBehavior()): TargetedFlingBehavior`.

- [x] **Step 1: Write the pure caption-layout tests.** In `CarouselCaptionTest.kt` (JUnit4, package `io.github.aedev.flow.ui.components.shared`, import `androidx.compose.ui.geometry.Rect`), assert the Metrolist port contract for `carouselCaptionLayout(mask, itemWidth)`:

```kotlin
@Test
fun fullyVisibleMaskKeepsCaptionFull() {
    val layout = carouselCaptionLayout(Rect(0f, 0f, 100f, 20f), itemWidth = 100)
    assertEquals(0, layout.left)
    assertEquals(100, layout.width)
    assertEquals(1f, layout.alpha)
}

@Test
fun slidingMaskShiftsCaptionAndFadesAlpha() {
    val layout = carouselCaptionLayout(Rect(40f, 0f, 100f, 20f), itemWidth = 100)
    assertEquals(40, layout.left)
    assertEquals(60, layout.width)
    assertEquals(0.2f, layout.alpha)
}

@Test
fun mostlyHiddenMaskKeepsHalfWidthAndTransparentCaption() {
    val layout = carouselCaptionLayout(Rect(10f, 0f, 20f, 20f), itemWidth = 100)
    assertEquals(10, layout.left)
    assertEquals(50, layout.width)
    assertEquals(0f, layout.alpha)
}

@Test
fun maskOutsideItemClampsToItemAndRoundsInward() {
    assertEquals(100, carouselCaptionLayout(Rect(-20f, 0f, 200f, 20f), 100).width)
    val rounded = carouselCaptionLayout(Rect(10.2f, 0f, 59.8f, 20f), itemWidth = 100)
    assertEquals(11, rounded.left)
    assertEquals(50, rounded.width)
    assertEquals(0f, rounded.alpha)
}

@Test
fun zeroItemWidthHasZeroAlpha() {
    val layout = carouselCaptionLayout(Rect(0f, 0f, 0f, 0f), itemWidth = 0)
    assertEquals(0, layout.left)
    assertEquals(0, layout.width)
    assertEquals(0f, layout.alpha)
}
```

- [x] **Step 2: Implement `CarouselCaption.kt`.** Port Metrolist's `CarouselCaption.kt` unchanged in algorithm: `left = ceil(mask.left).toInt().coerceIn(0, itemWidth)`, `right = floor(mask.right).toInt().coerceIn(left, itemWidth)`, `visibleWidth = right - left`, `minimumWidth = itemWidth / 2`, `alpha = if (itemWidth > 0) ((visibleWidth.toFloat() / itemWidth - 0.5f) * 2f).coerceIn(0f, 1f) else 0f`, returning `CarouselCaptionLayout(left, maxOf(visibleWidth, minimumWidth), alpha)`. `Modifier.carouselCaption(info)` returns `this` when `info == null`; otherwise `layout { measurable, constraints -> val caption = carouselCaptionLayout(info.maskRect, constraints.maxWidth); val placeable = measurable.measure(constraints.copy(minWidth = caption.width, maxWidth = caption.width)); layout(constraints.maxWidth, placeable.height) { placeable.placeWithLayer(caption.left, 0) { alpha = caption.alpha } } }`. Annotate the file `@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)`; imports `androidx.compose.material3.carousel.CarouselItemDrawInfo`, `androidx.compose.ui.Modifier`, `androidx.compose.ui.geometry.Rect`, `androidx.compose.ui.layout.layout`, `kotlin.math.ceil`, `kotlin.math.floor`.
- [x] **Step 3: Implement `CarouselFling.kt`.** Port Metrolist's restrained fling: `private val GalleryMaxFlingVelocity = 1500.dp`; `private class RestrainedFlingBehavior(private val delegate: FlingBehavior, private val maxVelocity: Float) : TargetedFlingBehavior` overriding `suspend fun ScrollScope.performFling(initialVelocity: Float, onRemainingDistanceUpdated: (Float) -> Unit): Float` to clamp `initialVelocity.coerceIn(-maxVelocity, maxVelocity)` and delegate `with(delegate) { performFling(velocity, onRemainingDistanceUpdated) }` for `TargetedFlingBehavior` delegates, else `with(delegate) { performFling(velocity) }`; `@Composable internal fun rememberGalleryFlingBehavior(delegate: FlingBehavior = ScrollableDefaults.flingBehavior()): TargetedFlingBehavior` converting `1500.dp.toPx()` via `LocalDensity.current` and returning `remember(delegate, maxVelocity) { RestrainedFlingBehavior(delegate, maxVelocity) }`. Skip desktop mouse-wheel/`isDesktop` code.
- [x] **Step 4: Verification (CI only).** Do not run Gradle or tests locally. The unit tests are compiled and run by GitHub Actions for the pushed commit. Review imports/opt-ins by reading the files.

---

### Task 2: Deterministic varied artist shapes

**Files:**
- Modify: `app/src/main/java/io/github/aedev/flow/ui/components/shared/FlowShapes.kt`
- Test: `app/src/test/java/io/github/aedev/flow/ui/components/shared/ArtistShapeChoiceTest.kt`

**Interfaces:**
- Consumes: `MaterialShapes` polygons, `RoundedPolygon.toPath(startAngle)`, `Path`, `Shape`, `Outline`.
- Produces: `internal data class ArtistShapeChoice(val polygonIndex: Int, val rotationStep: Int)`; `internal fun artistShapeChoice(seed: String?): ArtistShapeChoice?`; `@Composable fun flowArtistShape(seed: String? = null): Shape`; existing `@Composable fun flowActionShape(): Shape` unchanged.

- [x] **Step 1: Write pure selection tests.** In `ArtistShapeChoiceTest.kt` assert:
  - `artistShapeChoice(null)`, `artistShapeChoice("")`, and `artistShapeChoice("   ")` are all `null`.
  - `artistShapeChoice("UC1234567890")` equals `artistShapeChoice("UC1234567890")`; its `polygonIndex` is in `0..8` and `rotationStep` in `0..7`.
  - For seeds `listOf("UC_alpha", "UC_beta", "UC_gamma", "UC_delta", "UC_epsilon", "UC_zeta", "UC_eta", "UC_theta", "UC_iota", "UC_kappa", "UC_lambda", "UC_mu")`, mapped choices contain more than one distinct `polygonIndex` and more than one distinct `rotationStep`.
  - `artistShapeChoice("polygenelubricants")` is non-null (strings that hash to `Int.MIN_VALUE` are masked with `and Int.MAX_VALUE`).
- [x] **Step 2: Implement `FlowShapes.kt`.** Keep `flowActionShape()` exactly as `MaterialShapes.Cookie12Sided.toShape()`. Add `@OptIn(ExperimentalMaterial3ExpressiveApi::class) private val artistArtworkPolygons = listOf(MaterialShapes.Sunny, MaterialShapes.Cookie4Sided, MaterialShapes.Cookie6Sided, MaterialShapes.Cookie7Sided, MaterialShapes.Cookie9Sided, MaterialShapes.Cookie12Sided, MaterialShapes.Clover8Leaf, MaterialShapes.Puffy, MaterialShapes.Bun)`, `ARTIST_SHAPE_POLYGON_COUNT = 9`, `ARTIST_SHAPE_ROTATION_STEPS = 8`, and a cache `private val artistShapeCache = arrayOfNulls<Shape>(72)` (initialized lazily/in direct object state; no `Settings` gate). `artistShapeChoice(seed)` returns `null` for null/blank; otherwise `hash = seed.hashCode() and Int.MAX_VALUE`, `ArtistShapeChoice(polygonIndex = hash % 9, rotationStep = (hash / 9) % 8)`. `flowArtistShape(seed)` returns `MaterialShapes.Cookie9Sided.toShape()` when the choice is null; otherwise looks up/creates cache entry `polygonIndex * 8 + rotationStep` using `val sourcePath = polygon.toPath(startAngle = rotationStep * 45)` and `FittedPolygonShape(Path().apply { addPath(sourcePath) }.settled())`. Port `FittedPolygonShape` and `Path.settled()` from Metrolist: scale uniformly by `minOf(size.width / sourceBounds.width, size.height / sourceBounds.height)` when both bounds and size are positive, translate the source center to `(size.width / 2, size.height / 2)`, and return `Outline.Generic(path.settled())`; otherwise return the unscaled path outline. Use `androidx.compose.material3.toPath`, `androidx.compose.ui.graphics.{Matrix, Outline, Path, Shape}`, `androidx.compose.ui.geometry.{Offset, Size}`, `androidx.compose.ui.unit.{Density, Dp, LayoutDirection}`, `androidx.graphics.shapes.RoundedPolygon`. Update the `flowArtistShape` KDoc to say each artist gets a stable varied polygon/rotation while albums/playlists keep rounded rectangles.
- [x] **Step 3: Verification (CI only).** Do not run Gradle or tests locally; the pushed commit is verified by GitHub Actions.

---

### Task 3: Multi-browse carousel shelves and card carousel rendering

**Files:**
- Modify: `app/src/main/java/io/github/aedev/flow/ui/components/music/section/MusicShelf.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/components/music/item/MusicCollectionCard.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/components/music/item/MusicVideoCard.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/components/music/section/MusicHomeSections.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/components/music/section/CommunityPlaylistsSection.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/screens/music/YouTubeBrowseScreen.kt` (browse shelf item)
- Modify: `app/src/main/java/io/github/aedev/flow/ui/screens/music/ArtistPageSections.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/screens/music/MusicSearchResults.kt`

**Interfaces:**
- Consumes: Task 1's `rememberGalleryFlingBehavior`, `Modifier.carouselCaption`, `CarouselItemDrawInfo` from `CarouselItemScope`.
- Produces: `MusicShelf<T>(..., preferredItemWidth: Dp = currentGridThumbnailHeight(), itemContent: @Composable CarouselItemScope.(T) -> Unit)`; `MusicCollectionCard(..., carouselItemDrawInfo: CarouselItemDrawInfo? = null)`; `MusicVideoCard(..., carouselItemDrawInfo: CarouselItemDrawInfo? = null)` and `internal val MusicVideoCardWidth: Dp = VideoCardHeight * MediaThumbnailDefaults.VideoAspectRatio`.

- [x] **Step 1: Switch `MusicShelf` to `HorizontalMultiBrowseCarousel`.** Add `preferredItemWidth: Dp = currentGridThumbnailHeight()` and make `itemContent` a `CarouselItemScope` receiver lambda; annotate `@OptIn(ExperimentalMaterial3Api::class)`. Keep the header and `uniqueItems`/early return. Inside the `Column`, replace `LazyRow` with `val carouselState = rememberCarouselState { uniqueItems.size }; val fling = rememberGalleryFlingBehavior(CarouselDefaults.multiBrowseFlingBehavior(carouselState)); HorizontalMultiBrowseCarousel(state = carouselState, preferredItemWidth = preferredItemWidth, itemSpacing = Dimensions.ItemSpacing, flingBehavior = fling, contentPadding = PaddingValues(horizontal = Dimensions.ContentPaddingHorizontal), modifier = Modifier.fillMaxWidth().padding(bottom = Dimensions.ContentPaddingVertical)) { index -> itemContent(uniqueItems[index]) }`. Remove the now-unused `Arrangement`/`LazyRow`/`items` imports; add `CarouselDefaults`, `currentGridThumbnailHeight`, and `rememberGalleryFlingBehavior` imports. Leave `MusicHeroLane` and `MusicTrackShelf` behavior unchanged.
- [x] **Step 2: Add carousel rendering to `MusicCollectionCard`.** Add `carouselItemDrawInfo: CarouselItemDrawInfo? = null` (plus `ExperimentalMaterial3Api` opt-in and `CarouselItemDrawInfo`/`carouselCaption` imports). Width rule: `if (fillMaxWidth || carouselItemDrawInfo != null) Modifier.fillMaxWidth() else Modifier.width(thumbnailHeight * aspectRatio)` on the outer `Column`. Inside the artwork box: image width/height uses `fillMaxWidth()` when `fillMaxWidth || carouselItemDrawInfo != null`, else `height(thumbnailHeight)`; keep `.aspectRatio(aspectRatio).sharedArtwork(artworkKey, shape)` and then use `.then(if (carouselItemDrawInfo != null) Modifier.maskClip(shape) else Modifier.clip(shape))` instead of `.clip(shape)`. Wrap the title/subtitle `Column` (or apply on the enclosing caption layout) with `.carouselCaption(carouselItemDrawInfo)` so the caption shifts/fades with the mask; preserve horizontal alignment, marquee, downloaded badge, now-playing overlay, trailing content, focus and click handling. Update the stale KDoc that mentions `CircleShape`.
- [x] **Step 3: Add `MusicVideoCard` width and forwarding.** Add `internal val MusicVideoCardWidth: Dp = VideoCardHeight * MediaThumbnailDefaults.VideoAspectRatio` beside `VideoCardHeight`, add `carouselItemDrawInfo: CarouselItemDrawInfo? = null` to `MusicVideoCard`, and forward it to `MusicCollectionCard` (keeping `fillMaxWidth`, `thumbnailHeight = VideoCardHeight`, `aspectRatio = MediaThumbnailDefaults.VideoAspectRatio`, duration badge, and all other params).
- [x] **Step 4: Propagate `carouselItemDrawInfo` in every shelf.** In `MusicHomeSections.kt`: `MusicTrackCardShelf(Cards)` passes `carouselItemDrawInfo = carouselItemDrawInfo` to `MusicCollectionCard`; `MusicCollectionShelf` passes it too; `MusicArtistShelf` passes it to `MusicCollectionCard` (keep the existing shape call for Task 4). In `YouTubeBrowseScreen.kt`: pass `carouselItemDrawInfo` to all four `MusicCollectionCard` branches (`SongItem`, `AlbumItem`, `ArtistItem`, `PlaylistItem`). In `ArtistPageSections.kt` `artistVideoShelf`: add `preferredItemWidth = MusicVideoCardWidth` to `MusicShelf` and `carouselItemDrawInfo = carouselItemDrawInfo` to `MusicVideoCard`. In `MusicSearchResults.kt`: give `SearchVideoCard` an optional `carouselItemDrawInfo: CarouselItemDrawInfo? = null` forwarding to `MusicVideoCard`, and in `SearchVideoShelf` pass `preferredItemWidth = MusicVideoCardWidth` to `MusicShelf` and `carouselItemDrawInfo = carouselItemDrawInfo` to `SearchVideoCard`.
- [x] **Step 5: Convert the community playlists row.** In `CommunityPlaylistsSection.kt`, replace the plain `LazyRow` with `HorizontalMultiBrowseCarousel`: `state = rememberCarouselState { uniquePlaylists.size }`, `preferredItemWidth = cardWidth`, `itemSpacing = Dimensions.ItemSpacing`, `contentPadding = PaddingValues(horizontal = Dimensions.ContentPaddingHorizontal)`, `flingBehavior = rememberGalleryFlingBehavior(CarouselDefaults.multiBrowseFlingBehavior(state))`, `modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)`; item `index` reads `uniquePlaylists[index]` and passes `modifier = Modifier.fillMaxWidth()` and `carouselItemDrawInfo = carouselItemDrawInfo` to `CommunityPlaylistCard`. Add `carouselItemDrawInfo: CarouselItemDrawInfo? = null` to `CommunityPlaylistCard`; when non-null apply `Modifier.fillMaxWidth().maskClip(MaterialTheme.shapes.extraLarge)` (keeping the same `Card` shape/colors and all internal rows/buttons). Annotate with `@OptIn(ExperimentalMaterial3Api::class)` and add the required imports; keep the card's original fixed-width modifier behavior when called outside a carousel.
- [x] **Step 6: Verification (CI only).** Do not run Gradle or tests locally. Read through all six direct `MusicShelf` callers to confirm each forwards `carouselItemDrawInfo` and no caller still uses the old lambda signature.

---

### Task 4: Stable artist seeds at every artist-portrait call site

**Files:**
- Modify: `app/src/main/java/io/github/aedev/flow/ui/components/music/section/MusicHomeSections.kt` (`MusicTrackCardShelf`, `MusicArtistShelf`, `MusicSeedThumbnail`)
- Modify: `app/src/main/java/io/github/aedev/flow/ui/screens/youtube/YouTubeBrowseScreen.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/components/music/section/MusicHomeLibraryShelves.kt`, `.../section/MusicHomeFeedShelves.kt`, `.../section/MusicHomeFeed.kt`, and `app/src/main/java/io/github/aedev/flow/ui/screens/music/ArtistPage.kt` for `MusicArtistShelf` / `MusicSeedThumbnail` callers
- Modify: `app/src/main/java/io/github/aedev/flow/ui/components/shared/MediaChannelSubscribeRow.kt`, `MediaArtistToggleRow.kt`, `app/src/main/java/io/github/aedev/flow/ui/screens/subscriptions/SubscriptionAvatars.kt`, `app/src/main/java/io/github/aedev/flow/ui/screens/settings/taste/TasteComponents.kt`
- Modify: `SubscriptionManagerItem.kt`, `SubscriptionGroupDialogs.kt` (callers of `subscriptionAvatarShape`)
- Modify: `DiscoverChannelsScreen.kt`, `ChannelsStep.kt` (callers of `MediaChannelSubscribeRow`)
- Modify: `FavouriteArtistsScreen.kt`, `ArtistsStep.kt` (callers of `MediaArtistToggleRow`)
- Modify: `RecognitionResultCard.kt`, `RecapListCards.kt`, `ArtistItemsScreen.kt`, `TopResultCard.kt`, `MusicCollectionRow.kt`
- Test: covered by `ArtistShapeChoiceTest` (Task 2).

**Interfaces:**
- Consumes: `flowArtistShape(seed: String? = null)` from Task 2.
- Produces: `MusicArtistShelf(..., seed: (T) -> String)`; `MusicSeedThumbnail(url: String, isArtist: Boolean, modifier: Modifier = Modifier, seed: String? = null)`; `subscriptionAvatarShape(isMusic: Boolean, seed: String? = null): Shape`; `MediaChannelSubscribeRow(..., artistSeed: String? = null)`; `MediaArtistToggleRow(..., artistSeed: String? = null)`.

- [x] **Step 1: Seed shelves.** In `MusicTrackCardShelf(Cards)` delete the precomputed `artistShape` and use `shape = if (isArtist) flowArtistShape(track.videoId) else MaterialTheme.shapes.large`. In `MusicArtistShelf` add required `seed: (T) -> String`, delete the precomputed shape, and use `shape = flowArtistShape(seed(artist))` inside the item lambda. In `MusicSeedThumbnail` add `seed: String? = null` and use `shape = if (isArtist) flowArtistShape(seed ?: url) else MaterialTheme.shapes.small`.
- [x] **Step 2: Update `MusicArtistShelf` and `MusicSeedThumbnail` callers.** Add `seed = { it.channelId }` at all five `MusicArtistShelf` call sites (subscriptions, chart artists, popular artists, artists-for-you, related artists). At the `MusicSeedThumbnail` call in `MusicHomeFeedShelves.kt`, pass `seed = section.seedId` (falling back to the URL inside the helper when null).
- [x] **Step 3: Seed portrait call sites.** Pass each item's stable id/name: `YouTubeBrowseScreen` ArtistItem uses `flowArtistShape(item.id)` (remove the outer precomputed shape); `ArtistItemsScreen` grid item uses `if (item is ArtistItem) flowArtistShape(item.id) else MaterialTheme.shapes.large` (remove the outer precomputed shape); `TopResultCard` and `MusicCollectionRow` use `if (item is ArtistItem) flowArtistShape(item.id) else ...`; `RecognitionResultCard` uses `flowArtistShape(result.artist)`; `RecapListCards` portraits use `flowArtistShape(item.name)`; `TasteComponents` `PersonaEmblem` uses `flowArtistShape(persona.name)`.
- [x] **Step 4: Seed avatar helpers and update callers.** In `SubscriptionAvatars.kt`, change `subscriptionAvatarShape` to accept `seed: String? = null` and call `flowArtistShape(seed)` for music; update its three callers to pass `channel.id`. In `MediaChannelSubscribeRow` add `artistSeed: String? = null` and call `flowArtistShape(artistSeed)` in the avatar modifier; update callers in `DiscoverChannelsScreen` (three sites) and `ChannelsStep` with the channel's id. In `MediaArtistToggleRow` add `artistSeed: String? = null` and call `flowArtistShape(artistSeed)` in `ArtworkThumbnail`; update callers in `FavouriteArtistsScreen` and `ArtistsStep` with the artist's id. If a caller model lacks an id, use its name; verify field names while editing.
- [x] **Step 5: Verification (CI only).** Do not run Gradle or tests locally. Search the source tree to confirm no artist portrait still calls parameterless `flowArtistShape()`; `flowActionShape()` callers stay unchanged.

---

### Task 5: Integrate, verify, and push

**Files:**
- Modify: `.github/nightly-notes/2026-12-18-feat-google-login-v3.md` (append `## Improved` bullets; do not create a second note)

- [x] **Step 1: Append the nightly note.** Add:

```markdown
## Improved
- Album, playlist, artist, video and community shelves now swipe with Material 3 multi-browse carousel motion, sliding masks and captions
- Artist portraits and avatars use a stable variety of Material 3 Expressive polygon shapes with sliding masks instead of one fixed shape
```

- [x] **Step 2: Run non-Gradle checks.** `git diff --check` and `python .github/scripts/nightly_notes.py --check` (expect `326 nightly notes are valid.`). Do not run Gradle or tests locally.
- [x] **Step 3: Review the full diff.** Check all direct `MusicShelf` callers forward `carouselItemDrawInfo`, `CommunityPlaylistsSection` uses the carousel with `fillMaxWidth` cards, non-carousel `MusicCollectionCard` keeps `.clip(shape)` and fixed width, `flowArtistShape` fallback works for null/blank seeds, and `flowActionShape` is untouched.
- [x] **Step 4: Commit and push.** Commit the implementation and plan/design docs with a focused message such as `feat(music): swipe album and playlist shelves as carousels with varied artist shapes`, push `feat/google-login-v3`, and confirm the remote SHA. Feature-branch pushes may not trigger the GitHub Actions workflow; report the actual CI state without claiming an unrun CI pass.
