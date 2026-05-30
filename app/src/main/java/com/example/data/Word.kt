package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "words")
data class Word(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val english: String,
    val turkish: String,
    val isLearned: Boolean = false,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val lastReviewed: Long = System.currentTimeMillis()
)
