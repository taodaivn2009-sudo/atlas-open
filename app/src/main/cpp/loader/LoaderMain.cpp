#include <android/log.h>
#include <android/native_activity.h>
#include <dlfcn.h>
#include <jni.h>
#include <string>

#include "../core/HookManager.hpp"
#include "../core/ModRegistry.hpp"

#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, "AtlasLoader", __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, "AtlasLoader", __VA_ARGS__)

namespace {
std::string gMcNativeDir;
std::string gConfigPath;
bool gSafeMode = false;
void* gMinecraftHandle = nullptr;
}

extern "C" {

JNIEXPORT void JNICALL
Java_com_atlasopen_client_launcher_AtlasGameActivity_nativeConfigureLoader(
    JNIEnv* env, jobject /*thiz*/, jstring mcNativeDir, jstring configPath, jboolean safeMode) {
    const char* dir = env->GetStringUTFChars(mcNativeDir, nullptr);
    const char* cfg = env->GetStringUTFChars(configPath, nullptr);
    gMcNativeDir = dir ? dir : "";
    gConfigPath = cfg ? cfg : "";
    gSafeMode = (safeMode == JNI_TRUE);
    env->ReleaseStringUTFChars(mcNativeDir, dir);
    env->ReleaseStringUTFChars(configPath, cfg);
    LOGI("Configured loader: mcNativeDir=%s safeMode=%d", gMcNativeDir.c_str(), gSafeMode ? 1 : 0);
}

JNIEXPORT void ANativeActivity_onCreate(
    ANativeActivity* activity, void* savedState, size_t savedStateSize) {
    atlas::ModRegistry::instance().registerAllDefaultMods();
    atlas::HookManager::instance().setSafeMode(gSafeMode);

    if (gMcNativeDir.empty()) {
        LOGE("Minecraft native library directory not provided.");
        return;
    }

    const std::string libPath = gMcNativeDir + "/libminecraftpe.so";
    gMinecraftHandle = dlopen(libPath.c_str(), RTLD_NOW | RTLD_GLOBAL);
    if (!gMinecraftHandle) {
        LOGE("Failed to dlopen %s: %s", libPath.c_str(), dlerror());
        return;
    }

    atlas::HookManager::instance().attachMinecraftLibrary(gMinecraftHandle);
    atlas::HookManager::instance().installCoreHooks();

    using OnCreateFn = void (*)(ANativeActivity*, void*, size_t);
    auto mcOnCreate = reinterpret_cast<OnCreateFn>(dlsym(gMinecraftHandle, "ANativeActivity_onCreate"));
    if (!mcOnCreate) {
        LOGE("ANativeActivity_onCreate not found in libminecraftpe.so");
        return;
    }

    LOGI("Handing control to Minecraft Bedrock with Atlas Open attached.");
    mcOnCreate(activity, savedState, savedStateSize);
}

} // extern "C"
