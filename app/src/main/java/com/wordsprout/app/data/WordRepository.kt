package com.wordsprout.app.data

import android.content.Context
import org.json.JSONObject

class WordRepository(context: Context) {

    private val appContext = context.applicationContext

    val books: List<Book> by lazy { load() }
    val allWords: List<Word> by lazy { books.flatMap { it.words } }
    val totalWords: Int get() = allWords.size

    private fun load(): List<Book> {
        val json = appContext.assets.open("words.json").bufferedReader().use { it.readText() }
        val booksArray = JSONObject(json).getJSONArray("books")
        val result = mutableListOf<Book>()
        val usedIds = HashSet<String>()
        for (i in 0 until booksArray.length()) {
            val bookObj = booksArray.getJSONObject(i)
            val bookId = bookObj.getString("id")
            val wordsArray = bookObj.getJSONArray("words")
            val words = mutableListOf<Word>()
            for (j in 0 until wordsArray.length()) {
                val obj = wordsArray.getJSONObject(j)
                val text = obj.getString("w")
                val baseId = bookId + "-" + text.lowercase().replace(Regex("[^a-z0-9]+"), "_")
                val id = if (baseId in usedIds) "$baseId-$j" else baseId
                usedIds += id
                words += Word(
                    id = id,
                    text = text,
                    meaning = obj.getString("m"),
                    emoji = obj.optString("e"),
                    unit = obj.optString("u"),
                )
            }
            result += Book(bookId, bookObj.getString("title"), words)
        }
        return result
    }
}
