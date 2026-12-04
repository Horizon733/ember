cmake_minimum_required(VERSION 3.22.1)
project("whisper-android")

# Disable whisper.cpp's optional builds — we only want the core library
set(WHISPER_BUILD_TESTS    OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_SERVER   OFF CACHE BOOL "" FORCE)
set(WHISPER_SDL2           OFF CACHE BOOL "" FORCE)
set(WHISPER_CURL           OFF CACHE BOOL "" FORCE)
set(BUILD_SHARED_LIBS      OFF CACHE BOOL "" FORCE)
# No OpenMP: it would ship the NDK's libomp.so, which isn't 16 KB-aligned (Play rejects that).
# ggml then uses its own thread pool instead.
set(GGML_OPENMP            OFF CACHE BOOL "" FORCE)

# Let whisper.cpp build itself as a sub-project
add_subdirectory(whisper)

# Your JNI bridge — only your file
add_library(whisper-android SHARED
    whisper_jni.cpp
)

# Link against whisper's library target
find_library(log-lib log)
target_link_libraries(whisper-android
    whisper
    ${log-lib}
)

# Optimizations for the JNI bridge
target_compile_options(whisper-android PRIVATE
    -O3
    -fvisibility=hidden
)

# Google Play requires 16 KB page alignment for native libraries (Android 15+ devices
# can use 16 KB memory pages). NDK r28+ does this by default; NDK 26 needs the flag.
target_link_options(whisper-android PRIVATE "-Wl,-z,max-page-size=16384")