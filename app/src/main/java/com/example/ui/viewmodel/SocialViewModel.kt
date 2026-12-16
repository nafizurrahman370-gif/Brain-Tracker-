package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.DailyStatisticsEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.remote.FirestoreSyncRepository
import com.example.data.remote.FriendRequestDto
import com.example.data.remote.SocialProfileDto
import com.example.data.remote.WeeklyChallengeDto
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class SocialViewModel(
    private val syncRepository: FirestoreSyncRepository,
    private val currentUserId: String
) : ViewModel() {

    val leaderboardState: StateFlow<UiState<List<SocialProfileDto>>> =
        syncRepository.observeLeaderboardProfiles()
            .map<List<SocialProfileDto>, UiState<List<SocialProfileDto>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing leaderboard", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load leaderboard"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val friendRequestsState: StateFlow<UiState<List<FriendRequestDto>>> =
        syncRepository.observeFriendRequests(currentUserId)
            .map<List<FriendRequestDto>, UiState<List<FriendRequestDto>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing friend requests", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load friend requests"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val challengesState: StateFlow<UiState<List<WeeklyChallengeDto>>> =
        syncRepository.observeWeeklyChallenges(currentUserId)
            .map<List<WeeklyChallengeDto>, UiState<List<WeeklyChallengeDto>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing weekly challenges", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load challenges"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    fun syncNow(
        profile: UserProfileEntity,
        todayStats: DailyStatisticsEntity,
        socialSharingEnabled: Boolean,
        unlockedAchievementCount: Int,
        latestSharedBadge: String?
    ) {
        viewModelScope.launch {
            _isSyncing.value = true
            syncRepository.syncUserState(
                profile = profile,
                todayStats = todayStats,
                socialSharingEnabled = socialSharingEnabled,
                unlockedAchievementCount = unlockedAchievementCount,
                latestSharedBadge = latestSharedBadge
            ).onSuccess {
                _actionMessage.value = "Synced with BrainTrack Cloud"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Cloud sync failed"
            }
            _isSyncing.value = false
        }
    }

    fun sendFriendRequest(toUid: String, toName: String, fromName: String) {
        viewModelScope.launch {
            syncRepository.sendFriendRequest(toUid, toName, fromName)
                .onSuccess { _actionMessage.value = "Friend request sent" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not send request" }
        }
    }

    fun respondToFriendRequest(requestId: String, accept: Boolean) {
        viewModelScope.launch {
            syncRepository.respondToFriendRequest(requestId, accept)
                .onSuccess {
                    _actionMessage.value = if (accept) "Friend request accepted" else "Request declined"
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Action failed" }
        }
    }

    fun createWeeklyChallenge(
        title: String,
        description: String,
        targetMaxMinutesPerDay: Int,
        targetFocusMinutes: Int,
        friendUids: List<String>
    ) {
        viewModelScope.launch {
            syncRepository.createWeeklyChallenge(
                title = title,
                description = description,
                targetMaxMinutesPerDay = targetMaxMinutesPerDay,
                targetFocusMinutes = targetFocusMinutes,
                friendUids = friendUids
            ).onSuccess {
                _actionMessage.value = "Weekly challenge created!"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to create challenge"
            }
        }
    }

    fun deleteCloudData(onFinished: (Boolean) -> Unit) {
        viewModelScope.launch {
            syncRepository.deleteCloudUserData()
                .onSuccess { onFinished(true) }
                .onFailure {
                    _actionMessage.value = it.localizedMessage ?: "Failed to remove cloud data"
                    onFinished(false)
                }
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    private companion object {
        const val TAG = "SocialVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
