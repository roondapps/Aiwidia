#pragma once

#include <stddef.h>
#include <stdint.h>

#if defined(_WIN32)
  #if defined(RONDAPPS_AGENT_BUILD)
    #define RONDAPPS_AGENT_API __declspec(dllexport)
  #else
    #define RONDAPPS_AGENT_API __declspec(dllimport)
  #endif
#else
  #define RONDAPPS_AGENT_API
#endif

#ifdef __cplusplus
extern "C" {
#endif

// Returns the required output capacity including NUL, or a negative error code.
// Pass exact_manual_price_available as 0 or 1.
RONDAPPS_AGENT_API intptr_t rondapps_agent_evaluate_json(
    const char* message,
    uint8_t exact_manual_price_available,
    char* output,
    size_t output_capacity
);

RONDAPPS_AGENT_API uint32_t rondapps_agent_api_version(void);

#ifdef __cplusplus
}
#endif
