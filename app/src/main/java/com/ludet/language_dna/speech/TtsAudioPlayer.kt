package com.ludet.language_dna.speech

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.ludet.language_dna.network.WorkerRequestSigner
import java.io.File

/**
 * Plays synthesized MP3 speech audio with a lightweight on-disk cache so replaying
 * the same flashcard sentence doesn't re-bill ElevenLabs.
 */
class TtsAudioPlayer(context: Context) {
    private val cacheDir = File(context.cacheDir, "tts_audio_cache").apply { mkdirs() }
    private var mediaPlayer: MediaPlayer? = null

    fun cacheFileFor(
        text: String,
        voiceId: String,
        modelId: String,
        languageCode: String
    ): File {
        val key = WorkerRequestSigner.sha256Hex("$voiceId|$modelId|$languageCode|$text")
        return File(cacheDir, "$key.mp3")
    }

    fun getCachedAudio(
        text: String,
        voiceId: String,
        modelId: String,
        languageCode: String
    ): File? {
        val file = cacheFileFor(text, voiceId, modelId, languageCode)
        return file.takeIf { it.exists() && it.length() > 0L }
    }

    fun saveToCache(
        audioBytes: ByteArray,
        text: String,
        voiceId: String,
        modelId: String,
        languageCode: String
    ): File {
        val file = cacheFileFor(text, voiceId, modelId, languageCode)
        file.writeBytes(audioBytes)
        return file
    }

    fun playFile(
        file: File,
        onPlaybackStarted: () -> Unit = {},
        onPlaybackCompleted: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        stop()
        runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
                setOnPreparedListener { mp ->
                    onPlaybackStarted()
                    mp.start()
                }
                setOnCompletionListener {
                    stop()
                    onPlaybackCompleted()
                }
                setOnErrorListener { _, what, extra ->
                    stop()
                    onError("Audio playback failed (code $what/$extra).")
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        }.onFailure { err ->
            stop()
            onError(err.localizedMessage ?: "Failed to play speech audio.")
        }
    }

    fun stop() {
        runCatching {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.stop()
                }
                player.release()
            }
        }
        mediaPlayer = null
    }

    fun release() {
        stop()
    }
}
