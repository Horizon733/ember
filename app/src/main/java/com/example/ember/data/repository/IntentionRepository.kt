package com.example.ember.data.repository

import com.example.ember.data.local.dao.IntentionDao
import com.example.ember.data.local.entity.IntentionEntity
import com.example.ember.data.model.Intention
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class IntentionRepository @Inject constructor(
    private val dao: IntentionDao
) {
    fun getAllIntentions(): Flow<List<Intention>> = dao.getAllIntentions().map { entities ->
        entities.map { it.toDomain() }
    }

    fun getIntentionById(id: String): Flow<Intention?> = dao.getIntentionById(id).map { it?.toDomain() }

    suspend fun saveIntention(intention: Intention) {
        dao.insertIntention(intention.toEntity())
    }

    suspend fun updateIntention(intention: Intention) {
        dao.updateIntention(intention.toEntity())
    }

    suspend fun deleteIntention(id: String) {
        dao.deleteIntention(id)
    }

    private fun IntentionEntity.toDomain() = Intention(
        id = id,
        title = title,
        createdAt = createdAt,
        isArchived = isArchived
    )

    private fun Intention.toEntity() = IntentionEntity(
        id = id,
        title = title,
        createdAt = createdAt,
        isArchived = isArchived
    )
}
