package com.example.ember.data.local.dao

import androidx.room.*
import com.example.ember.data.local.entity.IntentionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface IntentionDao {
    @Query("SELECT * FROM intentions WHERE isArchived = 0 ORDER BY createdAt DESC")
    fun getAllIntentions(): Flow<List<IntentionEntity>>

    @Query("SELECT * FROM intentions WHERE id = :id")
    fun getIntentionById(id: String): Flow<IntentionEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIntention(intention: IntentionEntity)

    @Update
    suspend fun updateIntention(intention: IntentionEntity)

    @Query("DELETE FROM intentions WHERE id = :id")
    suspend fun deleteIntention(id: String)

    // --- Export / delete everything ---

    @Query("SELECT * FROM intentions")
    suspend fun getAllOnce(): List<IntentionEntity>

    @Query("DELETE FROM intentions")
    suspend fun deleteAll()
}
