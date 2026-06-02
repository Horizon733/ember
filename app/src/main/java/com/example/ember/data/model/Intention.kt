package com.example.ember.data.model

import java.time.Instant
import java.util.UUID

data class Intention(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val createdAt: Instant = Instant.now(),
    val isArchived: Boolean = false
)
