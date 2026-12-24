// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.voice

import android.content.Context
import android.os.Build
import helium314.keyboard.latin.utils.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File
import java.io.IOException
import java.io.InterruptedIOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.ZipInputStream
import kotlin.concurrent.thread

/**
 * Library and Bangla model for offline voice typing, not part of the APK. Made by tools/voice-pack/make.py.
 *
 * This is the only place where the app uses the internet: it downloads one file after the user asks for it, and sends nothing
 * but the request for this file. PrivacyTest checks that there is no other network code.
 */
object VoicePack {
    sealed interface State {
        object Missing : State
        data class Loading(val percent: Int) : State
        object Installing : State
        object Ready : State
        data class Failed(val reason: Reason) : State
    }
    enum class Reason { NETWORK, SPACE, BROKEN }

    private class Pack(val abi: String, val size: Int, val sha256: String)

    private const val TAG = "VoicePack"
    private const val VERSION = 1
    private const val URL_BASE = "https://raw.githubusercontent.com/hasan-rayhan/MyBoard-Voice/main/v$VERSION/"
    private const val INSTALLED_SIZE = 50_000_000L
    private val packs = listOf(
        Pack("arm64-v8a", 29520262, "b629dd8daf205d32e0c5c710fb8f8cdcdf4862281c9cf4ea590ca996be3744a3"),
        Pack("armeabi-v7a", 28921262, "2a5e314ce00700a377b544ab909d2402814ca6fa08a4c4227bb0c1effc063c89"),
        Pack("x86_64", 30177414, "edb678aa29273227fdd0d1333c5682ddeb692cc28c7b18cc0624d37af9c86841"),
    )
    const val LIBRARY = "libsherpa-onnx-jni.so"
    private val files = setOf("LICENSE.txt", "encoder.onnx", "decoder.onnx", "joiner.onnx", "tokens.txt", LIBRARY)

    private val mutableState = MutableStateFlow<State>(State.Missing)
    val state: StateFlow<State> get() = mutableState
    @Volatile private var running: Thread? = null
    private var last: Thread? = null

    /** the pack for this phone, the library needs to fit to the (32 or 64 bit) process */
    private fun pack(): Pack? {
        val abis = if (Build.VERSION.SDK_INT >= 23 && android.os.Process.is64Bit()) Build.SUPPORTED_64_BIT_ABIS else Build.SUPPORTED_32_BIT_ABIS
        return abis.firstNotNullOfOrNull { abi -> packs.firstOrNull { it.abi == abi } }
    }

    val isSupported get() = pack() != null
    val sizeInMb get() = (pack()?.size ?: 0) / 1_000_000

    /** not in the backup, and not touched when restoring one */
    private fun base(context: Context) = File(context.noBackupFilesDir, "voice")

    fun folder(context: Context) = File(base(context), "$VERSION")

    fun isInstalled(context: Context) = File(folder(context), LIBRARY).exists()

    /** [state] may be outdated after the app was started */
    fun updateState(context: Context) {
        if (running != null) return
        if (isInstalled(context)) mutableState.value = State.Ready
        else if (mutableState.value == State.Ready) mutableState.value = State.Missing
    }

    @Synchronized
    fun download(context: Context) {
        if (running != null) return
        val app = context.applicationContext
        val pack = pack() ?: return
        mutableState.value = State.Loading(0)
        val previous = last
        val new = thread(start = false, name = "voice-pack") {
            var result: State = State.Missing
            try {
                previous?.join() // may still use the same file for a moment after it was cancelled
                val zip = File(base(app), "${pack.abi}-$VERSION.part")
                zip.parentFile!!.mkdirs()
                if (app.noBackupFilesDir.usableSpace < pack.size + INSTALLED_SIZE) result = State.Failed(Reason.SPACE)
                else {
                    load(pack, zip)
                    show(State.Installing)
                    result = if (install(app, pack, zip)) State.Ready else State.Failed(Reason.BROKEN)
                    zip.delete()
                }
            } catch (e: InterruptedIOException) { // cancelled, or no answer for a while
                Log.i(TAG, "stopped: $e")
                result = if (Thread.currentThread() == running) State.Failed(Reason.NETWORK) else State.Missing
            } catch (e: IOException) {
                Log.w(TAG, "download failed", e)
                result = if (Thread.currentThread() == running) State.Failed(Reason.NETWORK) else State.Missing
            } finally {
                synchronized(this) {
                    if (Thread.currentThread() == running) {
                        running = null
                        mutableState.value = result
                    }
                }
            }
        }
        running = new
        last = new
        new.start()
    }

    /** what is already loaded is used when starting again */
    @Synchronized
    fun cancel() {
        running = null // the thread stops by itself
        mutableState.value = State.Missing
    }

    fun delete(context: Context) {
        cancel()
        base(context).deleteRecursively()
        updateState(context)
    }

    /** a thread that was cancelled must not change the state any more */
    @Synchronized
    private fun show(state: State) {
        if (Thread.currentThread() == running) mutableState.value = state
    }

    private fun load(pack: Pack, file: File) {
        if (file.length() > pack.size) file.delete()
        val start = file.length()
        if (start == pack.size.toLong()) return
        val connection = URL(URL_BASE + "voice-bn-$VERSION-${pack.abi}.zip").openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 20_000
            connection.readTimeout = 30_000
            connection.setRequestProperty("User-Agent", "MyBoard") // the default contains the phone model
            if (start > 0) connection.setRequestProperty("Range", "bytes=$start-")
            val resumed = connection.responseCode == HttpURLConnection.HTTP_PARTIAL
            if (!resumed && connection.responseCode != HttpURLConnection.HTTP_OK) throw IOException("answer ${connection.responseCode}")
            var loaded = if (resumed) start else 0L
            java.io.FileOutputStream(file, resumed).use { out ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val count = connection.inputStream.read(buffer)
                    if (count < 0) break
                    if (Thread.currentThread() != running) throw InterruptedIOException("cancelled")
                    out.write(buffer, 0, count)
                    loaded += count
                    if (loaded > pack.size) throw IOException("file is too large")
                    val percent = (loaded * 100 / pack.size).toInt()
                    show(State.Loading(percent))
                }
            }
            if (loaded < pack.size) throw IOException("connection lost")
        } finally {
            connection.disconnect()
        }
    }

    /** false if it's not exactly the expected file. This is important because it contains a library that will be used. */
    private fun install(context: Context, pack: Pack, zip: File): Boolean {
        val digest = MessageDigest.getInstance("SHA-256")
        zip.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        if (digest.digest().joinToString("") { "%02x".format(java.util.Locale.ROOT, it) } != pack.sha256) return false
        val target = folder(context)
        val temp = File(target.path + "-new")
        temp.deleteRecursively()
        temp.mkdirs()
        ZipInputStream(zip.inputStream().buffered()).use { input ->
            while (true) {
                val entry = input.nextEntry ?: break
                if (entry.name !in files) continue
                File(temp, entry.name).outputStream().use { input.copyTo(it) }
            }
        }
        if (files.any { !File(temp, it).exists() }) return false
        File(temp, LIBRARY).setReadOnly() // required for libraries that are not part of the APK
        target.deleteRecursively()
        return temp.renameTo(target)
    }
}
