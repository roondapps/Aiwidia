cmake_minimum_required(VERSION 3.20)
project(rondapps_llama_bridge LANGUAGES C CXX)

include(FetchContent)

# Pin upstream llama.cpp so CI and local builds use the same API and source.
set(LLAMA_CPP_REVISION "237d04487aef89b40e1b564bda5843308ac71b48" CACHE STRING "Pinned llama.cpp revision")
set(LLAMA_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_SERVER OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_TOOLS OFF CACHE BOOL "" FORCE)
set(LLAMA_CURL OFF CACHE BOOL "" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
set(GGML_NATIVE OFF CACHE BOOL "" FORCE)
set(GGML_CPU_ALL_VARIANTS OFF CACHE BOOL "" FORCE)
set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)

FetchContent_Declare(llama_cpp
    GIT_REPOSITORY https://github.com/ggml-org/llama.cpp.git
    GIT_TAG ${LLAMA_CPP_REVISION}
    GIT_SHALLOW FALSE
)
FetchContent_MakeAvailable(llama_cpp)

add_library(rondapps_llama_bridge STATIC src/rondapps_llm.cpp)
target_include_directories(rondapps_llama_bridge PUBLIC include)
target_compile_features(rondapps_llama_bridge PUBLIC cxx_std_17)
target_compile_definitions(rondapps_llama_bridge PRIVATE RONDAPPS_LLM_BUILD)
target_link_libraries(rondapps_llama_bridge PUBLIC llama)

if(MSVC)
    target_compile_options(rondapps_llama_bridge PRIVATE /W4 /WX /wd4996)
else()
    target_compile_options(rondapps_llama_bridge PRIVATE -Wall -Wextra -Wpedantic -Werror -Wno-deprecated-declarations)
endif()

# Windows desktop JNA entry point. Android links the static target into its JNI .so.
if(WIN32)
    add_library(rondapps_llm_native SHARED src/rondapps_llm.cpp)
    target_include_directories(rondapps_llm_native PUBLIC include)
    target_compile_features(rondapps_llm_native PUBLIC cxx_std_17)
    target_compile_definitions(rondapps_llm_native PRIVATE RONDAPPS_LLM_BUILD)
    target_link_libraries(rondapps_llm_native PRIVATE llama)
    if(MSVC)
        target_compile_options(rondapps_llm_native PRIVATE /W4 /wd4996)
    else()
        target_compile_options(rondapps_llm_native PRIVATE -Wall -Wextra -Wpedantic -Wno-deprecated-declarations)
    endif()
endif()
