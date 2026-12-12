package com.wordsprout.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import java.security.MessageDigest
import java.util.Locale

/**
 * 优先播放随包内置的单词发音（assets/audio/<md5>.mp3）。
 * 仅当某条文本没有预生成音频时，才退回系统 TTS。
 */
class Speaker(context: Context) {

    private val appContext = context.applicationContext
    private var player: MediaPlayer? = null
    private var rate = 0.85f

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingTts: String? = null

    fun init(rate: Float) {
        this.rate = rate
    }

    fun speak(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        if (!playLocal(trimmed)) speakWithTts(trimmed)
    }

    private fun playLocal(text: String): Boolean {
        val name = "audio/${md5(normalize(text))}.mp3"
        return try {
            releasePlayer()
            val afd = appContext.assets.openFd(name)
            val mp = MediaPlayer()
            player = mp
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            mp.setOnPreparedListener { prepared ->
                if (player !== prepared) return@setOnPreparedListener
                applyRate(prepared)
                prepared.start()
                Log.d(TAG, "play $name")
            }
            mp.setOnCompletionListener { done ->
                if (player === done) {
                    player = null
                    done.release()
                }
            }
            mp.setOnErrorListener { failed, what, extra ->
                Log.w(TAG, "media error $what/$extra for $name")
                if (player === failed) {
                    player = null
                    failed.release()
                }
                true
            }
            mp.prepareAsync()
            true
        } catch (exc: Exception) {
            Log.w(TAG, "missing audio $name: ${exc.message}")
            false
        }
    }

    private fun applyRate(mp: MediaPlayer) {
        val speed = rate.coerceIn(0.5f, 1.2f)
        if (kotlin.math.abs(speed - 1f) < 0.01f) return
        try {
            mp.playbackParams = mp.playbackParams.setSpeed(speed).setPitch(1f)
        } catch (exc: Exception) {
            Log.w(TAG, "speed unsupported: ${exc.message}")
        }
    }

    private fun releasePlayer() {
        player?.let { mp ->
            runCatching { mp.stop() }
            mp.release()
        }
        player = null
    }

    private fun speakWithTts(text: String) {
        if (!ttsReady) {
            pendingTts = text
            ensureTts()
            return
        }
        val utterance = toUtterance(text)
        Log.d(TAG, "tts '$text' -> '$utterance'")
        tts?.speak(utterance, TextToSpeech.QUEUE_FLUSH, null, "word")
    }

    private fun ensureTts() {
        if (tts != null) return
        tts = TextToSpeech(appContext) { status ->
            val engine = tts ?: return@TextToSpeech
            if (status != TextToSpeech.SUCCESS) {
                Log.w(TAG, "tts init failed: $status")
                return@TextToSpeech
            }
            engine.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            val voice = pickVoice(engine)
            if (voice == null || engine.setVoice(voice) != TextToSpeech.SUCCESS) {
                val uk = engine.setLanguage(Locale.UK)
                if (uk == TextToSpeech.LANG_MISSING_DATA || uk == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale.US)
                }
            }
            engine.setSpeechRate(rate)
            engine.setPitch(1.0f)
            engine.setOnUtteranceProgressListener(
                object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit

                    override fun onDone(utteranceId: String?) {
                        Log.d(TAG, "tts done $utteranceId")
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        Log.w(TAG, "tts error $utteranceId")
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        Log.w(TAG, "tts error $utteranceId code=$errorCode")
                    }
                }
            )
            ttsReady = true
            pendingTts?.let { speakWithTts(it) }
            pendingTts = null
        }
    }

    private fun pickVoice(tts: TextToSpeech): Voice? {
        val voices = runCatching { tts.voices }.getOrNull().orEmpty()
        val english = voices.filter { it.locale.language.equals("en", true) }
        if (english.isEmpty()) return null
        val offline = english.filter { !it.isNetworkConnectionRequired }
        val pool = offline.ifEmpty { english }
        val candidates = pool.filter { it.locale.country.equals("GB", true) }
            .ifEmpty { pool.filter { it.locale.country.equals("US", true) } }
            .ifEmpty { pool }
        return candidates
            .sortedWith(compareByDescending<Voice> { it.quality }.thenBy { it.latency })
            .firstOrNull()
    }

    /**
     * 单个小词（如 it / am / is）直接交给引擎会被当成字母逐字读。
     * 首字母大写并补句号，强制按整句里的单词发音。
     */
    private fun toUtterance(text: String): String {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return trimmed
        val sentence = trimmed.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
        }
        return if (sentence.last() in ".!?") sentence else "$sentence."
    }

    fun setRate(rate: Float) {
        this.rate = rate
        runCatching {
            player?.takeIf { it.isPlaying }?.let { applyRate(it) }
        }
    }

    fun shutdown() {
        releasePlayer()
        tts?.stop()
        tts?.shutdown()
        tts = null
        ttsReady = false
    }

    private fun normalize(text: String): String =
        text.trim().lowercase(Locale.ROOT).replace(WHITESPACE, " ")

    private fun md5(value: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(value.toByteArray(Charsets.UTF_8))
        val out = StringBuilder(digest.size * 2)
        for (b in digest) {
            out.append(HEX[(b.toInt() shr 4) and 0x0f]).append(HEX[b.toInt() and 0x0f])
        }
        return out.toString()
    }

    private companion object {
        const val TAG = "WordSproutAudio"
        val HEX = "0123456789abcdef".toCharArray()
        val WHITESPACE = Regex("\\s+")
    }
}
