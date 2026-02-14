package com.upscmaster.app.data.repository

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.upscmaster.app.data.model.User
import com.upscmaster.app.data.model.UserStats
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepository @Inject constructor() {
    
    private val database = FirebaseDatabase.getInstance()
    private val usersRef = database.getReference("users")
    private val statsRef = database.getReference("stats")

    suspend fun createOrUpdateUser(user: User): Result<Unit> {
        return try {
            usersRef.child(user.userId).setValue(user).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getUser(userId: String): Result<User?> {
        return try {
            val snapshot = usersRef.child(userId).get().await()
            val user = snapshot.getValue(User::class.java)
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeUser(userId: String): Flow<User?> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val user = snapshot.getValue(User::class.java)
                trySend(user)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }

        usersRef.child(userId).addValueEventListener(listener)

        awaitClose {
            usersRef.child(userId).removeEventListener(listener)
        }
    }

    suspend fun addPoints(userId: String, points: Int): Result<Unit> {
        return try {
            val userRef = usersRef.child(userId)
            val snapshot = userRef.get().await()
            val currentUser = snapshot.getValue(User::class.java)
            
            if (currentUser != null) {
                val updatedUser = currentUser.copy(
                    points = currentUser.points + points,
                    lastActive = System.currentTimeMillis()
                )
                userRef.setValue(updatedUser).await()
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateStats(userId: String, stats: UserStats): Result<Unit> {
        return try {
            statsRef.child(userId).setValue(stats).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getStats(userId: String): Result<UserStats?> {
        return try {
            val snapshot = statsRef.child(userId).get().await()
            val stats = snapshot.getValue(UserStats::class.java)
            Result.success(stats)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun incrementQuestionViewed(userId: String): Result<Unit> {
        return try {
            val statsSnapshot = statsRef.child(userId).get().await()
            val currentStats = statsSnapshot.getValue(UserStats::class.java) ?: UserStats()
            
            val updatedStats = currentStats.copy(
                totalQuestionsViewed = currentStats.totalQuestionsViewed + 1
            )
            
            statsRef.child(userId).setValue(updatedStats).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun incrementAnswerRevealed(userId: String): Result<Unit> {
        return try {
            val statsSnapshot = statsRef.child(userId).get().await()
            val currentStats = statsSnapshot.getValue(UserStats::class.java) ?: UserStats()
            
            val updatedStats = currentStats.copy(
                totalAnswersRevealed = currentStats.totalAnswersRevealed + 1
            )
            
            statsRef.child(userId).setValue(updatedStats).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun incrementSwipe(userId: String): Result<Unit> {
        return try {
            val statsSnapshot = statsRef.child(userId).get().await()
            val currentStats = statsSnapshot.getValue(UserStats::class.java) ?: UserStats()
            
            val updatedStats = currentStats.copy(
                totalSwipes = currentStats.totalSwipes + 1
            )
            
            statsRef.child(userId).setValue(updatedStats).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addTopicExplored(userId: String, topic: String): Result<Unit> {
        return try {
            val statsSnapshot = statsRef.child(userId).get().await()
            val currentStats = statsSnapshot.getValue(UserStats::class.java) ?: UserStats()
            
            if (!currentStats.topicsExplored.contains(topic)) {
                val updatedTopics = currentStats.topicsExplored + topic
                val updatedStats = currentStats.copy(topicsExplored = updatedTopics)
                
                statsRef.child(userId).setValue(updatedStats).await()
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
