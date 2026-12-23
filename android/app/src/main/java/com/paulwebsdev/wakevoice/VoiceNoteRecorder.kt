package com.paulwebsdev.wakevoice

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import java.io.File

class VoiceNoteRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var output: File? = null

    fun start(alarmId: Int) {
        stopAndDiscard()
        val folder = File(context.filesDir, "voice_notes").apply { mkdirs() }
        output = File(folder, "alarm_$alarmId.m4a")
        val mediaRecorder = if (android.os.Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else MediaRecorder()
        recorder = mediaRecorder
        try {
            mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mediaRecorder.setAudioEncodingBitRate(128000)
            mediaRecorder.setAudioSamplingRate(44100)
            mediaRecorder.setOutputFile(output!!.absolutePath)
            mediaRecorder.prepare()
            mediaRecorder.start()
        } catch (error: Exception) {
            runCatching { mediaRecorder.release() }
            recorder = null
            output?.delete()
            output = null
            throw error
        }
    }

    fun stop(): String? {
        val current = recorder ?: return null
        return try {
            current.stop()
            output?.absolutePath
        } catch (_: Exception) {
            output?.delete()
            null
        } finally {
            current.release()
            recorder = null
        }
    }

    fun stopAndDiscard() {
        recorder?.let { runCatching { it.stop() }; runCatching { it.release() } }
        recorder = null
        output?.delete()
        output = null
    }

    companion object {
        fun delete(path: String) { runCatching { File(path).delete() } }
        private var previewPlayer: MediaPlayer? = null
        fun preview(path: String) {
            stopPreview()
            val player = MediaPlayer()
            previewPlayer = player
            try {
                player.setDataSource(path)
                player.setOnCompletionListener { it.release(); if (previewPlayer === it) previewPlayer = null }
                player.setOnPreparedListener { it.start() }
                player.prepareAsync()
            } catch (error: Exception) {
                runCatching { player.release() }
                previewPlayer = null
                throw error
            }
        }
        fun stopPreview() {
            runCatching { previewPlayer?.stop(); previewPlayer?.release() }
            previewPlayer = null
        }
    }
}