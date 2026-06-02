package com.example.ember.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant

@Entity(tableName = "intentions")
data class IntentionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val createdAt: Instant,
    val isArchived: Boolean = false  // archived intentions stay in Room but hide from main list
)
