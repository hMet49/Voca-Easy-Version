package com.example.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

class VocaViewModel(application: Application) : AndroidViewModel(application) {
    private val db = WordDatabase.getDatabase(application)
    private val repository = WordRepository(db.wordDao, application.applicationContext)
    private val settingsManager = SettingsManager(application)

    // Exposed lists of words
    val allWords: StateFlow<List<Word>> = repository.allWordsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // User Settings States
    var isDarkMode by mutableStateOf(settingsManager.isDarkMode)
        private set

    // Active screen navigation
    enum class Screen {
        DASHBOARD, QUIZ
    }
    var currentScreen by mutableStateOf(Screen.DASHBOARD)

    // Active Quiz Session variables
    var activeWord by mutableStateOf<Word?>(null)
        private set

    var quizAnswers by mutableStateOf<List<Word>>(emptyList())
        private set

    var selectedAnswer by mutableStateOf<Word?>(null)
        private set

    var isAnswerCorrect by mutableStateOf<Boolean?>(null)
        private set

    var correctCountInSession by mutableStateOf(0)
        private set

    var totalAnsweredInSession by mutableStateOf(0)
        private set

    init {
        viewModelScope.launch {
            // Seed DB if empty
            repository.ensureDatabaseSeeded()
        }
    }

    // Settings actions
    fun toggleDarkMode() {
        val newVal = !isDarkMode
        isDarkMode = newVal
        settingsManager.isDarkMode = newVal
    }

    // Database Actions
    fun addNewWord(english: String, turkish: String, onFinished: () -> Unit) {
        viewModelScope.launch {
            if (english.isNotBlank() && turkish.isNotBlank()) {
                val cleanEnglish = english.trim()
                val cleanTurkish = turkish.trim()
                val word = Word(
                    english = cleanEnglish,
                    turkish = cleanTurkish
                )
                repository.insert(word)
                onFinished()
            }
        }
    }

    fun updateWordItem(word: Word, onFinished: () -> Unit = {}) {
        viewModelScope.launch {
            val cleanEnglish = word.english.trim()
            val cleanTurkish = word.turkish.trim()
            if (cleanEnglish.isNotBlank() && cleanTurkish.isNotBlank()) {
                repository.update(
                    word.copy(english = cleanEnglish, turkish = cleanTurkish),
                )
                onFinished()
            }
        }
    }

    fun deleteWordItem(word: Word, onFinished: () -> Unit = {}) {
        viewModelScope.launch {
            repository.delete(word)
            onFinished()
        }
    }

    // Quiz engine actions
    fun startQuizSession() {
        viewModelScope.launch {
            val words = repository.getAllWords()
            if (words.isNotEmpty()) {
                correctCountInSession = 0
                totalAnsweredInSession = 0
                currentScreen = Screen.QUIZ
                loadNextQuestion(words)
            }
        }
    }

    fun exitQuizSession() {
        currentScreen = Screen.DASHBOARD
        activeWord = null
        quizAnswers = emptyList()
        selectedAnswer = null
        isAnswerCorrect = null
    }

    fun loadNextQuestion(wordsList: List<Word> = emptyList()) {
        viewModelScope.launch {
            val allDatabaseWords = if (wordsList.isNotEmpty()) wordsList else repository.getAllWords()
            if (allDatabaseWords.isEmpty()) return@launch

            // Choose a target word.
            // Spaced repetition strategy: prioritize words that haven't been learned yet, or have wrong answer history
            val isPrioritizingUnlearned = Random.nextFloat() < 0.75f
            val pool = if (isPrioritizingUnlearned) {
                val unlearned = allDatabaseWords.filter { !it.isLearned || it.wrongCount > it.correctCount }
                if (unlearned.isNotEmpty()) unlearned else allDatabaseWords
            } else {
                allDatabaseWords
            }

            val targetWord = pool.random()

            // Get 3 random other words for distractors
            val distractors = allDatabaseWords
                .filter { it.id != targetWord.id }
                .shuffled()
                .take(3)

            // Combine and shuffle choices
            val answersList = (distractors + targetWord).shuffled()

            // Update UI state
            activeWord = targetWord
            quizAnswers = answersList
            selectedAnswer = null
            isAnswerCorrect = null
        }
    }

    fun submitAnswer(answer: Word) {
        if (selectedAnswer != null) return // Already answered this question

        selectedAnswer = answer
        val correct = (answer.id == activeWord?.id)
        isAnswerCorrect = correct

        totalAnsweredInSession++
        if (correct) {
            correctCountInSession++
        }

        // Update database in background
        activeWord?.let { current ->
            viewModelScope.launch {
                val updated = if (correct) {
                    current.copy(
                        isLearned = true,
                        correctCount = current.correctCount + 1,
                        lastReviewed = System.currentTimeMillis()
                    )
                } else {
                    current.copy(
                        isLearned = false,
                        wrongCount = current.wrongCount + 1,
                        lastReviewed = System.currentTimeMillis()
                    )
                }
                repository.update(updated)
            }
        }
    }
}
