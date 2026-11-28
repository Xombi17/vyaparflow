package com.example.voice

import java.io.File
import java.security.MessageDigest

internal object ShrutiArtifactManifest {
    const val MODEL_NAME = "shruti.cact"
    const val MODEL_BYTES = 29_546_527L
    const val MODEL_URL = "https://huggingface.co/udgamlabs/Shruti/resolve/" +
        "11f26f7ccdc0324d623937601fe497efceca6e6e/shruti.cact"
    private const val SHA256 = "b189e954aaed4a9fd41acbad3ac05e486381e96325b22a4c695b9ea5153d7065"

    fun verify(file: File): Boolean {
        if (!file.isFile || file.length() != MODEL_BYTES) return false
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) } == SHA256
    }
}
