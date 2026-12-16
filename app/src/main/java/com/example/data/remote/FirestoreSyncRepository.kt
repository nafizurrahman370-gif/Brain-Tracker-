package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.entity.DailyStatisticsEntity
import com.example.data.local.entity.UserProfileEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "User must be signed in with Google before accessing Firestore." }
        return uid
    }

    fun observeLeaderboardProfiles(): Flow<List<SocialProfileDto>> = flow {
        requireUserId()
        val path = "social_profiles"
        emitAll(
            db.collection(path)
                .whereEqualTo("sharingEnabled", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SocialProfileDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<SocialProfileDto> { it.wellbeingScore }
                            .thenByDescending { it.currentStreakDays }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && !auth.currentUser?.uid.isNullOrBlank()) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeFriendRequests(userId: String): Flow<List<FriendRequestDto>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "friend_requests"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FriendRequestDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeWeeklyChallenges(userId: String): Flow<List<WeeklyChallengeDto>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "weekly_challenges"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WeeklyChallengeDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun syncUserState(
        profile: UserProfileEntity,
        todayStats: DailyStatisticsEntity,
        socialSharingEnabled: Boolean,
        unlockedAchievementCount: Int,
        latestSharedBadge: String?
    ): Result<Unit> {
        var currentPath = "users"
        return try {
            val uid = requireUserId()
            val user = auth.currentUser
            val safeName = (user?.displayName?.takeIf { it.isNotBlank() } ?: profile.displayName)
                .trim()
                .take(50)
                .ifEmpty { "Mindful Explorer" }

            // 1. Private User Profile (/users/{uid})
            currentPath = "users/$uid"
            val userDocRef = db.collection("users").document(uid)
            val existingUser = userDocRef.get().await()
            if (existingUser.exists()) {
                val updateMap = mapOf(
                    "displayName" to safeName,
                    "email" to user?.email?.take(120),
                    "avatarUrl" to user?.photoUrl?.toString()?.take(500),
                    "dailyTargetMinutes" to profile.dailyTargetMinutes.coerceIn(15, 480),
                    "currentStreakDays" to profile.currentStreakDays.coerceAtLeast(0),
                    "totalXp" to profile.totalXp.coerceAtLeast(0L),
                    "socialSharingEnabled" to socialSharingEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userDocRef.update(updateMap).await()
            } else {
                val createMap = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to user?.email?.take(120),
                    "avatarUrl" to user?.photoUrl?.toString()?.take(500),
                    "dailyTargetMinutes" to profile.dailyTargetMinutes.coerceIn(15, 480),
                    "currentStreakDays" to profile.currentStreakDays.coerceAtLeast(0),
                    "totalXp" to profile.totalXp.coerceAtLeast(0L),
                    "socialSharingEnabled" to socialSharingEnabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userDocRef.set(createMap).await()
            }

            // 2. Daily Stats Subcollection (/users/{uid}/daily_stats/{dateKey})
            currentPath = "users/$uid/daily_stats/${todayStats.dateKey}"
            val statsDocRef = userDocRef.collection("daily_stats").document(todayStats.dateKey)
            val existingStats = statsDocRef.get().await()
            if (existingStats.exists()) {
                statsDocRef.update(
                    mapOf(
                        "totalTrackedMinutes" to todayStats.totalTrackedMinutes.coerceIn(0, 1440),
                        "manualReelCount" to todayStats.manualReelCount.coerceIn(0, 10000),
                        "estimatedScrollingActivity" to todayStats.estimatedScrollingActivity.coerceIn(0, 10000),
                        "focusMinutesCompleted" to todayStats.focusMinutesCompleted.coerceIn(0, 1440),
                        "brainStageLevel" to todayStats.brainStageLevel.coerceIn(1, 5),
                        "wellbeingScore" to todayStats.wellbeingScore.coerceIn(0, 100),
                        "goalCompleted" to todayStats.goalCompleted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                statsDocRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to todayStats.dateKey,
                        "totalTrackedMinutes" to todayStats.totalTrackedMinutes.coerceIn(0, 1440),
                        "manualReelCount" to todayStats.manualReelCount.coerceIn(0, 10000),
                        "estimatedScrollingActivity" to todayStats.estimatedScrollingActivity.coerceIn(0, 10000),
                        "focusMinutesCompleted" to todayStats.focusMinutesCompleted.coerceIn(0, 1440),
                        "brainStageLevel" to todayStats.brainStageLevel.coerceIn(1, 5),
                        "wellbeingScore" to todayStats.wellbeingScore.coerceIn(0, 100),
                        "goalCompleted" to todayStats.goalCompleted,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // 3. Opt-in Social Profile (/social_profiles/{uid})
            currentPath = "social_profiles/$uid"
            val socialDocRef = db.collection("social_profiles").document(uid)
            val existingSocial = socialDocRef.get().await()
            if (existingSocial.exists()) {
                val socialUpdate = mapOf(
                    "displayName" to safeName,
                    "avatarUrl" to user?.photoUrl?.toString()?.take(500),
                    "currentStreakDays" to profile.currentStreakDays.coerceAtLeast(0),
                    "todayTrackedMinutes" to todayStats.totalTrackedMinutes.coerceIn(0, 1440),
                    "wellbeingScore" to todayStats.wellbeingScore.coerceIn(0, 100),
                    "brainStageLevel" to todayStats.brainStageLevel.coerceIn(1, 5),
                    "sharingEnabled" to socialSharingEnabled,
                    "unlockedAchievementCount" to unlockedAchievementCount.coerceIn(0, 100),
                    "latestSharedBadge" to latestSharedBadge?.take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                socialDocRef.update(socialUpdate).await()
            } else if (socialSharingEnabled) {
                val socialCreate = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "avatarUrl" to user?.photoUrl?.toString()?.take(500),
                    "currentStreakDays" to profile.currentStreakDays.coerceAtLeast(0),
                    "todayTrackedMinutes" to todayStats.totalTrackedMinutes.coerceIn(0, 1440),
                    "wellbeingScore" to todayStats.wellbeingScore.coerceIn(0, 100),
                    "brainStageLevel" to todayStats.brainStageLevel.coerceIn(1, 5),
                    "sharingEnabled" to true,
                    "unlockedAchievementCount" to unlockedAchievementCount.coerceIn(0, 100),
                    "latestSharedBadge" to latestSharedBadge?.take(80),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                socialDocRef.set(socialCreate).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun sendFriendRequest(toUid: String, toName: String, fromName: String): Result<Unit> {
        var docPath = "friend_requests"
        return try {
            val uid = requireUserId()
            val cleanToUid = toUid.trim()
            require(cleanToUid.isNotBlank() && cleanToUid != uid) { "Invalid recipient UID" }
            require(cleanToUid.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) { "UID contains invalid characters" }
            val docId = "${uid}_${cleanToUid}".take(120)
            val docRef = db.collection("friend_requests").document(docId)
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "fromUid" to uid,
                    "fromName" to fromName.trim().take(50).ifEmpty { "Friend" },
                    "toUid" to cleanToUid,
                    "toName" to toName.trim().take(50).ifEmpty { "Friend" },
                    "participantUids" to listOf(uid, cleanToUid),
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun respondToFriendRequest(requestId: String, accept: Boolean): Result<Unit> {
        var docPath = "friend_requests/$requestId"
        return try {
            requireUserId()
            require(requestId.isNotBlank()) { "Request ID cannot be blank" }
            val docRef = db.collection("friend_requests").document(requestId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to if (accept) "accepted" else "declined",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createWeeklyChallenge(
        title: String,
        description: String,
        targetMaxMinutesPerDay: Int,
        targetFocusMinutes: Int,
        friendUids: List<String>
    ): Result<Unit> {
        var docPath = "weekly_challenges"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80)
            val cleanDesc = description.trim().take(200)
            require(cleanTitle.length >= 3) { "Challenge title must be at least 3 characters" }
            require(cleanDesc.isNotEmpty()) { "Challenge description is required" }

            val members = (listOf(uid) + friendUids).distinct().take(20)
            val docRef = db.collection("weekly_challenges").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "creatorUid" to uid,
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "targetMaxMinutesPerDay" to targetMaxMinutesPerDay.coerceIn(10, 360),
                    "targetFocusMinutes" to targetFocusMinutes.coerceIn(5, 240),
                    "memberUids" to members,
                    "status" to "active",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudUserData(): Result<Unit> {
        var currentPath = "users"
        return try {
            val uid = requireUserId()
            currentPath = "users/$uid/daily_stats"
            val statsDocs = db.collection("users").document(uid).collection("daily_stats").get().await()
            for (doc in statsDocs.documents) {
                doc.reference.delete().await()
            }
            currentPath = "social_profiles/$uid"
            db.collection("social_profiles").document(uid).delete().await()
            currentPath = "users/$uid"
            db.collection("users").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, currentPath)
            Result.failure(e)
        }
    }
}
