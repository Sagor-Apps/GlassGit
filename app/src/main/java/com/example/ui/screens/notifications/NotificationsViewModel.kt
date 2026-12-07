package com.example.ui.screens.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.data.repository.GitHubRepository
import com.example.domain.model.GitHubNotification
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class NotificationFilter(val label: String, val all: Boolean, val participating: Boolean) {
  UNREAD("Unread", all = false, participating = false),
  PARTICIPATING("Participating", all = false, participating = true),
  ALL("All", all = true, participating = false),
}

data class NotificationsUiState(
  val filter: NotificationFilter = NotificationFilter.UNREAD,
  val refreshTick: Int = 0,
  val actionMessage: String? = null,
)

@HiltViewModel
class NotificationsViewModel @Inject constructor(
  private val repository: GitHubRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(NotificationsUiState())
  val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

  @OptIn(ExperimentalCoroutinesApi::class)
  val pagedNotifications: Flow<PagingData<GitHubNotification>> =
    _uiState
      .map { it.filter to it.refreshTick }
      .distinctUntilChanged()
      .flatMapLatest { (filter, _) ->
        repository.pagedNotifications(filter.all, filter.participating)
      }
      .cachedIn(viewModelScope)

  fun setFilter(filter: NotificationFilter) {
    _uiState.update { it.copy(filter = filter, refreshTick = it.refreshTick + 1) }
  }

  fun markRead(threadId: String) {
    viewModelScope.launch {
      repository.markNotificationRead(threadId).onSuccess {
        _uiState.update { it.copy(refreshTick = it.refreshTick + 1) }
      }
    }
  }

  fun markAllRead() {
    viewModelScope.launch {
      repository
        .markAllNotificationsRead()
        .onSuccess {
          _uiState.update {
            it.copy(actionMessage = "All notifications marked as read.", refreshTick = it.refreshTick + 1)
          }
        }
        .onFailure { err ->
          _uiState.update { it.copy(actionMessage = repository.friendlyMessage(err).message) }
        }
    }
  }

  fun clearMessage() {
    _uiState.update { it.copy(actionMessage = null) }
  }
}
