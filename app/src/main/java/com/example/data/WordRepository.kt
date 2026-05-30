package com.example.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.Flow

class WordRepository(
    private val wordDao: WordDao,
    private val appContext: Context,
) {
    val allWordsFlow: Flow<List<Word>> = wordDao.getAllWordsFlow()

    suspend fun getAllWords(): List<Word> {
        return wordDao.getAllWords()
    }

    suspend fun ensureDatabaseSeeded() {
        try {
            val defaultWords = DefaultWordsLoader.load(appContext)
            if (defaultWords.isEmpty()) return

            val existingEnglish = wordDao.getAllEnglishWords()
                .map { it.trim().lowercase() }
                .toSet()

            val missing = defaultWords.filter { word ->
                word.english.trim().lowercase() !in existingEnglish
            }

            if (missing.isEmpty()) {
                Log.d("WordRepository", "Default words up to date (${defaultWords.size} entries).")
                return
            }

            Log.d("WordRepository", "Adding ${missing.size} missing default words...")
            wordDao.insertAll(missing)
            Log.d(
                "WordRepository",
                "Default words synced. DB now has ${wordDao.getCount()} words.",
            )
        } catch (e: Exception) {
            Log.e("WordRepository", "Error seeding database: ${e.message}", e)
        }
    }

    suspend fun insert(word: Word) {
        wordDao.insertWord(word)
    }

    suspend fun update(word: Word) {
        wordDao.updateWord(word)
    }

    suspend fun delete(word: Word) {
        wordDao.deleteWord(word)
    }
}
