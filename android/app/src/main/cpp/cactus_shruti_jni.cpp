#include <jni.h>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <mutex>
#include <string>
#include <utility>
#include <vector>

#include "cactus.h"

namespace {

constexpr int kOutBufferBytes = 1 << 20; // 1 MiB JSON output buffer (matches upstream transcribe.c)
constexpr int kMaxSamples = 16000 * 20;  // 20 s bounded at 16 kHz mono
constexpr long kShrutiModelBytes = 29546527;
constexpr long kNeedle3ModelBytes = 35335380;
std::mutex g_cactus_mutex;
std::vector<unsigned char> g_model_bytes;

} // namespace

extern "C" {

JNIEXPORT jint JNICALL
Java_com_example_voice_CactusShrutiNativeBridge_nativeLoadModelFromPath(
    JNIEnv* env,
    jobject /* thiz */,
    jstring jModelPath,
    jint threads) {
    if (jModelPath == nullptr) {
        return -1;
    }

    const char* pathChars = env->GetStringUTFChars(jModelPath, nullptr);
    if (pathChars == nullptr) {
        return -2;
    }
    std::string modelPath(pathChars);
    env->ReleaseStringUTFChars(jModelPath, pathChars);

    std::lock_guard<std::mutex> lock(g_cactus_mutex);

    FILE* file = std::fopen(modelPath.c_str(), "rb");
    if (!file) {
        return -3;
    }

    if (std::fseek(file, 0, SEEK_END) != 0) {
        std::fclose(file);
        return -4;
    }
    const long fileSize = std::ftell(file);
    if (fileSize <= 0) {
        std::fclose(file);
        return -5;
    }
    std::rewind(file);

    std::vector<unsigned char> buffer(static_cast<size_t>(fileSize));
    const size_t bytesRead = std::fread(buffer.data(), 1, buffer.size(), file);
    std::fclose(file);
    if (bytesRead != buffer.size()) {
        return -6;
    }

    if (threads > 0) {
        cactus_set_threads(static_cast<int>(threads));
    }
    g_model_bytes = std::move(buffer);
    return cactus_load(g_model_bytes.data(), g_model_bytes.size());
}

JNIEXPORT jboolean JNICALL
Java_com_example_voice_CactusShrutiNativeBridge_nativeHasSpeechModel(
    JNIEnv* /* env */,
    jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(g_cactus_mutex);
    return (cactus_models() & CACTUS_SPEECH) != 0 ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_com_example_voice_CactusShrutiNativeBridge_nativeHasTextModel(
    JNIEnv* /* env */,
    jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(g_cactus_mutex);
    return (cactus_models() & CACTUS_TEXT) != 0 ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jint JNICALL
Java_com_example_voice_CactusShrutiNativeBridge_nativeInitNeedle(
    JNIEnv* env,
    jobject /* thiz */,
    jstring jSystemPrompt,
    jstring jToolsJson) {
    if (jSystemPrompt == nullptr || jToolsJson == nullptr) {
        return -1;
    }
    const char* sysChars = env->GetStringUTFChars(jSystemPrompt, nullptr);
    const char* toolsChars = env->GetStringUTFChars(jToolsJson, nullptr);
    std::string sysPrompt(sysChars ? sysChars : "");
    std::string toolsJson(toolsChars ? toolsChars : "");
    if (sysChars) env->ReleaseStringUTFChars(jSystemPrompt, sysChars);
    if (toolsChars) env->ReleaseStringUTFChars(jToolsJson, toolsChars);

    std::lock_guard<std::mutex> lock(g_cactus_mutex);
    if ((cactus_models() & CACTUS_TEXT) == 0) {
        return -2;
    }
    return cactus_init(sysPrompt.c_str(), toolsJson.c_str(), nullptr);
}

JNIEXPORT jbyteArray JNICALL
Java_com_example_voice_CactusShrutiNativeBridge_nativeCompleteNeedle(
    JNIEnv* env,
    jobject /* thiz */,
    jstring jInput,
    jint maxTokens) {
    if (jInput == nullptr) {
        return nullptr;
    }
    const char* inputChars = env->GetStringUTFChars(jInput, nullptr);
    std::string inputStr(inputChars ? inputChars : "");
    if (inputChars) env->ReleaseStringUTFChars(jInput, inputChars);

    std::lock_guard<std::mutex> lock(g_cactus_mutex);
    if ((cactus_models() & CACTUS_TEXT) == 0) {
        return nullptr;
    }

    std::vector<char> out(kOutBufferBytes, '\0');
    const int rc = cactus_complete(
        inputStr.c_str(),
        nullptr,
        0,
        maxTokens > 0 ? maxTokens : 256,
        out.data(),
        static_cast<int>(out.size())
    );
    if (rc < 0) {
        return nullptr;
    }
    out.back() = '\0';
    const auto encodedSize = static_cast<jsize>(std::strlen(out.data()));
    jbyteArray result = env->NewByteArray(encodedSize);
    if (result != nullptr) {
        env->SetByteArrayRegion(result, 0, encodedSize, reinterpret_cast<const jbyte*>(out.data()));
    }
    return result;
}

JNIEXPORT jbyteArray JNICALL
Java_com_example_voice_CactusShrutiNativeBridge_nativeTranscribePcm16(
    JNIEnv* env,
    jobject /* thiz */,
    jshortArray jPcm16,
    jstring jLanguage,
    jstring jKeywords) {
    if (jPcm16 == nullptr) {
        return nullptr;
    }

    const jsize length = env->GetArrayLength(jPcm16);
    if (length <= 0 || length > kMaxSamples) {
        return nullptr;
    }

    std::vector<float> pcmFloat(static_cast<size_t>(length));
    jshort* rawSamples = env->GetShortArrayElements(jPcm16, nullptr);
    if (rawSamples == nullptr) {
        return nullptr;
    }
    for (jsize i = 0; i < length; ++i) {
        pcmFloat[static_cast<size_t>(i)] = static_cast<float>(rawSamples[i]) / 32768.0f;
    }
    env->ReleaseShortArrayElements(jPcm16, rawSamples, JNI_ABORT);

    std::string languageStr;
    const char* languagePtr = nullptr;
    if (jLanguage != nullptr) {
        const char* chars = env->GetStringUTFChars(jLanguage, nullptr);
        if (chars != nullptr) {
            if (chars[0] != '\0') {
                languageStr.assign(chars);
                languagePtr = languageStr.c_str();
            }
            env->ReleaseStringUTFChars(jLanguage, chars);
        }
    }

    std::string keywordsStr;
    const char* keywordsPtr = nullptr;
    if (jKeywords != nullptr) {
        const char* chars = env->GetStringUTFChars(jKeywords, nullptr);
        if (chars != nullptr) {
            if (chars[0] != '\0') {
                keywordsStr.assign(chars);
                keywordsPtr = keywordsStr.c_str();
            }
            env->ReleaseStringUTFChars(jKeywords, chars);
        }
    }

    std::lock_guard<std::mutex> lock(g_cactus_mutex);
    if ((cactus_models() & CACTUS_SPEECH) == 0) {
        return nullptr;
    }

    std::vector<char> out(kOutBufferBytes, '\0');
    const int rc = cactus_transcribe(
        pcmFloat.data(),
        static_cast<int>(pcmFloat.size()),
        languagePtr,
        keywordsPtr,
        0,
        out.data(),
        static_cast<int>(out.size())
    );
    if (rc < 0) {
        return nullptr;
    }
    out.back() = '\0';
    const auto encodedSize = static_cast<jsize>(std::strlen(out.data()));
    jbyteArray result = env->NewByteArray(encodedSize);
    if (result != nullptr) {
        env->SetByteArrayRegion(result, 0, encodedSize, reinterpret_cast<const jbyte*>(out.data()));
    }
    return result;
}

JNIEXPORT jstring JNICALL
Java_com_example_voice_CactusShrutiNativeBridge_nativeLastError(
    JNIEnv* env,
    jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(g_cactus_mutex);
    const char* err = cactus_last_error();
    return env->NewStringUTF(err != nullptr ? err : "");
}

} // extern "C"
