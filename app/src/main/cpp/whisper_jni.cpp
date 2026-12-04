#include <jni.h>
#include <string>
#include "whisper.h"

extern "C" {

JNIEXPORT jlong JNICALL
Java_com_example_ember_audio_transcription_WhisperContext_00024Companion_nativeLoad(
        JNIEnv *env, jobject thiz, jstring model_path) {
    const char *path = env->GetStringUTFChars(model_path, nullptr);
    struct whisper_context *ctx = whisper_init_from_file_with_params(path, whisper_context_default_params());
    env->ReleaseStringUTFChars(model_path, path);
    return reinterpret_cast<jlong>(ctx);
}

// Returns the transcript as UTF-8 bytes. (NewStringUTF expects Java's "modified UTF-8" and
// crashes on emoji / some non-English text, so Kotlin decodes the bytes instead.)
JNIEXPORT jbyteArray JNICALL
Java_com_example_ember_audio_transcription_WhisperContext_nativeTranscribe(
        JNIEnv *env, jobject thiz, jlong ptr, jfloatArray audio_data, jstring language) {
    std::string result;
    struct whisper_context *ctx = reinterpret_cast<struct whisper_context *>(ptr);

    if (ctx) {
        jfloat *audio = env->GetFloatArrayElements(audio_data, nullptr);
        jsize audio_len = env->GetArrayLength(audio_data);
        const char *lang = env->GetStringUTFChars(language, nullptr);

        whisper_full_params params = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
        params.print_progress = false;
        params.print_special = false;
        params.print_realtime = false;
        params.print_timestamps = false;
        params.translate = false;
        params.language = lang;          // "en": the bundled base.en model is English-only
        params.n_threads = 4;

        if (whisper_full(ctx, params, audio, audio_len) == 0) {
            int n_segments = whisper_full_n_segments(ctx);
            for (int i = 0; i < n_segments; ++i) {
                result += whisper_full_get_segment_text(ctx, i);
            }
        }

        env->ReleaseFloatArrayElements(audio_data, audio, JNI_ABORT);
        env->ReleaseStringUTFChars(language, lang);
    }

    jbyteArray bytes = env->NewByteArray(static_cast<jsize>(result.size()));
    env->SetByteArrayRegion(bytes, 0, static_cast<jsize>(result.size()),
                            reinterpret_cast<const jbyte *>(result.data()));
    return bytes;
}

JNIEXPORT void JNICALL
Java_com_example_ember_audio_transcription_WhisperContext_nativeFree(
        JNIEnv *env, jobject thiz, jlong ptr) {
    struct whisper_context *ctx = reinterpret_cast<struct whisper_context *>(ptr);
    if (ctx) {
        whisper_free(ctx);
    }
}

}
