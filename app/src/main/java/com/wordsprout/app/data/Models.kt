package com.wordsprout.app.data

data class Word(
    val id: String,
    val text: String,
    val meaning: String,
    val emoji: String,
    val unit: String,
)

data class Book(
    val id: String,
    val title: String,
    val words: List<Word>,
)

data class WordRecord(
    val box: Int,
    val dueDay: Long,
    val lapses: Int = 0,
    val lastDay: Long = 0,
)

data class Settings(
    val newPerDay: Int = 8,
    val speechRate: Float = 0.85f,
    val startBookIndex: Int = 0,
)

data class DailyStat(
    val day: Long = 0,
    val newDone: Int = 0,
    val reviewDone: Int = 0,
    val newTarget: Int = 0,
    val reviewTarget: Int = 0,
)

data class AppProgress(
    val records: Map<String, WordRecord> = emptyMap(),
    val settings: Settings = Settings(),
    val streak: Int = 0,
    val lastStudyDay: Long = 0,
    val daily: DailyStat = DailyStat(),
    val sentenceReads: Map<String, Int> = emptyMap(),
)

data class DialogueLine(
    val speaker: String,
    val en: String,
    val zh: String,
)

data class SentenceModule(
    val unit: String,
    val lines: List<DialogueLine>,
)

data class SentenceBook(
    val id: String,
    val modules: List<SentenceModule>,
)

data class StudyCard(
    val word: Word,
    val isNew: Boolean,
    val retried: Boolean = false,
)

data class StudySession(
    val queue: List<StudyCard>,
    val index: Int = 0,
    val revealed: Boolean = false,
    val newLearned: Int = 0,
    val reviewed: Int = 0,
    val remembered: Int = 0,
    val totalNew: Int = 0,
    val totalReview: Int = 0,
    val finished: Boolean = false,
) {
    val current: StudyCard? get() = queue.getOrNull(index)
    val done: Int get() = index
    val total: Int get() = queue.size
}

data class TodayPlan(
    val newTarget: Int,
    val reviewTarget: Int,
    val newDone: Int,
    val reviewDone: Int,
) {
    val complete: Boolean
        get() = newDone >= newTarget && reviewDone >= reviewTarget
}
