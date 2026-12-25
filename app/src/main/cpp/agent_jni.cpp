#include <jni.h>
#include <cstdint>
#include <string>
#include <vector>
#include "rondapps_agent.h"
#include "rondapps_llm.h"

extern "C" JNIEXPORT jstring JNICALL
Java_com_roondapps_aiagent_AgentCoreNative_nativeEvaluateJson(
    JNIEnv* env,
    jobject /* thiz */,
    jstring message,
    jboolean exact_manual_price_available
) {
    if (message == nullptr) {
        return env->NewStringUTF("{\"error\":\"Pesan kosong\"}");
    }

    const char* input = env->GetStringUTFChars(message, nullptr);
    if (input == nullptr) {
        return env->NewStringUTF("{\"error\":\"Gagal membaca pesan\"}");
    }

    const intptr_t required = rondapps_agent_evaluate_json(
        input,
        exact_manual_price_available == JNI_TRUE ? 1 : 0,
        nullptr,
        0
    );

    if (required <= 0 || required > 65536) {
        env->ReleaseStringUTFChars(message, input);
        return env->NewStringUTF("{\"error\":\"Rust Agent Core gagal memproses pesan\"}");
    }

    std::vector<char> output(static_cast<size_t>(required), '\0');
    const intptr_t written = rondapps_agent_evaluate_json(
        input,
        exact_manual_price_available == JNI_TRUE ? 1 : 0,
        output.data(),
        output.size()
    );
    env->ReleaseStringUTFChars(message, input);

    if (written <= 0 || written > required) {
        return env->NewStringUTF("{\"error\":\"Buffer hasil tidak valid\"}");
    }
    return env->NewStringUTF(output.data());
}

extern "C" JNIEXPORT jint JNICALL
Java_com_roondapps_aiagent_AgentCoreNative_nativeInitializeLocalModel(
    JNIEnv* env, jobject /* thiz */, jstring model_path
) {
    if (model_path == nullptr) return -1;
    const char* path = env->GetStringUTFChars(model_path, nullptr);
    if (path == nullptr) return -1;
    const int result = rondapps_llm_initialize(path);
    env->ReleaseStringUTFChars(model_path, path);
    return static_cast<jint>(result);
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_roondapps_aiagent_AgentCoreNative_nativeGenerateLocal(
    JNIEnv* env, jobject /* thiz */, jstring prompt
) {
    if (prompt == nullptr) return env->NewStringUTF("Prompt kosong.");
    const char* input = env->GetStringUTFChars(prompt, nullptr);
    if (input == nullptr) return env->NewStringUTF("Gagal membaca prompt.");
    std::vector<char> output(256 * 1024, '\0');
    const int result = rondapps_llm_generate(input, output.data(), output.size());
    env->ReleaseStringUTFChars(prompt, input);
    if (result == 0) return env->NewStringUTF(output.data());
    const char* error = "Inferensi lokal gagal.";
    switch (result) {
        case -2: error = "Model belum dimuat. Pilih file GGUF terlebih dahulu."; break;
        case -3: error = "Prompt terlalu panjang (maksimum 64 KB)."; break;
        case -4: error = "Prompt melebihi kapasitas konteks model."; break;
        case -5: error = "Mesin model gagal memproses prompt."; break;
        case -7: error = "Jawaban melebihi kapasitas buffer."; break;
        case -8: error = "Model tidak menghasilkan teks."; break;
        case -9: error = "Template percakapan model GGUF tidak didukung oleh runtime ini."; break;
        default: break;
    }
    return env->NewStringUTF(error);
}

extern "C" JNIEXPORT void JNICALL
Java_com_roondapps_aiagent_AgentCoreNative_nativeShutdownLocalModel(
    JNIEnv* /* env */, jobject /* thiz */
) {
    rondapps_llm_shutdown();
}
