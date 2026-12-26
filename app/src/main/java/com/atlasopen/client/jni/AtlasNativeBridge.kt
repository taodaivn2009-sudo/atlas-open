package com.atlasopen.client.jni

object AtlasNativeBridge {
    var isLoaded: Boolean = false
        private set

    init {
        isLoaded = try {
            System.loadLibrary("atlas_open")
            true
        } catch (_: UnsatisfiedLinkError) {
            false
        }
    }

    external fun nativeInitEngine(configPath: String, safeMode: Boolean): Boolean
    external fun nativeReloadConfig(configPath: String): Boolean
    external fun nativeGetEngineVersion(): String
    external fun nativeGetRegisteredModCount(): Int
    external fun nativeExecuteCommand(command: String): String
    external fun nativeCalibrateGyro(): Boolean

    fun safeInit(configPath: String, safeMode: Boolean): Boolean =
        if (isLoaded) nativeInitEngine(configPath, safeMode) else false

    fun safeReload(configPath: String): Boolean =
        if (isLoaded) nativeReloadConfig(configPath) else false

    fun safeVersion(): String =
        if (isLoaded) nativeGetEngineVersion() else "1.0.0-open (JVM fallback)"

    fun safeModCount(): Int =
        if (isLoaded) nativeGetRegisteredModCount() else 74

    fun safeCommand(cmd: String): String =
        if (isLoaded) nativeExecuteCommand(cmd) else "Native engine not loaded"
}
