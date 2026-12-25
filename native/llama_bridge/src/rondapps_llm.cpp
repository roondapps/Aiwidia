#include "rondapps_llm.h"

// Explicit backend stub. This is not a fake inference implementation.
extern "C" int rondapps_llm_initialize(const char* model_path) {
    (void)model_path;
    return -100;
}

extern "C" int rondapps_llm_generate(const char* prompt, char* output, std::size_t output_capacity) {
    (void)prompt;
    if (output != nullptr && output_capacity > 0) {
        output[0] = '\0';
    }
    return -100;
}

extern "C" void rondapps_llm_shutdown(void) {
}
