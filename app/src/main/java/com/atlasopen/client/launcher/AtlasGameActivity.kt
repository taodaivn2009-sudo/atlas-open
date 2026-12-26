package com.atlasopen.client.launcher

import android.app.NativeActivity
import android.os.Bundle
import android.view.WindowManager
import com.atlasopen.client.jni.AtlasNativeBridge

/**
 * NativeActivity host that bootstraps libloader_open.so + libatlas_open.so
 * and loads Minecraft Bedrock's libminecraftpe.so into the process.
 */
class AtlasGameActivity : NativeActivity() {

    companion object {
        const val EXTRA_CONFIG_PATH = "atlas_config_path"
        const val EXTRA_MC_NATIVE_DIR = "mc_native_dir"
        const val EXTRA_MC_APK_PATH = "mc_apk_path"
        const val EXTRA_SAFE_MODE = "atlas_safe_mode"

        init {
            runCatching { System.loadLibrary("atlas_open") }
            runCatching { System.loadLibrary("loader_open") }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val configPath = intent.getStringExtra(EXTRA_CONFIG_PATH).orEmpty()
        val safeMode = intent.getBooleanExtra(EXTRA_SAFE_MODE, false)
        val mcNativeDir = intent.getStringExtra(EXTRA_MC_NATIVE_DIR).orEmpty()

        if (configPath.isNotEmpty()) {
            AtlasNativeBridge.safeInit(configPath, safeMode)
        }
        nativeConfigureLoader(mcNativeDir, configPath, safeMode)

        super.onCreate(savedInstanceState)
    }

    private external fun nativeConfigureLoader(
        mcNativeDir: String,
        configPath: String,
        safeMode: Boolean
    )
}
