package io.github.aedev.flow.ui.screens.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aedev.flow.data.model.Video
import io.github.aedev.flow.ui.components.shared.CommentSortFilter
import io.github.aedev.flow.ui.components.shared.FlowCommentsBottomSheet
import io.github.aedev.flow.ui.components.shared.applyVideoCommentFilters
import io.github.aedev.flow.ui.components.shared.oldestCommentsNote
import io.github.aedev.flow.ui.components.shared.timedCommentOrders
import io.github.aedev.flow.ui.components.shared.videoCommentSortFor

@Composable
internal fun HomeCommentsSheet(
    video: Video,
    viewModel: HomeCommentsViewModel,
    onDismiss: () -> Unit,
    onAuthorClick: (String) -> Unit,
) {
    val comments by viewModel.commentsState.collectAsStateWithLifecycle()
    val isLoadingComments by viewModel.isLoadingComments.collectAsStateWithLifecycle()
    val commentSortOptions by viewModel.commentSortOptions.collectAsStateWithLifecycle()
    val isLoadingMoreComments by viewModel.isLoadingMoreComments.collectAsStateWithLifecycle()
    val hasMoreComments by viewModel.hasMoreComments.collectAsStateWithLifecycle()
    val commentTotalText by viewModel.commentTotalText.collectAsStateWithLifecycle()
    val commentsDisabled by viewModel.commentsDisabled.collectAsStateWithLifecycle()
    val isPostingComment by viewModel.isPostingComment.collectAsStateWithLifecycle()
    val commentError by viewModel.commentError.collectAsStateWithLifecycle()
    val oldestCommentsCapped by viewModel.oldestCommentsCapped.collectAsStateWithLifecycle()
    var commentSortFilter by remember(video.id) { mutableStateOf(CommentSortFilter.TOP) }

    LaunchedEffect(video.id) { viewModel.loadComments(video.id) }

    val visibleComments = remember(comments, commentSortFilter) { applyVideoCommentFilters(comments, commentSortFilter) }

    FlowCommentsBottomSheet(
        comments = visibleComments,
        isLoading = isLoadingComments,
        selectedFilter = commentSortFilter,
        sortOptions = commentSortOptions,
        sortNote = oldestCommentsNote(commentSortFilter, oldestCommentsCapped, comments.size),
        totalText = commentTotalText,
        artworkUrl = video.thumbnailUrl,
        showTimed = true,
        onFilterChanged = { filter ->
            commentSortFilter = filter
            if (filter == CommentSortFilter.TIMED) {
                viewModel.selectTimedComments(video.id, timedCommentOrders(commentSortOptions))
            } else {
                videoCommentSortFor(commentSortOptions, filter)?.let { sort ->
                    if (filter == CommentSortFilter.OLDEST) {
                        viewModel.selectOldestComments(video.id, sort)
                    } else {
                        viewModel.selectCommentSort(video.id, sort)
                    }
                }
            }
        },
        isLoadingMore = isLoadingMoreComments,
        hasMore = hasMoreComments,
        onLoadMore = { viewModel.loadMoreComments(video.id) },
        onLoadReplies = { comment -> viewModel.loadCommentReplies(video.id, comment) },
        onLoadMoreReplies = { comment -> viewModel.loadMoreCommentReplies(video.id, comment) },
        onAuthorClick = { authorChannelRef ->
            onDismiss()
            onAuthorClick(authorChannelRef)
        },
        dismissOnOutsideTap = true,
        onDismiss = onDismiss,
        isDisabled = commentsDisabled,
        isPosting = isPostingComment,
        postError = commentError,
        onPostComment = { text -> viewModel.postComment(video.id, text) },
        onClearCommentError = viewModel::clearCommentError,
    )
}
