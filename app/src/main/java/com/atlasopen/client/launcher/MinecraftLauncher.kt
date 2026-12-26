package com.atlasopen.client.launcher

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.atlasopen.client.model.ShaderPackInfo
import com.atlasopen.client.model.SkinPackInfo
import java.io.File

data class MinecraftInstallInfo(
    val installed: Boolean,
    val versionName: String = "",
    val versionCode: Long = 0L,
    val nativeLibraryDir: String = "",
    val sourceApkDir: String = "",
    val supportsArm64: Boolean = false
)

object MinecraftLauncher {
    const val MINECRAFT_PACKAGE = "com.mojang.minecraftpe"

    fun detectMinecraft(context: Context): MinecraftInstallInfo {
        return try {
            val pm = context.packageManager
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(MINECRAFT_PACKAGE, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(MINECRAFT_PACKAGE, 0)
            }
            val appInfo = pkgInfo.applicationInfo
            val nativeDir = appInfo?.nativeLibraryDir.orEmpty()
            val libMc = File(nativeDir, "libminecraftpe.so")
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode.toLong()
            }
            MinecraftInstallInfo(
                installed = true,
                versionName = pkgInfo.versionName ?: "Unknown",
                versionCode = versionCode,
                nativeLibraryDir = nativeDir,
                sourceApkDir = appInfo?.sourceDir.orEmpty(),
                supportsArm64 = libMc.exists() || nativeDir.contains("arm64")
            )
        } catch (_: Exception) {
            MinecraftInstallInfo(installed = false)
        }
    }

    fun launchWithAtlas(
        context: Context,
        configPath: String,
        safeMode: Boolean,
        mcInfo: MinecraftInstallInfo
    ): Result<Unit> = runCatching {
        require(mcInfo.installed) { "Minecraft Bedrock (com.mojang.minecraftpe) is not installed." }

        val intent = Intent(context, AtlasGameActivity::class.java).apply {
            putExtra(AtlasGameActivity.EXTRA_CONFIG_PATH, configPath)
            putExtra(AtlasGameActivity.EXTRA_MC_NATIVE_DIR, mcInfo.nativeLibraryDir)
            putExtra(AtlasGameActivity.EXTRA_MC_APK_PATH, mcInfo.sourceApkDir)
            putExtra(AtlasGameActivity.EXTRA_SAFE_MODE, safeMode)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun scanShaderPacks(context: Context): List<ShaderPackInfo> {
        val packsDir = File(
            context.getExternalFilesDir(null)?.parentFile?.parentFile,
            "$MINECRAFT_PACKAGE/files/games/com.mojang/resource_packs"
        )
        if (!packsDir.exists() || !packsDir.isDirectory) return emptyList()

        return packsDir.listFiles()?.mapNotNull { dir ->
            if (!dir.isDirectory) return@mapNotNull null
            val materials = dir.walkTopDown().count { it.name.endsWith(".material.bin") }
            if (materials == 0) return@mapNotNull null
            ShaderPackInfo(
                name = dir.name,
                version = "1.0",
                materialCount = materials,
                status = "working"
            )
        }.orEmpty()
    }

    fun scanSkinPacks(context: Context, geometryEnabled: Boolean): List<SkinPackInfo> {
        val packsDir = File(
            context.getExternalFilesDir(null)?.parentFile?.parentFile,
            "$MINECRAFT_PACKAGE/files/games/com.mojang/skin_packs"
        )
        if (!packsDir.exists() || !packsDir.isDirectory) return emptyList()

        return packsDir.listFiles()?.mapNotNull { dir ->
            if (!dir.isDirectory) return@mapNotNull null
            val skinsFile = File(dir, "skins.json")
            val geomFile = File(dir, "geometry.json")
            val skinCount = dir.listFiles()?.count { it.extension.equals("png", true) } ?: 0
            if (!skinsFile.exists() && skinCount == 0) return@mapNotNull null
            SkinPackInfo(
                name = dir.name,
                version = "1.0",
                skinCount = skinCount.coerceAtLeast(1),
                customGeometryCount = if (geomFile.exists()) skinCount.coerceAtLeast(1) else 0,
                geometryEnabled = geometryEnabled
            )
        }.orEmpty()
    }
}
