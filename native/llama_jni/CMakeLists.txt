cmake_minimum_required(VERSION 3.22)
project(sprachweg_llama_jni LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_POSITION_INDEPENDENT_CODE ON)

if(NOT DEFINED LLAMA_CPP_DIR)
    set(LLAMA_CPP_DIR "${CMAKE_CURRENT_SOURCE_DIR}/../../third_party/llama.cpp")
endif()

if(NOT EXISTS "${LLAMA_CPP_DIR}/CMakeLists.txt")
    message(FATAL_ERROR "llama.cpp not found at LLAMA_CPP_DIR=${LLAMA_CPP_DIR}. Run scripts/build-llama-android.sh or clone https://github.com/ggml-org/llama.cpp.git.")
endif()

# Build llama/ggml as static archives and link them into one self-contained libsprachweg_llama.so
# (avoids Android APK packaging issues with versioned .so.0 symlinks and missing libomp.so).
set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_TOOLS OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_SERVER OFF CACHE BOOL "" FORCE)
set(LLAMA_CURL OFF CACHE BOOL "" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
set(GGML_NATIVE OFF CACHE BOOL "" FORCE)

add_subdirectory("${LLAMA_CPP_DIR}" "${CMAKE_CURRENT_BINARY_DIR}/llama_cpp_build")

add_library(sprachweg_llama SHARED
    sprachweg_llama_jni.cpp
)

target_include_directories(sprachweg_llama PRIVATE
    "${LLAMA_CPP_DIR}/include"
    "${LLAMA_CPP_DIR}/ggml/include"
)

find_library(log-lib log)

target_link_libraries(sprachweg_llama PRIVATE
    llama
    ggml
    ${log-lib}
)

# 16 KB page-size alignment for Android 15+ compliance.
target_link_options(sprachweg_llama PRIVATE
    "-Wl,-z,max-page-size=16384"
)
