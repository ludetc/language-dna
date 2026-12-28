package com.ludet.language_dna.speech

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import java.io.File

/**
 * Permanent on-device storage for synthesized sentence MP3 files inside app internal
 * storage (`filesDir/tts_audio`), which Android never purges like `cacheDir`.
 */
class PermanentAudioStore(context: Context) {
    private val audioDir = File(context.filesDir, "tts_audio").apply { mkdirs() }

    fun fileNameForSentence(sentenceId: String): String {
        val safeId = sentenceId.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return "sentence_$safeId.mp3"
    }

    fun getAudioFile(sentenceId: String, storedFileName: String?): File? {
        val candidates = buildList {
            if (!storedFileName.isNullOrBlank()) {
                add(File(audioDir, storedFileName))
            }
            add(File(audioDir, fileNameForSentence(sentenceId)))
        }
        return candidates.firstOrNull { it.exists() && it.length() > 0L }
    }

    fun saveAudio(sentenceId: String, audioBytes: ByteArray): Pair<String, File> {
        val fileName = fileNameForSentence(sentenceId)
        val file = File(audioDir, fileName)
        file.writeBytes(audioBytes)
        return fileName to file
    }

    fun deleteAudio(sentenceId: String, storedFileName: String?) {
        if (!storedFileName.isNullOrBlank()) {
            runCatching { File(audioDir, storedFileName).delete() }
        }
        runCatching { File(audioDir, fileNameForSentence(sentenceId)).delete() }
    }
}

/**
 * Lightweight MediaPlayer wrapper for playing permanently stored MP3 sentence files.
 */
class TtsAudioPlayer {
    private var mediaPlayer: MediaPlayer? = null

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
