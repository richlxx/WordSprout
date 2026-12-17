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
                val linesArray = moduleObj.getJSONArray("lines")
                val lines = mutableListOf<DialogueLine>()
                for (k in 0 until linesArray.length()) {
                    val obj = linesArray.getJSONObject(k)
                    lines += DialogueLine(obj.getString("speaker"), obj.getString("en"), obj.getString("zh"))
                }
                modules += SentenceModule(moduleObj.getString("unit"), lines)
            }
            result += SentenceBook(bookObj.getString("id"), modules)
        }
        return result
    }
}
