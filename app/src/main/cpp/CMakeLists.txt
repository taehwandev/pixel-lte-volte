# Based on Pixel-Tailor-CN/TensorIMS (Apache-2.0). Modified for Pixel LTE-VoLTE.
cmake_minimum_required(VERSION 3.22.1)
project(pixellte_starter LANGUAGES CXX)

add_executable(pixellte_starter native_starter.cpp)
set_target_properties(pixellte_starter PROPERTIES
    OUTPUT_NAME "pixellte_starter"
    PREFIX "lib"
    SUFFIX ".so"
    RUNTIME_OUTPUT_DIRECTORY "${CMAKE_LIBRARY_OUTPUT_DIRECTORY}"
    CXX_STANDARD 17
    CXX_STANDARD_REQUIRED YES
)
target_compile_options(pixellte_starter PRIVATE -Wall -Wextra -Werror)

if(ANDROID_ABI STREQUAL "arm64-v8a")
    set(PIXELLTE_INSTALL_ISA "arm64")
elseif(ANDROID_ABI STREQUAL "x86_64")
    set(PIXELLTE_INSTALL_ISA "x86_64")
else()
    message(FATAL_ERROR "Unsupported native starter ABI: ${ANDROID_ABI}")
endif()
target_compile_definitions(pixellte_starter PRIVATE INSTALL_ISA="${PIXELLTE_INSTALL_ISA}")
