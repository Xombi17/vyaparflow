package com.example.voice

import android.content.Context
import android.os.Build
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.io.File
import java.net.URL
import javax.net.ssl.HttpsURLConnection

data class ShrutiSetupState(val message: String, val canSetup: Boolean = false, val ready: Boolean = false)

internal class ShrutiModelManager(context: Context, private val scope: CoroutineScope) {
    val engine = CactusShrutiNativeBridge()
    private val model = File(context.noBackupFilesDir, ShrutiArtifactManifest.MODEL_NAME)
    private val stateFlow = MutableStateFlow(ShrutiSetupState("Checking offline speech…"))
    val state = stateFlow.asStateFlow()
    private var setup: Job? = null

    fun prepare(allowDownload: Boolean = false) {
        if (setup?.isActive == true || stateFlow.value.ready) return
        setup = scope.launch(Dispatchers.IO) {
            if ("arm64-v8a" !in Build.SUPPORTED_ABIS || !engine.isNativeLibraryAvailable()) {
                stateFlow.value = ShrutiSetupState("Using Android speech. Offline Shruti requires an ARM64 voice build.")
                return@launch
            }

            try {
                if (!ShrutiArtifactManifest.verify(model)) {
                    if (!allowDownload) {
                        stateFlow.value = ShrutiSetupState("Enable offline Hindi and Hinglish speech", canSetup = true)
                        return@launch
                    }
                    stateFlow.value = ShrutiSetupState("Downloading the 29.5 MB offline speech model…")
                    withTimeout(120_000) { download() }
                }
                stateFlow.value = ShrutiSetupState("Preparing offline speech…")
                engine.loadModel(model.absolutePath, threads = 2).getOrThrow()
                stateFlow.value = ShrutiSetupState("Offline Hindi and Hinglish speech ready", ready = true)
            } catch (_: TimeoutCancellationException) {
                stateFlow.value = ShrutiSetupState("Model download timed out. Retry offline setup.", canSetup = true)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                stateFlow.value = ShrutiSetupState("Offline speech setup failed. Retry offline setup.", canSetup = true)
            }
        }
    }

    private suspend fun download() {
        val part = File.createTempFile("shruti-", ".part", model.parentFile)
        try {
            val connection = (URL(ShrutiArtifactManifest.MODEL_URL).openConnection() as HttpsURLConnection).apply {
                connectTimeout = 12_000
                readTimeout = 15_000
            }
            try {
                check(connection.responseCode == HttpsURLConnection.HTTP_OK)
                connection.inputStream.use { input ->
                    part.outputStream().buffered().use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var total = 0L
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read < 0) break
                            total += read
                            check(total <= ShrutiArtifactManifest.MODEL_BYTES)
                            output.write(buffer, 0, read)
                        }
                    }
                }
            } finally {
                connection.disconnect()
            }
            check(ShrutiArtifactManifest.verify(part))
            currentCoroutineContext().ensureActive()
            check(part.renameTo(model))
        } finally {
            part.delete()
        }
    }
}
