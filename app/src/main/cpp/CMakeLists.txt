cmake_minimum_required(VERSION 3.22.1)
project(rondapps_agent_jni LANGUAGES C CXX)

add_subdirectory(
    "${CMAKE_CURRENT_LIST_DIR}/../../../../native/llama_bridge"
    "${CMAKE_CURRENT_BINARY_DIR}/llama_bridge"
)

add_library(rondapps_agent_core SHARED IMPORTED)
set_target_properties(rondapps_agent_core PROPERTIES
    IMPORTED_LOCATION "${CMAKE_CURRENT_LIST_DIR}/../jniLibs/arm64-v8a/librondapps_agent_core.so"
    IMPORTED_NO_SONAME TRUE
)

add_library(rondapps_agent_jni SHARED agent_jni.cpp)
target_compile_features(rondapps_agent_jni PRIVATE cxx_std_17)
if(ANDROID)
    target_link_options(rondapps_agent_jni PRIVATE "-Wl,-rpath,$ORIGIN")
endif()
target_include_directories(rondapps_agent_jni PRIVATE
    "${CMAKE_CURRENT_LIST_DIR}/../../../../native/rust_agent/include"
    "${CMAKE_CURRENT_LIST_DIR}/../../../../native/llama_bridge/include"
)
find_library(android_log log)
target_link_libraries(rondapps_agent_jni PRIVATE
    rondapps_agent_core
    rondapps_llama_bridge
    ${android_log}
)
