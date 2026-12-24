// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.voice

import android.annotation.SuppressLint
import android.content.Context
import com.k2fsa.sherpa.onnx.EndpointConfig
import com.k2fsa.sherpa.onnx.EndpointRule
import com.k2fsa.sherpa.onnx.OnlineModelConfig
import com.k2fsa.sherpa.onnx.OnlineRecognizer
import com.k2fsa.sherpa.onnx.OnlineRecognizerConfig
import com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig
import java.io.File

/** The loaded model. Loading takes a moment, so it's kept as long as Android keeps the process of [VoiceService]. */
internal object VoiceEngine {
    const val SAMPLE_RATE = 16000
    private var recognizer: OnlineRecognizer? = null

    @SuppressLint("UnsafeDynamicallyLoadedCode") // checked by VoicePack
    @Synchronized
    fun get(context: Context): OnlineRecognizer {
        recognizer?.let { return it }
        val folder = VoicePack.folder(context)
        fun path(name: String) = File(folder, name).absolutePath
        System.load(path(VoicePack.LIBRARY))
        val config = OnlineRecognizerConfig(
            modelConfig = OnlineModelConfig(
                transducer = OnlineTransducerModelConfig(path("encoder.onnx"), path("decoder.onnx"), path("joiner.onnx")),
                tokens = path("tokens.txt"),
                numThreads = 2,
            ),
            endpointConfig = EndpointConfig(
                rule1 = EndpointRule(false, 6f, 0f), // nothing was said
                rule2 = EndpointRule(true, 1f, 0f), // pause after speaking
                rule3 = EndpointRule(false, 0f, 25f), // very long sentence
            ),
        )
        return OnlineRecognizer(null, config).also { recognizer = it }
    }
}
