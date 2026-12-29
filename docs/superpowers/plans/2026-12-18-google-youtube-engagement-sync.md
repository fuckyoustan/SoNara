# Google YouTube Engagement Sync Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Let signed-in SoNara users publish video comments, mirror subscription changes to the same YouTube account, and send/import watch history through the existing authenticated InnerTube session.

**Architecture:** Keep local Room/DataStore state as the immediate UI source of truth, then perform authenticated YouTube mutations through `YouTube` and `InnerTube`. Reuse the existing `GoogleAccountManager` cookie session and `GoogleLibrarySync` account feed imports; add only the smallest new state needed to expose remote mutation status and avoid duplicate playback submissions.

**Tech Stack:** Kotlin, Jetpack Compose Material 3, Hilt, kotlinx.serialization, Kotlin coroutines/Flow, existing InnerTube client, Room-backed `ViewHistory`, GitHub Actions.

**Spec:** Approved design in the conversation: full InnerTube approach for comments, bidirectional subscription synchronization, and watch-history synchronization using the Google account session.

## Global Constraints

- Edit the local repository and push the completed work to `feat/google-login-v3`.
- Do not run Gradle builds or tests locally; use GitHub Actions for build verification.
- Use flavor-prefixed Gradle tasks in CI, never bare Android tasks.
- Do not change the Room schema.
- Do not add Gson; use kotlinx.serialization for new persisted payloads.
- New user-facing strings belong in `app/src/main/res/values/strings.xml`.
- Preserve signed-out browsing, local subscriptions, local history, and existing comment pagination/reply behavior.
- Use Material 3 for new or changed Compose UI.

## Review Focus

- Signed-out users can still read comments and use local features, while posting and remote mutations require the active Google session. Verify with the UI state and request guards in Tasks 1–3.
- A failed remote subscribe/unsubscribe must not lose the local action and must be retryable on the next account sync. Verify pending-operation persistence and replay in Task 2.
- Imported YouTube history must not overwrite a local playback position or duplicate a video row. Verify the merge policy in Task 3.
- Playback tracking must not issue a request on every progress update or for local files. Verify the one-shot gate and eligibility checks in Task 3.
- A rejected or empty comment must leave the composer usable and must not report success; a successful post must refresh the current page. Verify validation and state transitions in Task 1.

---

### Task 1: Add authenticated comment posting

**Files:**
- Create: `app/src/main/java/io/github/aedev/flow/innertube/models/body/CreateCommentBody.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/innertube/InnerTube.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/innertube/YouTube.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/innertube/pages/VideoCommentsPage.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/data/comments/CommentsSource.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/data/comments/CommentsPager.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/data/repository/YouTubeRepository.kt`
- Create: `app/src/main/java/io/github/aedev/flow/ui/components/shared/CommentComposer.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/components/videoplayer/sheet/PlayerCommentsPanel.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/screens/player/dialogs/PlayerSheetHosts.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/data/shorts/ShortsCommentsSource.kt`
- Test: `app/src/test/java/io/github/aedev/flow/innertube/pages/VideoCommentsPageTest.kt`
- Test: `app/src/test/java/io/github/aedev/flow/data/shorts/ShortsCommentsSourceTest.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/screens/player/VideoPlayerViewModel.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/screens/shorts/ShortsViewModel.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/components/shared/FlowCommentsBottomSheet.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/screens/player/state/PlayerCommentsUiState.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/screens/player/dialogs/PlayerBottomSheetsContainer.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/screens/player/dialogs/PlayerSheetHosts.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/screens/shorts/ShortsScreen.kt`
- Modify: `app/src/main/res/values/strings.xml`

**Interfaces:**
- Consumes: `YouTube.useLoginForBrowse`, the existing `currentMusicClient()`/`ytClient(..., setLogin = true)` request pattern, and each comments pager's current video ID.
- Produces: `InnerTube.createComment(client: YouTubeClient, createCommentParams: String, commentText: String)`, `YouTube.postComment(videoId: String, text: String): Result<Unit>`, and view-model operations that expose posting/loading/error state to both video and Shorts comment sheets. The comment parameter is extracted from the authenticated watch page's `commentSimpleboxRenderer` composer endpoint.

- [ ] **Step 1: Verify the current InnerTube mutation contract before coding.** Confirm the endpoint, required context fields, and `createCommentParams` exposed by the current YouTube comment composer; encode that contract in `CreateCommentBody` with kotlinx.serialization and fail safely when the account session is absent.
- [ ] **Step 2: Add the authenticated InnerTube and YouTube wrappers.** Post the verified body to the comment creation endpoint with `setLogin = true`; return a `Result` that preserves a useful server error and reject blank text at the public wrapper.
- [ ] **Step 3: Add posting state and refresh behavior to the comments pager/view models.** Expose `isPostingComment` and a one-shot error message, serialize submissions per video, clear the composer only after success, and reload the first page after a successful mutation.
- [ ] **Step 4: Add the Material 3 composer to `FlowCommentsBottomSheet`.** Add a text field, send action, disabled/loading state, and login-required/error copy without changing the existing sort, pagination, replies, timed comments, or community-post read surface.
- [ ] **Step 5: Thread the callbacks and state through player and Shorts hosts.** The player and Shorts paths must pass the active video ID, posting state, error, and submit callback; community post comments must continue using the sheet without exposing video-comment posting.
- [ ] **Step 6: Add the required default-locale strings.** Include composer label, send action, sign-in prompt, empty-input validation, and posting failure copy in `values/strings.xml`.
- [ ] **Step 7: Review the comment diff and rely on GitHub CI for compilation.** Do not run local Gradle or test commands under the standing build constraint.

### Task 2: Mirror subscription changes and retry failures

**Files:**
- Create: `app/src/main/java/io/github/aedev/flow/data/account/GooglePendingEngagementStore.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/data/engagement/VideoEngagementUseCase.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/data/account/GoogleLibrarySync.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/innertube/YouTube.kt`

**Interfaces:**
- Consumes: `SubscriptionRepository`, `YouTube.subscribeChannel(channelId, subscribe)`, `YouTube.useLoginForBrowse`, and the account sync mutex.
- Produces: a profile-scoped pending subscription operation store and a sync step that retries pending operations before merging account subscriptions into local state.

- [ ] **Step 1: Define the pending operation model and serialized store.** Store the channel ID, channel metadata, desired subscribed state, and last attempt time in profile-scoped DataStore using kotlinx.serialization; coalesce newer operations for the same channel.
- [ ] **Step 2: Update `VideoEngagementUseCase.applySubscription`.** Always write the local repository and call `onApplied` immediately; when signed in, attempt the corresponding authenticated YouTube mutation, remove the pending entry on success, and save/update the pending entry on failure.
- [ ] **Step 3: Add retry-and-merge behavior to `GoogleLibrarySync`.** Retry pending operations while a signed-in session exists, then fetch `FEchannels` and add missing remote subscriptions locally as today. Never delete a local subscription solely because an account page is incomplete or a remote retry failed.
- [ ] **Step 4: Keep sign-out and signed-out actions local-only.** Ensure the remote call and retry store are bypassed when `YouTube.useLoginForBrowse` is false, without changing existing local subscription behavior.
- [ ] **Step 5: Review the mutation and merge paths and rely on GitHub CI.** Confirm no Room schema or unrelated engagement behavior changed; do not run local builds or tests.

### Task 3: Synchronize watch history through playback tracking

**Files:**
- Create: `app/src/main/java/io/github/aedev/flow/data/account/YouTubeWatchHistorySync.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/innertube/YouTube.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/screens/player/PlayerCollaborators.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/ui/screens/player/PlaybackSessionApplier.kt`
- Test: `app/src/test/java/io/github/aedev/flow/ui/screens/player/PlaybackSessionApplierTest.kt`
- Test: `app/src/test/java/io/github/aedev/flow/ui/screens/player/PlaybackClickLearningTest.kt`
- Modify: `app/src/main/java/io/github/aedev/flow/data/account/GoogleLibrarySync.kt`

**Interfaces:**
- Consumes: `PlayerResponse.playbackTracking`, the existing `YouTube.registerPlayback(...)`, player load/session lifecycle, `ViewHistory`, and `FEhistory` import behavior.
- Produces: a one-shot authenticated playback submission gate for eligible online videos plus the existing account-to-local history merge with preserved local progress.

- [ ] **Step 1: Define playback submission eligibility and deduplication.** Accept only an online YouTube video with a nonblank playback tracking URL and an active login; deduplicate by video ID and player/load session so a single play does not submit repeatedly.
- [ ] **Step 2: Connect the gate to the resolved player session.** Submit through `YouTube.registerPlayback` at playback start or the first meaningful playback threshold, dispatch off the UI thread, and keep local `ViewHistory` writes independent if the network request fails.
- [ ] **Step 3: Handle session transitions and completion.** Clear the deduplication key when a new video/session begins, avoid local media and Shorts paths that have no compatible tracking data, and retain cancellation-safe coroutine behavior.
- [ ] **Step 4: Preserve and document the account-to-local merge policy.** Keep `FEhistory` import deduplicated by video ID and insert-only so existing local positions and metadata remain intact; ensure the combined sync still reports history work and continues when another sync step fails.
- [ ] **Step 5: Review history call sites and rely on GitHub CI.** Check that no high-frequency playback callback gained network work and do not run local builds or tests.

### Task 4: Integrate, verify, and push

**Files:**
- Modify: `.github/nightly-notes/2026-12-18-feat-google-login-v3.md`
- Generated/changed files from Tasks 1–3

- [ ] **Step 1: Inspect the complete diff and repository status.** Confirm only the requested feature, required resources, and nightly note are changed; preserve unrelated user work.
- [ ] **Step 2: Run repository-prescribed non-build checks only if they are available without Gradle.** Use formatting/static checks only when already configured and compatible with the user’s no-local-build requirement; otherwise record GitHub CI as the verification source.
- [ ] **Step 3: Commit the implementation.** Use a focused message such as `feat(account): sync comments subscriptions and watch history`.
- [ ] **Step 4: Push `feat/google-login-v3` and inspect GitHub Actions.** Use the existing flavor-prefixed workflow and report the commit plus CI result; do not claim build success until GitHub reports it.

