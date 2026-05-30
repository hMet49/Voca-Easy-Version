package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.BuildConfig
import com.example.data.Word
import com.example.ui.components.VocaButton
import com.example.ui.components.VocaCard
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VocaApp(
    viewModel: VocaViewModel = viewModel()
) {
    val allWords by viewModel.allWords.collectAsState()
    
    // Derived word stats
    val totalWords = allWords.size
    val learnedWordsCount = allWords.count { it.isLearned }
    val averageScore = if (totalWords > 0) (learnedWordsCount.toFloat() / totalWords.toFloat() * 100).toInt() else 0

    // Local dialog display states
    var showAddDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var wordSearchQuery by remember { mutableStateOf("") }
    var wordToEdit by remember { mutableStateOf<Word?>(null) }

    // Edge to edge padding handled by Scaffold
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Calm background doodle sketch line
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .align(Alignment.Center)
            ) {
                // Gentle decorative sketch lines across background
                // Fits cartoon aesthetic
            }

            AnimatedContent(
                targetState = viewModel.currentScreen,
                transitionSpec = {
                    fadeIn() togetherWith fadeOut()
                },
                label = "screen_navigation_anim"
            ) { screen ->
                when (screen) {
                    VocaViewModel.Screen.DASHBOARD -> {
                        DashboardView(
                            totalWords = totalWords,
                            learnedCount = learnedWordsCount,
                            averageScore = averageScore,
                            allWords = allWords,
                            searchQuery = wordSearchQuery,
                            onSearchQueryChanged = { wordSearchQuery = it },
                            onStartQuiz = { viewModel.startQuizSession() },
                            onOpenAddWord = { showAddDialog = true },
                            onOpenSettings = { showSettingsDialog = true },
                            onWordClick = { wordToEdit = it },
                        )
                    }
                    VocaViewModel.Screen.QUIZ -> {
                        ActiveQuizView(
                            activeWord = viewModel.activeWord,
                            choices = viewModel.quizAnswers,
                            selectedChoice = viewModel.selectedAnswer,
                            isAnswerCorrect = viewModel.isAnswerCorrect,
                            sessionScore = viewModel.correctCountInSession,
                            sessionTotal = viewModel.totalAnsweredInSession,
                            onChoiceSelected = { viewModel.submitAnswer(it) },
                            onNextQuestion = { viewModel.loadNextQuestion() },
                            onExitQuiz = { viewModel.exitQuizSession() }
                        )
                    }
                }
            }

            // Word Adding Dialog (Cartoon Styled modal)
            if (showAddDialog) {
                AddWordDialog(
                    onDismiss = { showAddDialog = false },
                    onSave = { english, turkish ->
                        viewModel.addNewWord(english, turkish) {
                            showAddDialog = false
                        }
                    }
                )
            }

            wordToEdit?.let { word ->
                EditWordDialog(
                    word = word,
                    onDismiss = { wordToEdit = null },
                    onSave = { english, turkish ->
                        viewModel.updateWordItem(
                            word.copy(english = english, turkish = turkish),
                        ) {
                            wordToEdit = null
                        }
                    },
                    onDelete = {
                        viewModel.deleteWordItem(word) {
                            wordToEdit = null
                        }
                    },
                )
            }

            // Settings Bottom Sheet
            if (showSettingsDialog) {
                SettingsBottomSheet(
                    isDarkMode = viewModel.isDarkMode,
                    onToggleDarkMode = { viewModel.toggleDarkMode() },
                    onDismiss = { showSettingsDialog = false },
                )
            }
        }
    }
}

private enum class WordListFilter {
    ALL,
    LEARNED,
    NOT_LEARNED,
}

@Composable
fun DashboardView(
    totalWords: Int,
    learnedCount: Int,
    averageScore: Int,
    allWords: List<Word>,
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    onStartQuiz: () -> Unit,
    onOpenAddWord: () -> Unit,
    onOpenSettings: () -> Unit,
    onWordClick: (Word) -> Unit,
) {
    var wordFilter by remember { mutableStateOf(WordListFilter.ALL) }

    val filteredWords = remember(allWords, searchQuery, wordFilter) {
        allWords
            .filter { word ->
                when (wordFilter) {
                    WordListFilter.ALL -> true
                    WordListFilter.LEARNED -> word.isLearned
                    WordListFilter.NOT_LEARNED -> !word.isLearned
                }
            }
            .filter { word ->
                if (searchQuery.isBlank()) {
                    true
                } else {
                    word.english.contains(searchQuery, ignoreCase = true) ||
                        word.turkish.contains(searchQuery, ignoreCase = true)
                }
            }
    }

    val emptyListMessage = when {
        searchQuery.isNotBlank() -> "Aranan kelime bulunamadı."
        wordFilter == WordListFilter.LEARNED -> "Henüz öğrenilmiş kelime yok."
        wordFilter == WordListFilter.NOT_LEARNED -> "Öğrenilmemiş kelime kalmadı."
        else -> "Kelime bulunamadı."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // App header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Elegant neubrutalist title with nice circular letter box
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.onBackground, CircleShape)
                        .border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                        .padding(8.dp)
                        .size(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "V",
                        color = MaterialTheme.colorScheme.background,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Black
                    )
                }

                Column {
                    Text(
                        text = "Voca",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                            fontWeight = FontWeight.Black
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "OFFLINE LEARNING",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        ),
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                    )
                }
            }

            // Settings rounded button
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    .background(MaterialTheme.colorScheme.surface, CircleShape)
                    .size(46.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Ayarlar",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Hero Stats Card in Neubrutalist illustration manner
        VocaCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = MaterialTheme.colorScheme.secondary
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "%$averageScore Öğrenildi",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$learnedCount / $totalWords Kelime ezberlendi. Yeni zirvelere ulaş!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                    )
                }
                
                // Big cartoon progress bubble
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                        .background(MaterialTheme.colorScheme.surface, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "🏆",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Custom thick colored progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(9.dp))
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(if (totalWords > 0) learnedCount.toFloat() / totalWords.toFloat() else 0f)
                        .background(RetroGreen)
                )
            }
        }

        // Primary Call to Action - "Egzersize Başla" (Pulsating tactile cartoon button)
        VocaButton(
            onClick = onStartQuiz,
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = RetroGreen,
            cornerRadius = 20.dp,
            shadowOffset = 6.dp
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                Text(
                    text = "Egzersize Başla",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = LightText
                )
                Spacer(modifier = Modifier.width(10.dp))
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Oynat",
                    tint = LightText,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Neubrutalist Dictionary / Add words section header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Kelimelerim ($totalWords)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black
            )

            // Add new custom word tactile button
            VocaButton(
                onClick = onOpenAddWord,
                shadowOffset = 4.dp,
                backgroundColor = MaterialTheme.colorScheme.surface,
                cornerRadius = 12.dp
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Kelime Ekle",
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Ekle",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black
                )
            }
        }

        // Neubrutalist search bar
        val focusManager = LocalFocusManager.current
        TextField(
            value = searchQuery,
            onValueChange = onSearchQueryChanged,
            placeholder = { Text("Kelime ara... (İngilizce veya Türkçe)") },
            modifier = Modifier
                .fillMaxWidth()
                .border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                disabledContainerColor = MaterialTheme.colorScheme.surface,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            ),
            shape = RoundedCornerShape(12.dp),
            singleLine = true,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Ara",
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChanged("") }) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Temizle"
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() })
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val filters = listOf(
                WordListFilter.ALL to "Tümü",
                WordListFilter.LEARNED to "Öğrendim",
                WordListFilter.NOT_LEARNED to "Öğrenmedim",
            )
            filters.forEach { (filter, label) ->
                val isSelected = wordFilter == filter
                VocaButton(
                    onClick = { wordFilter = filter },
                    modifier = Modifier.weight(1f),
                    backgroundColor = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    cornerRadius = 10.dp,
                    shadowOffset = 3.dp,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.background
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // Offline Dictionary Scrolling List
        if (filteredWords.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "🔎",
                        style = MaterialTheme.typography.displayLarge
                    )
                    Text(
                        text = emptyListMessage,
                        style = MaterialTheme.typography.bodyLarge,
                        color = GrayMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = filteredWords,
                    key = { it.id }
                ) { word ->
                    WordItemRow(
                        word = word,
                        onClick = { onWordClick(word) },
                    )
                }
            }
        }
    }
}

@Composable
fun WordItemRow(
    word: Word,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .border(
                width = 2.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                shape = RoundedCornerShape(12.dp),
            )
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = word.english,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (word.isLearned) {
                    Box(
                        modifier = Modifier
                            .background(RetroGreen, CircleShape)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Öğrenildi",
                            style = MaterialTheme.typography.labelMedium,
                            color = LightText,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = word.turkish,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (word.correctCount > 0 || word.wrongCount > 0) {
            Text(
                text = "👍 ${word.correctCount} / 👎 ${word.wrongCount}",
                style = MaterialTheme.typography.labelMedium,
                color = GrayMuted,
            )
        }
    }
}

@Composable
fun ActiveQuizView(
    activeWord: Word?,
    choices: List<Word>,
    selectedChoice: Word?,
    isAnswerCorrect: Boolean?,
    sessionScore: Int,
    sessionTotal: Int,
    onChoiceSelected: (Word) -> Unit,
    onNextQuestion: () -> Unit,
    onExitQuiz: () -> Unit
) {
    if (activeWord == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Active Quiz Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            VocaButton(
                onClick = onExitQuiz,
                backgroundColor = MaterialTheme.colorScheme.surface,
                shadowOffset = 3.dp,
                cornerRadius = 10.dp
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Geri git",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Bitir",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black
                )
            }

            // High contrast neubrutalist session progression badge
            Box(
                modifier = Modifier
                    .border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.secondary)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Doğru: $sessionScore / Toplam: $sessionTotal",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Black
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Center Quiz Card containing English Word
        VocaCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = MaterialTheme.colorScheme.surface,
            borderWidth = 3.5.dp,
            cornerRadius = 24.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = activeWord.english,
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Choices area containing the 4 answers with colorful feedback indicators
        Text(
            text = "Bir seçenek seçin:",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            choices.forEach { choice ->
                val isSelected = selectedChoice?.id == choice.id
                val isThisCorrectChoice = choice.id == activeWord.id
                
                // Color mapping: Correct -> RetroGreen, Incorrect selected -> RetroRed
                val btnColor = when {
                    selectedChoice != null && isThisCorrectChoice -> RetroGreen
                    selectedChoice != null && isSelected && !isThisCorrectChoice -> RetroRed
                    else -> MaterialTheme.colorScheme.surface
                }

                val borderAndOutlineColor = MaterialTheme.colorScheme.primary
                val showsFeedbackColor = selectedChoice != null && (isThisCorrectChoice || isSelected)
                val choiceContentColor = if (showsFeedbackColor) {
                    LightText
                } else {
                    MaterialTheme.colorScheme.onSurface
                }

                VocaButton(
                    onClick = { onChoiceSelected(choice) },
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = btnColor,
                    borderColor = borderAndOutlineColor,
                    enabled = selectedChoice == null // Disable input once choice is picked
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = choice.turkish,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = choiceContentColor
                        )

                        // Playful icon based on verification state
                        if (selectedChoice != null) {
                            when {
                                isThisCorrectChoice -> {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Doğru",
                                        tint = choiceContentColor,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                isSelected -> {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Yanlış",
                                        tint = choiceContentColor,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Large "Next word" button popping up after selection
        AnimatedVisibility(
            visible = selectedChoice != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.fillMaxWidth()
        ) {
            val correctMsgText = if (isAnswerCorrect == true) "Harika! Doğru bildin 🎉" else "Üzülme! Gelişmek için tekrar dene 💪"
            val correctColor = if (isAnswerCorrect == true) RetroGreen else RetroRed

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Inline cartoon toast-like prompt banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                        .background(correctColor)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = correctMsgText,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = LightText,
                        textAlign = TextAlign.Center
                    )
                }

                VocaButton(
                    onClick = onNextQuestion,
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = MaterialTheme.colorScheme.primary,
                    shadowColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sonraki Kelime",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.background
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = "Sonraki",
                            tint = MaterialTheme.colorScheme.background
                        )
                    }
                }
            }
        }
    }
}

// Dialog to Add a custom vocabulary item
@Composable
fun AddWordDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var english by remember { mutableStateOf("") }
    var turkish by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .border(3.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(24.dp))
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Yeni Kelime Ekle",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black
                )
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Kapat")
                }
            }

            Text(
                text = "İngilizce ve Türkçe karşılığını yazıp Room veri tabanına kaydedin. Bu kelime egzersizlerde karşınıza çıkacaktır.",
                style = MaterialTheme.typography.bodyMedium,
                color = GrayMuted
            )

            // English Input custom neubrutalist Box
            Column {
                Text(
                    text = "İngilizce Kelime",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                TextField(
                    value = english,
                    onValueChange = { english = it },
                    placeholder = { Text("örn: unique") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.background,
                        unfocusedContainerColor = MaterialTheme.colorScheme.background,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
            }

            // Turkish Input Box
            Column {
                Text(
                    text = "Türkçe Karşılığı",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                TextField(
                    value = turkish,
                    onValueChange = { turkish = it },
                    placeholder = { Text("örn: eşsiz, benzersiz") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.background,
                        unfocusedContainerColor = MaterialTheme.colorScheme.background,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Control Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                VocaButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    backgroundColor = MaterialTheme.colorScheme.surface
                ) {
                    Text(
                        text = "Vazgeç",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                VocaButton(
                    onClick = {
                        if (english.isNotBlank() && turkish.isNotBlank()) {
                            onSave(english, turkish)
                        }
                    },
                    modifier = Modifier.weight(1.2f),
                    backgroundColor = RetroGreen,
                    enabled = english.isNotBlank() && turkish.isNotBlank()
                ) {
                    Text(
                        text = "Kaydet ⚡",
                        style = MaterialTheme.typography.labelLarge,
                        color = LightText,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
}

@Composable
fun EditWordDialog(
    word: Word,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onDelete: () -> Unit,
) {
    var english by remember(word.id) { mutableStateOf(word.english) }
    var turkish by remember(word.id) { mutableStateOf(word.turkish) }
    val focusManager = LocalFocusManager.current
    val canSave = english.isNotBlank() && turkish.isNotBlank()

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .border(3.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(24.dp))
                .padding(16.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Kelimeyi Düzenle",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Kapat")
                    }
                }

                if (word.isLearned) {
                    Text(
                        text = "Bu kelime öğrenilmiş olarak işaretli.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = GrayMuted,
                    )
                }

                Column {
                    Text(
                        text = "İngilizce Kelime",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    TextField(
                        value = english,
                        onValueChange = { english = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.background,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    )
                }

                Column {
                    Text(
                        text = "Türkçe Karşılığı",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    TextField(
                        value = turkish,
                        onValueChange = { turkish = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.background,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    VocaButton(
                        onClick = onDelete,
                        modifier = Modifier.weight(1f),
                        backgroundColor = RetroRed,
                    ) {
                        Text(
                            text = "Sil",
                            style = MaterialTheme.typography.labelLarge,
                            color = LightText,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    VocaButton(
                        onClick = {
                            if (canSave) {
                                onSave(english, turkish)
                            }
                        },
                        modifier = Modifier.weight(1.2f),
                        backgroundColor = RetroGreen,
                        enabled = canSave,
                    ) {
                        Text(
                            text = "Kaydet",
                            style = MaterialTheme.typography.labelLarge,
                            color = LightText,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = GrayMuted,
            modifier = Modifier.weight(0.4f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.6f),
        )
    }
}

@Composable
private fun SettingsSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Black,
    )
}

// Settings Bottom Dialog
@Composable
fun SettingsBottomSheet(
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onDismiss: () -> Unit,
) {
    val developerNotes = listOf(
        "Tamamen çevrimdışı çalışır; internet gerekmez.",
        "2300+ hazır İngilizce–Türkçe kelime ile başlar.",
        "Çoktan seçmeli quiz ile kelime pratiği yapılır.",
        "Zorlandığın kelimeler egzersizlerde öncelikli gelir.",
        "Kendi kelimelerini ekleyebilir, arayıp silebilirsin.",
        "Öğrenme ilerlemen ve doğru/yanlış sayıları kaydedilir.",
        "Koyu mod ile gece rahat kullanım.",
    )

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .border(3.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(24.dp))
                .padding(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("⚙️", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Ayarlar",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Kapat")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Koyu Mod",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Açık / Koyu tema",
                            style = MaterialTheme.typography.bodyMedium,
                            color = GrayMuted,
                        )
                    }
                    Switch(
                        checked = isDarkMode,
                        onCheckedChange = { onToggleDarkMode() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.surface,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = MaterialTheme.colorScheme.primary,
                            uncheckedTrackColor = MaterialTheme.colorScheme.surface,
                        ),
                    )
                }

                HorizontalDivider(
                    thickness = 2.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                )

                SettingsSectionTitle("Hakkında")

                VocaCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = MaterialTheme.colorScheme.background,
                    shadowOffset = 3.dp,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingsInfoRow("Uygulama", "Voca")
                        SettingsInfoRow("Sürüm", "1.0.0")
                        SettingsInfoRow("Geliştirici", "Ahmet Demir")
                        SettingsInfoRow("İletişim", "ad49334933@gmail.com")
                    }
                }

                SettingsSectionTitle("Geliştirici Notu")

                VocaCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = MaterialTheme.colorScheme.background,
                    shadowOffset = 3.dp,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Voca, İngilizce kelime dağarcığını sade ve minimal bir arayüzle geliştirmen için tasarlandı.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        developerNotes.forEach { note ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Text(
                                    text = note,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
