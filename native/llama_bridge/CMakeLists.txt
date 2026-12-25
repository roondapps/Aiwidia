cmake_minimum_required(VERSION 3.20)
project(rondapps_llama_bridge LANGUAGES CXX)

add_library(rondapps_llama_bridge STATIC src/rondapps_llm.cpp)
target_include_directories(rondapps_llama_bridge PUBLIC include)
target_compile_features(rondapps_llama_bridge PUBLIC cxx_std_17)
target_compile_definitions(rondapps_llama_bridge PRIVATE RONDAPPS_LLM_BUILD)

if(MSVC)
    target_compile_options(rondapps_llama_bridge PRIVATE /W4 /WX)
else()
    target_compile_options(rondapps_llama_bridge PRIVATE -Wall -Wextra -Wpedantic -Werror)
endif()
