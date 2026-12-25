package io.github.aedev.flow.ui.screens.home

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.aedev.flow.data.comments.CommentsPager
import io.github.aedev.flow.data.comments.VideoCommentsSource
import io.github.aedev.flow.data.repository.YouTubeRepository
import io.github.aedev.flow.ui.components.layout.LocalFlowBottomInsets
import io.github.aedev.flow.ui.components.layout.navigation.LocalMediaNavigator
import io.github.aedev.flow.ui.components.shared.CommentSortFilter
import io.github.aedev.flow.ui.components.shared.FlowCommentsBottomSheet
import io.github.aedev.flow.ui.components.shared.oldestCommentsNote
import io.github.aedev.flow.ui.components.shared.oldestFirst
import io.github.aedev.flow.ui.components.shared.videoCommentSortFor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

/** The comments of the video a Home card opened, read without starting playback. */
@HiltViewModel
class HomeCommentsViewModel
    @Inject
    constructor(
        repository: YouTubeRepository,
    ) : ViewModel() {
        private val openVideo = MutableStateFlow<String?>(null)
        val videoId: StateFlow<String?> = openVideo.asStateFlow()

        internal val pager =
            CommentsPager(
                source = VideoCommentsSource(repository),
                scope = viewModelScope,
                isCurrentVideo = { it == openVideo.value },
            )

        fun open(videoId: String) {
            openVideo.value = videoId
            pager.ensureLoaded(videoId)
        }

        fun close() {
            openVideo.value = null
            pager.clear()
        }
    }

/** The comments sheet over the feed; nothing while no card's comments are open. */
@Composable
internal fun HomeCommentsSheet(viewModel: HomeCommentsViewModel = hiltViewModel()) {
    val videoId = viewModel.videoId.collectAsStateWithLifecycle().value ?: return
    val pager = viewModel.pager
    val comments by pager.comments.collectAsStateWithLifecycle()
    val isLoading by pager.isLoading.collectAsStateWithLifecycle()
    val isLoadingMore by pager.isLoadingMore.collectAsStateWithLifecycle()
    val hasMore by pager.hasMore.collectAsStateWithLifecycle()
    val sortOptions by pager.sortOptions.collectAsStateWithLifecycle()
    val totalText by pager.totalText.collectAsStateWithLifecycle()
    val isDisabled by pager.isDisabled.collectAsStateWithLifecycle()
    val isPosting by pager.isPostingComment.collectAsStateWithLifecycle()
    val postError by pager.commentError.collectAsStateWithLifecycle()
    val oldestCapped by pager.oldestCapped.collectAsStateWithLifecycle()
    var sort by rememberSaveable(videoId) { mutableStateOf(CommentSortFilter.TOP) }
    val visible = remember(comments, sort) { if (sort == CommentSortFilter.OLDEST) oldestFirst(comments) else comments }
    val navigator = LocalMediaNavigator.current
    // The sheet already pads for the gesture area; the app's bar and mini player are drawn over it.
    val chrome = LocalFlowBottomInsets.current.chromeAboveSystem

    FlowCommentsBottomSheet(
        comments = visible,
        isLoading = isLoading,
        onDismiss = viewModel::close,
        selectedFilter = sort,
        sortOptions = sortOptions,
        sortNote = oldestCommentsNote(sort, oldestCapped, comments.size),
        totalText = totalText,
        onFilterChanged = { filter ->
            videoCommentSortFor(sortOptions, filter)?.let { order ->
                sort = filter
                if (filter == CommentSortFilter.OLDEST) pager.selectOldest(videoId, order) else pager.selectSort(videoId, order)
            }
        },
        isLoadingMore = isLoadingMore,
        hasMore = hasMore,
        onLoadMore = { pager.loadMore(videoId) },
        onLoadReplies = { pager.loadReplies(videoId, it) },
        onLoadMoreReplies = { pager.loadMoreReplies(videoId, it) },
        onAuthorClick = { channel ->
            viewModel.close()
            navigator.openChannel(channel)
        },
        dismissOnOutsideTap = true,
        isDisabled = isDisabled,
        isPosting = isPosting,
        postError = postError,
        onPostComment = { pager.postComment(videoId, it) },
        onClearCommentError = pager::clearCommentError,
        modifier =
            Modifier
                .padding(bottom = chrome)
                .consumeWindowInsets(PaddingValues(bottom = chrome)),
    )
}
