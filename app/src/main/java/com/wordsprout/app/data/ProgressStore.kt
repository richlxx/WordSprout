package com.wordsprout.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class ProgressStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("word_sprout_progress", Context.MODE_PRIVATE)

    fun load(): AppProgress {
        val raw = prefs.getString(KEY_PROGRESS, null) ?: return AppProgress()
        return runCatching { decode(JSONObject(raw)) }.getOrDefault(AppProgress())
    }

    fun save(progress: AppProgress) {
        prefs.edit().putString(KEY_PROGRESS, encode(progress).toString()).apply()
    }

    private fun encode(p: AppProgress): JSONObject {
        val records = JSONObject()
        p.records.forEach { (id, r) ->
            records.put(id, JSONObject().apply {
                put("box", r.box)
                put("due", r.dueDay)
                put("lapses", r.lapses)
                put("last", r.lastDay)
            })
        }
        val settings = JSONObject().apply {
            put("newPerDay", p.settings.newPerDay)
            put("speechRate", p.settings.speechRate.toDouble())
            put("startBook", p.settings.startBookIndex)
        }
        val daily = JSONObject().apply {
            put("day", p.daily.day)
            put("newDone", p.daily.newDone)
            put("reviewDone", p.daily.reviewDone)
            put("newTarget", p.daily.newTarget)
            put("reviewTarget", p.daily.reviewTarget)
        }
        val sentenceReads = JSONObject()
        p.sentenceReads.forEach { (key, count) -> sentenceReads.put(key, count) }
        return JSONObject().apply {
            put("records", records)
            put("settings", settings)
            put("streak", p.streak)
            put("lastStudyDay", p.lastStudyDay)
            put("daily", daily)
            put("sentenceReads", sentenceReads)
        }
    }

    private fun decode(obj: JSONObject): AppProgress {
        val records = mutableMapOf<String, WordRecord>()
        obj.optJSONObject("records")?.let { recordsObj ->
            val keys = recordsObj.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val r = recordsObj.getJSONObject(id)
                records[id] = WordRecord(
                    box = r.optInt("box", 0),
                    dueDay = r.optLong("due", 0),
                    lapses = r.optInt("lapses", 0),
                    lastDay = r.optLong("last", 0),
                )
            }
        }
        val settingsObj = obj.optJSONObject("settings")
        val settings = Settings(
            newPerDay = settingsObj?.optInt("newPerDay", 8) ?: 8,
            speechRate = settingsObj?.optDouble("speechRate", 0.85)?.toFloat() ?: 0.85f,
            startBookIndex = settingsObj?.optInt("startBook", 0) ?: 0,
        )
        val dailyObj = obj.optJSONObject("daily")
        val daily = DailyStat(
            day = dailyObj?.optLong("day", 0) ?: 0,
            newDone = dailyObj?.optInt("newDone", 0) ?: 0,
            reviewDone = dailyObj?.optInt("reviewDone", 0) ?: 0,
            newTarget = dailyObj?.optInt("newTarget", 0) ?: 0,
            reviewTarget = dailyObj?.optInt("reviewTarget", 0) ?: 0,
        )
        val sentenceReads = mutableMapOf<String, Int>()
        obj.optJSONObject("sentenceReads")?.let { readsObj ->
            val keys = readsObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                sentenceReads[key] = readsObj.optInt(key, 0)
            }
        }
        return AppProgress(
            records = records,
            settings = settings,
            streak = obj.optInt("streak", 0),
            lastStudyDay = obj.optLong("lastStudyDay", 0),
            daily = daily,
            sentenceReads = sentenceReads,
        )
    }

    private companion object {
        const val KEY_PROGRESS = "progress"
    }
}
