package io.github.aedev.flow.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.aedev.flow.data.comments.CommentsPager
import io.github.aedev.flow.data.comments.VideoCommentsSource
import io.github.aedev.flow.data.model.Comment
import io.github.aedev.flow.data.repository.YouTubeRepository
import io.github.aedev.flow.innertube.pages.VideoCommentSort
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class HomeCommentsViewModel
    @Inject
    constructor(
        repository: YouTubeRepository,
    ) : ViewModel() {
        private val comments =
            CommentsPager(
                source = VideoCommentsSource(repository),
                scope = viewModelScope,
                fetchTimeoutMs = COMMENTS_FETCH_TIMEOUT_MS,
            )

        val commentsState: StateFlow<List<Comment>> = comments.comments
        val isLoadingComments: StateFlow<Boolean> = comments.isLoading
        val commentSortOptions: StateFlow<List<VideoCommentSort>> = comments.sortOptions
        val isLoadingMoreComments: StateFlow<Boolean> = comments.isLoadingMore
        val hasMoreComments: StateFlow<Boolean> = comments.hasMore
        val commentTotalText: StateFlow<String?> = comments.totalText
        val commentsDisabled: StateFlow<Boolean> = comments.isDisabled
        val isPostingComment: StateFlow<Boolean> = comments.isPostingComment
        val commentError = comments.commentError
        val oldestCommentsCapped: StateFlow<Boolean> = comments.oldestCapped

        fun loadComments(videoId: String) = comments.ensureLoaded(videoId)

        fun selectCommentSort(
            videoId: String,
            sort: VideoCommentSort,
        ) = comments.selectSort(videoId, sort)

        fun selectOldestComments(
            videoId: String,
            newest: VideoCommentSort,
        ) = comments.selectOldest(videoId, newest)

        fun selectTimedComments(
            videoId: String,
            orders: List<VideoCommentSort>,
        ) = comments.selectTimed(videoId, orders)

        fun loadMoreComments(videoId: String) = comments.loadMore(videoId)

        fun postComment(
            videoId: String,
            text: String,
        ) = comments.postComment(videoId, text)

        fun clearCommentError() = comments.clearCommentError()

        fun loadCommentReplies(
            videoId: String,
            comment: Comment,
        ) = comments.loadReplies(videoId, comment)

        fun loadMoreCommentReplies(
            videoId: String,
            comment: Comment,
        ) = comments.loadMoreReplies(videoId, comment)

        private companion object {
            const val COMMENTS_FETCH_TIMEOUT_MS = 10_000L
        }
    }
