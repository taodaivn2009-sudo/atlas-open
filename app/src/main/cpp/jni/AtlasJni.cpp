#include <jni.h>
#include <android/log.h>
#include <string>

#include "../core/ConfigManager.hpp"
#include "../core/ModRegistry.hpp"
#include "../core/HookManager.hpp"
#include "../core/CommandManager.hpp"

#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, "AtlasOpen", __VA_ARGS__)

namespace {
atlas::ConfigManager gConfig;
}

extern "C" {

JNIEXPORT jboolean JNICALL
Java_com_atlasopen_client_jni_AtlasNativeBridge_nativeInitEngine(
    JNIEnv* env, jobject /*thiz*/, jstring configPath, jboolean safeMode) {
    const char* rawPath = env->GetStringUTFChars(configPath, nullptr);
    std::string path = rawPath ? rawPath : "";
    env->ReleaseStringUTFChars(configPath, rawPath);

    atlas::ModRegistry::instance().registerAllDefaultMods();
    atlas::HookManager::instance().setSafeMode(safeMode == JNI_TRUE);

    bool ok = gConfig.loadFromFile(path);
    if (ok) {
        atlas::ModRegistry::instance().applyConfig(gConfig);
    }
    LOGI("Atlas Open engine initialized. Mods=%zu SafeMode=%d",
         atlas::ModRegistry::instance().count(), safeMode == JNI_TRUE ? 1 : 0);
    return JNI_TRUE;
}

JNIEXPORT jboolean JNICALL
Java_com_atlasopen_client_jni_AtlasNativeBridge_nativeReloadConfig(
    JNIEnv* env, jobject /*thiz*/, jstring configPath) {
    const char* rawPath = env->GetStringUTFChars(configPath, nullptr);
    std::string path = rawPath ? rawPath : "";
    env->ReleaseStringUTFChars(configPath, rawPath);

    bool ok = gConfig.loadFromFile(path);
    if (ok) {
        atlas::ModRegistry::instance().applyConfig(gConfig);
    }
    return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jstring JNICALL
Java_com_atlasopen_client_jni_AtlasNativeBridge_nativeGetEngineVersion(
    JNIEnv* env, jobject /*thiz*/) {
    return env->NewStringUTF("1.0.0-open");
}

JNIEXPORT jint JNICALL
Java_com_atlasopen_client_jni_AtlasNativeBridge_nativeGetRegisteredModCount(
    JNIEnv* /*env*/, jobject /*thiz*/) {
    atlas::ModRegistry::instance().registerAllDefaultMods();
    return static_cast<jint>(atlas::ModRegistry::instance().count());
}

JNIEXPORT jstring JNICALL
Java_com_atlasopen_client_jni_AtlasNativeBridge_nativeExecuteCommand(
    JNIEnv* env, jobject /*thiz*/, jstring command) {
    const char* rawCmd = env->GetStringUTFChars(command, nullptr);
    std::string cmd = rawCmd ? rawCmd : "";
    env->ReleaseStringUTFChars(command, rawCmd);

    std::string reply = atlas::CommandManager::instance().execute(cmd);
    return env->NewStringUTF(reply.c_str());
}

JNIEXPORT jboolean JNICALL
Java_com_atlasopen_client_jni_AtlasNativeBridge_nativeCalibrateGyro(
    JNIEnv* /*env*/, jobject /*thiz*/) {
    LOGI("Gyro bias reset.");
    return JNI_TRUE;
}

} // extern "C"
