cmake_minimum_required(VERSION 3.22.1)
project(atlas_open LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Core C++ engine (platform-independent logic)
set(ATLAS_CORE_SOURCES
    core/ConfigManager.cpp
    core/ModRegistry.cpp
    core/CommandManager.cpp
    core/HookManager.cpp
    mods/CoreMods.cpp
    render/HudRenderer.cpp
)

if(ANDROID)
    find_library(log-lib log)
    find_library(android-lib android)
    find_library(egl-lib EGL)
    find_library(gles3-lib GLESv3)

    add_library(atlas_open SHARED
        ${ATLAS_CORE_SOURCES}
        jni/AtlasJni.cpp
    )

    target_include_directories(atlas_open PUBLIC ${CMAKE_CURRENT_SOURCE_DIR})
    target_link_libraries(atlas_open
        ${log-lib}
        ${android-lib}
        ${egl-lib}
        ${gles3-lib}
        dl
    )

    add_library(loader_open SHARED
        loader/LoaderMain.cpp
    )

    target_include_directories(loader_open PUBLIC ${CMAKE_CURRENT_SOURCE_DIR})
    target_link_libraries(loader_open
        atlas_open
        ${log-lib}
        ${android-lib}
        dl
    )
else()
    # Host library for local unit testing on Linux/Termux
    add_library(atlas_open_core STATIC ${ATLAS_CORE_SOURCES})
    target_include_directories(atlas_open_core PUBLIC ${CMAKE_CURRENT_SOURCE_DIR})
endif()
