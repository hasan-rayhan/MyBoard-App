// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.voice

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.ParcelFileDescriptor
import helium314.keyboard.latin.utils.Log
import java.io.IOException
import kotlin.concurrent.thread

/** Records and sends the sound to [VoiceService], which answers with text. */
class OfflineVoice(private val context: Context, private val listener: Listener) : ServiceConnection {
    interface Listener {
        fun onPartial(text: String)
        /** empty after a long silence */
        fun onSentence(text: String)
        fun onFinished()
        fun onFailed()
    }

    @Volatile private var recording = false
    private var closed = false
    private val pipe = ParcelFileDescriptor.createPipe()

    private val messenger = Messenger(object : Handler(Looper.getMainLooper()) {
        override fun handleMessage(message: Message) {
            if (closed) return
            val text = message.data.getString("text").orEmpty()
            when (message.what) {
                PARTIAL -> listener.onPartial(text)
                SENTENCE -> listener.onSentence(text)
                FINISHED -> listener.onFinished()
                FAILED -> listener.onFailed()
            }
        }
    })

    fun start(): Boolean {
        if (!runCatching { context.bindService(Intent(context, VoiceService::class.java), this, Context.BIND_AUTO_CREATE) }.getOrDefault(false)) {
            close()
            return false
        }
        recording = true
        thread(name = "voice-recorder") { record() }
        return true
    }

    /** the rest of the text is still sent to the listener, followed by [Listener.onFinished] */
    fun finish() {
        recording = false
    }

    fun close() {
        if (closed) return
        closed = true
        recording = false
        runCatching { context.unbindService(this) }
        runCatching { pipe[0].close() }
    }

    override fun onServiceConnected(name: ComponentName, binder: IBinder) {
        if (closed) return
        val message = Message.obtain(null, START)
        message.data = Bundle().apply { putParcelable("sound", pipe[0]) }
        message.replyTo = messenger
        runCatching { Messenger(binder).send(message) }.onFailure { listener.onFailed() }
        runCatching { pipe[0].close() } // the other process has its own copy
    }

    override fun onServiceDisconnected(name: ComponentName) {
        if (!closed) listener.onFailed()
    }

    @SuppressLint("MissingPermission") // checked in VoiceInput
    private fun record() {
        var record: AudioRecord? = null
        try {
            ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]).use { out ->
                val format = AudioFormat.ENCODING_PCM_16BIT
                val minimum = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, format)
                // large buffer, because the other process may need a moment to start
                record = AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, format,
                    maxOf(minimum, SAMPLE_RATE * 2 * 4))
                record.startRecording()
                check(record.recordingState == AudioRecord.RECORDSTATE_RECORDING) { "microphone in use" }
                val buffer = ByteArray(SAMPLE_RATE / 5) // 0.1 seconds
                while (recording) {
                    val count = record.read(buffer, 0, buffer.size)
                    check(count >= 0) { "recording error $count" }
                    out.write(buffer, 0, count)
                }
            }
        } catch (e: IOException) {
            Log.i(TAG, "voice service closed: $e")
        } catch (e: RuntimeException) {
            Log.w(TAG, "can't record", e)
            Handler(Looper.getMainLooper()).post { if (!closed) listener.onFailed() }
        } finally {
            record?.release()
        }
    }

    companion object {
        private val TAG = OfflineVoice::class.java.simpleName
        private const val SAMPLE_RATE = 16000
        // same numbers in VoiceService
        private const val START = 1
        private const val PARTIAL = 2
        private const val SENTENCE = 3
        private const val FINISHED = 4
        private const val FAILED = 5
    }
}
