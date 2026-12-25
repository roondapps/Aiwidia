#include <jni.h>
#include <cstdint>
#include <string>
#include <vector>
#include "rondapps_agent.h"

extern "C" JNIEXPORT jstring JNICALL
Java_com_roondapps_aiagent_AgentCoreNative_evaluateJson(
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
