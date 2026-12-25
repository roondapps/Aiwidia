#pragma once
#include <cstddef>

#if defined(_WIN32)
  #if defined(RONDAPPS_LLM_BUILD)
    #define RONDAPPS_LLM_API __declspec(dllexport)
  #else
    #define RONDAPPS_LLM_API __declspec(dllimport)
  #endif
#else
  #define RONDAPPS_LLM_API
#endif

#ifdef __cplusplus
extern "C" {
#endif

// Initializes a local GGUF model, generates text, and releases native resources.
RONDAPPS_LLM_API int rondapps_llm_initialize(const char* model_path);
RONDAPPS_LLM_API int rondapps_llm_generate(const char* prompt, char* output, std::size_t output_capacity);
RONDAPPS_LLM_API void rondapps_llm_shutdown(void);

#ifdef __cplusplus
}
#endif
