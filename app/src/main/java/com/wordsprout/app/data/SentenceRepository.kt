package com.wordsprout.app.data

import android.content.Context
import org.json.JSONObject

class SentenceRepository(context: Context) {

    private val appContext = context.applicationContext

    val books: List<SentenceBook> by lazy { load() }

    private fun load(): List<SentenceBook> {
        val json = appContext.assets.open("sentences.json").bufferedReader().use { it.readText() }
        val booksArray = JSONObject(json).getJSONArray("books")
        val result = mutableListOf<SentenceBook>()
        for (i in 0 until booksArray.length()) {
            val bookObj = booksArray.getJSONObject(i)
            val modulesArray = bookObj.getJSONArray("modules")
            val modules = mutableListOf<SentenceModule>()
            for (j in 0 until modulesArray.length()) {
                val moduleObj = modulesArray.getJSONObject(j)
                val sentencesArray = moduleObj.getJSONArray("sentences")
                val sentences = mutableListOf<SentenceItem>()
                for (k in 0 until sentencesArray.length()) {
                    val obj = sentencesArray.getJSONObject(k)
                    sentences += SentenceItem(obj.getString("en"), obj.getString("zh"))
                }
                modules += SentenceModule(moduleObj.getString("unit"), sentences)
            }
            result += SentenceBook(bookObj.getString("id"), modules)
        }
        return result
    }
}
