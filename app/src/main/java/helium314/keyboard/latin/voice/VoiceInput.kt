// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.voice

import android.os.Build
import android.net.NetworkCapabilities
import android.net.ConnectivityManager
import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.latin.LatinIME
import helium314.keyboard.latin.R
import helium314.keyboard.latin.RichInputMethodManager
import helium314.keyboard.latin.permissions.PermissionsUtil
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.Log
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.settings.SettingsDestination

/**
 * Voice typing, either offline with [OfflineVoice] after the user downloaded [VoicePack], or with the speech recognition of the phone
 * (usually Google, may send the voice to its servers), or automatically one of them depending on the connection.
 */
class VoiceInput(private val latinIME: LatinIME) : RecognitionListener, OfflineVoice.Listener {
    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null // used for the voice service of the phone
    private var offlineVoice: OfflineVoice? = null
    private var stopping = false
    private var emptyRounds = 0
    private var canFallBack = false

    val isActive get() = recognizer != null || offlineVoice != null

    /** the microphone button: start, or stop and use what was said */
    fun toggle() {
        if (isActive) stop() else start()
    }

    private fun start() {
        val mode = getMode(latinIME)
        val installed = VoicePack.isInstalled(latinIME)
        val source = chooseSource(mode, installed, isOnline(latinIME), SpeechRecognizer.isRecognitionAvailable(latinIME))
        if (source == null || !hasMicrophonePermission(latinIME)) {
            latinIME.launchSettings(SettingsDestination.Voice) // shows what is missing
            return
        }
        canFallBack = mode == MODE_AUTO && installed
        stopping = false
        emptyRounds = 0
        if (source == MODE_OFFLINE) startOffline()
        else {
            recognizer = SpeechRecognizer.createSpeechRecognizer(latinIME)
            recognizer?.setRecognitionListener(this)
            listen()
        }
    }

    private fun startOffline() {
        val voice = OfflineVoice(latinIME, this)
        if (!voice.start()) return toast(R.string.voice_error)
        offlineVoice = voice
        show(latinIME.getString(R.string.voice_listening_offline))
    }

    /** when the service of the phone doesn't work, usually because of a bad connection */
    private fun switchToOffline() {
        canFallBack = false
        recognizer?.destroy()
        recognizer = null
        startOffline()
        if (!isActive) latinIME.hideVoiceStatus()
    }

    private fun listen() {
        val bengali = RichInputMethodManager.getInstance().currentSubtype.locale.language == "bn"
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (bengali) "bn-BD" else "en-US")
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            .putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, latinIME.packageName)
        show(latinIME.getString(R.string.voice_listening))
        recognizer?.startListening(intent)
    }

    private fun stop() {
        if (stopping) return cancel()
        stopping = true
        show(latinIME.getString(R.string.voice_finishing))
        recognizer?.stopListening()
        offlineVoice?.finish()
        handler.postDelayed(::cancel, 4000) // in case there is no answer
    }

    /** stop without using what was said since the last pause */
    fun cancel() {
        handler.removeCallbacksAndMessages(null)
        if (!isActive) return
        recognizer?.destroy()
        recognizer = null
        offlineVoice?.close()
        offlineVoice = null
        latinIME.hideVoiceStatus()
    }

    private fun next(heard: Boolean) {
        emptyRounds = if (heard) 0 else emptyRounds + 1
        if (stopping || emptyRounds > 1) cancel()
        else handler.postDelayed({ if (isActive) listen() }, 50)
    }

    override fun onPartial(text: String) {
        if (text.isNotEmpty()) show(text)
    }

    override fun onSentence(text: String) {
        if (text.isEmpty()) return cancel() // long silence
        latinIME.insertVoiceText(text)
        if (!stopping) show(latinIME.getString(R.string.voice_listening_offline))
    }

    override fun onFinished() = cancel()

    override fun onFailed() {
        toast(R.string.voice_error)
        cancel()
    }

    override fun onResults(results: Bundle?) {
        val text = results.bestText()
        if (text.isNotEmpty() && isActive) latinIME.insertVoiceText(text)
        next(text.isNotEmpty())
    }

    override fun onPartialResults(partialResults: Bundle?) {
        val text = partialResults.bestText()
        if (text.isNotEmpty() && isActive) show(text)
    }

    override fun onError(error: Int) {
        Log.i(TAG, "speech recognition error $error")
        val nothingHeard = error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
        if (canFallBack && !stopping && !nothingHeard) return switchToOffline()
        when (error) {
            SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> return next(false)
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> toast(R.string.voice_error_permission)
            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT, SpeechRecognizer.ERROR_SERVER -> toast(R.string.voice_error_network)
            12, 13 -> toast(R.string.voice_error_language) // ERROR_LANGUAGE_NOT_SUPPORTED, ERROR_LANGUAGE_UNAVAILABLE since API 31
            else -> if (!stopping) toast(R.string.voice_error)
        }
        cancel()
    }

    override fun onReadyForSpeech(params: Bundle?) {}
    override fun onBeginningOfSpeech() {}
    override fun onRmsChanged(rmsdB: Float) {}
    override fun onBufferReceived(buffer: ByteArray?) {}
    override fun onEndOfSpeech() {}
    override fun onEvent(eventType: Int, params: Bundle?) {}

    private fun Bundle?.bestText() = this?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim().orEmpty()

    private fun show(text: String) = latinIME.showVoiceStatus(text)

    private fun toast(message: Int) = KeyboardSwitcher.getInstance().showToast(latinIME.getString(message), true)

    companion object {
        private val TAG = VoiceInput::class.java.simpleName
        const val MODE_OFF = "off"
        const val MODE_OFFLINE = "offline"
        const val MODE_ONLINE = "online"
        const val MODE_AUTO = "auto"

        /** [MODE_ONLINE], [MODE_OFFLINE], or null if what is needed for [mode] is missing */
        fun chooseSource(mode: String, installed: Boolean, connected: Boolean, service: Boolean): String? = when (mode) {
            MODE_ONLINE -> MODE_ONLINE.takeIf { service }
            MODE_OFFLINE -> MODE_OFFLINE.takeIf { installed }
            MODE_AUTO -> when {
                connected && service -> MODE_ONLINE
                installed -> MODE_OFFLINE
                else -> MODE_ONLINE.takeIf { service } // some services work without a connection too
            }
            else -> null
        }

        private fun isOnline(context: Context): Boolean {
            val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M)
                @Suppress("DEPRECATION") return manager.activeNetworkInfo?.isConnected == true
            val network = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
            // validated means that Android could reach the internet, so a WiFi without internet is offline
            return network.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && network.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }

        fun getMode(context: Context): String = context.prefs().getString(Settings.PREF_VOICE_MODE, Defaults.PREF_VOICE_MODE)!!

        fun hasMicrophonePermission(context: Context) = PermissionsUtil.checkAllPermissionsGranted(context, Manifest.permission.RECORD_AUDIO)
    }
}
