package com.wordsprout.app.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.wordsprout.app.audio.Speaker
import com.wordsprout.app.data.AppProgress
import com.wordsprout.app.data.DailyStat
import com.wordsprout.app.data.ProgressStore
import com.wordsprout.app.data.SentenceRepository
import com.wordsprout.app.data.StudyCard
import com.wordsprout.app.data.StudySession
import com.wordsprout.app.data.TodayPlan
import com.wordsprout.app.data.Word
import com.wordsprout.app.data.WordRecord
import com.wordsprout.app.data.WordRepository
import java.time.LocalDate

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = WordRepository(app)
    private val sentenceRepo = SentenceRepository(app)
    private val store = ProgressStore(app)
    private val speaker = Speaker(app)

    var progress by mutableStateOf(store.load())
        private set

    var session by mutableStateOf<StudySession?>(null)
        private set

    val books get() = repo.books
    val sentenceBooks get() = sentenceRepo.books
    val totalWords get() = repo.totalWords
    val masteredCount: Int get() = progress.records.count { it.value.box >= MASTERED_BOX }

    init {
        speaker.init(progress.settings.speechRate)
    }

    override fun onCleared() {
        speaker.shutdown()
    }

    private fun today(): Long = LocalDate.now().toEpochDay()

    fun dueWords(): List<Word> {
        val t = today()
        val records = progress.records
        return repo.allWords
            .filter { word -> records[word.id]?.let { it.dueDay <= t } == true }
            .sortedWith(compareBy({ records[it.id]!!.dueDay }, { records[it.id]!!.box }))
    }

    fun freshWords(): List<Word> {
        val records = progress.records
        return repo.books
            .drop(progress.settings.startBookIndex.coerceIn(0, (repo.books.size - 1).coerceAtLeast(0)))
            .flatMap { book -> book.words.filter { it.id !in records } }
    }

    fun todayPlan(): TodayPlan {
        val t = today()
        val daily = progress.daily
        val startedToday = daily.day == t && (daily.newTarget + daily.reviewTarget > 0 || daily.newDone + daily.reviewDone > 0)
        return if (startedToday) {
            TodayPlan(daily.newTarget, daily.reviewTarget, daily.newDone, daily.reviewDone)
        } else {
            TodayPlan(
                newTarget = minOf(progress.settings.newPerDay, freshWords().size),
                reviewTarget = dueWords().size,
                newDone = 0,
                reviewDone = 0,
            )
        }
    }

    fun startStudy(): Boolean {
        if (session?.finished == false) return true
        val t = today()
        val plan = todayPlan()
        val daily = if (progress.daily.day == t) progress.daily else DailyStat(day = t)
        val effectiveDaily = daily.copy(
            newTarget = if (plan.newTarget > 0 || plan.reviewTarget > 0) plan.newTarget else daily.newTarget,
            reviewTarget = if (plan.newTarget > 0 || plan.reviewTarget > 0) plan.reviewTarget else daily.reviewTarget,
        )
        val reviews = dueWords().take(MAX_REVIEW).map { StudyCard(it, isNew = false) }
        val newNeeded = (effectiveDaily.newTarget - effectiveDaily.newDone).coerceAtLeast(0)
        val news = freshWords().take(newNeeded).map { StudyCard(it, isNew = true) }
        val queue = reviews + news
        if (queue.isEmpty()) return false

        updateProgress(progress.copy(daily = effectiveDaily))
        session = StudySession(
            queue = queue,
            totalNew = news.size,
            totalReview = reviews.size,
        )
        return true
    }

    fun reveal() {
        session = session?.copy(revealed = true)
    }

    fun assess(remembered: Boolean) {
        val s = session ?: return
        val card = s.current ?: return
        val t = today()
        val existing = progress.records[card.word.id]
        val record = when {
            card.isNew -> if (remembered) {
                WordRecord(box = 1, dueDay = t + 1, lastDay = t)
            } else {
                WordRecord(box = 0, dueDay = t, lastDay = t)
            }
            else -> {
                val box = existing?.box ?: 0
                if (remembered) {
                    val newBox = (box + 1).coerceAtMost(MAX_BOX)
                    WordRecord(newBox, t + INTERVALS[newBox], existing?.lapses ?: 0, t)
                } else {
                    WordRecord(1, t + 1, (existing?.lapses ?: 0) + 1, t)
                }
            }
        }

        var daily = if (progress.daily.day == t) progress.daily else DailyStat(day = t)
        if (!card.retried) {
            daily = if (card.isNew) daily.copy(newDone = daily.newDone + 1) else daily.copy(reviewDone = daily.reviewDone + 1)
        }

        var streak = progress.streak
        var lastDay = progress.lastStudyDay
        if (lastDay != t) {
            streak = if (lastDay == t - 1) streak + 1 else 1
            lastDay = t
        }

        val queue = if (!remembered && !card.retried) s.queue + card.copy(retried = true) else s.queue
        val nextIndex = s.index + 1
        session = s.copy(
            queue = queue,
            index = nextIndex,
            revealed = false,
            newLearned = s.newLearned + if (card.isNew && !card.retried && remembered) 1 else 0,
            reviewed = s.reviewed + if (!card.isNew && !card.retried) 1 else 0,
            remembered = s.remembered + if (remembered) 1 else 0,
            finished = nextIndex >= queue.size,
        )

        updateProgress(
            progress.copy(
                records = progress.records + (card.word.id to record),
                daily = daily,
                streak = streak,
                lastStudyDay = lastDay,
            )
        )
    }

    fun quitStudy() {
        session = null
    }

    fun handwritingWords(bookIndex: Int): List<Word> {
        val book = books.getOrNull(bookIndex) ?: return emptyList()
        val records = progress.records
        return book.words
            .filter { word -> word.text.length in 1..12 && word.text.all { it.isLetter() } }
            .sortedWith(
                compareBy(
                    { records[it.id]?.dueDay ?: Long.MAX_VALUE },
                    { records[it.id]?.box ?: -1 },
                    { it.text.length },
                )
            )
    }

    fun markHandwritingCorrect(word: Word) {
        val t = today()
        val existing = progress.records[word.id]
        val box = ((existing?.box ?: 0) + 1).coerceAtMost(MAX_BOX)
        val record = WordRecord(box, t + INTERVALS[box], existing?.lapses ?: 0, t)
        var streak = progress.streak
        var lastDay = progress.lastStudyDay
        if (lastDay != t) {
            streak = if (lastDay == t - 1) streak + 1 else 1
            lastDay = t
        }
        updateProgress(
            progress.copy(
                records = progress.records + (word.id to record),
                streak = streak,
                lastStudyDay = lastDay,
            )
        )
    }

    fun sentenceReads(bookId: String, unit: String, en: String): Int =
        progress.sentenceReads[sentenceKey(bookId, unit, en)] ?: 0

    fun recordSentenceRead(bookId: String, unit: String, en: String): Int {
        val key = sentenceKey(bookId, unit, en)
        val current = progress.sentenceReads[key] ?: 0
        val next = (current + 1).coerceAtMost(SENTENCE_REPEAT)
        if (next == current) return current
        val t = today()
        var streak = progress.streak
        var lastDay = progress.lastStudyDay
        if (lastDay != t) {
            streak = if (lastDay == t - 1) streak + 1 else 1
            lastDay = t
        }
        updateProgress(
            progress.copy(
                sentenceReads = progress.sentenceReads + (key to next),
                streak = streak,
                lastStudyDay = lastDay,
            )
        )
        return next
    }

    private fun sentenceKey(bookId: String, unit: String, en: String): String =
        "$bookId|$unit|${en.trim().lowercase(java.util.Locale.ROOT).hashCode()}"

    fun speak(text: String) = speaker.speak(text)

    fun setNewPerDay(count: Int) {
        updateProgress(progress.copy(settings = progress.settings.copy(newPerDay = count)))
    }

    fun setStartBook(index: Int) {
        updateProgress(progress.copy(settings = progress.settings.copy(startBookIndex = index)))
    }

    fun setSpeechRate(rate: Float) {
        speaker.setRate(rate)
        updateProgress(progress.copy(settings = progress.settings.copy(speechRate = rate)))
    }

    fun resetProgress() {
        session = null
        updateProgress(AppProgress(settings = progress.settings))
    }

    private fun updateProgress(p: AppProgress) {
        progress = p
        store.save(p)
    }

    companion object {
        const val MASTERED_BOX = 5
        const val MAX_BOX = MASTERED_BOX
        const val MAX_REVIEW = 24
        const val SENTENCE_REPEAT = 10
        val INTERVALS = longArrayOf(0, 1, 2, 4, 7, 15, 30)
    }
}
