package com.atlasopen.client.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.atlasopen.client.model.ShaderPackInfo
import com.atlasopen.client.model.SkinPackInfo
import com.atlasopen.client.overlay.AtlasOverlayService
import java.io.File

data class MinecraftInstallInfo(
    val installed: Boolean,
    val packageName: String = MinecraftLauncher.MINECRAFT_PACKAGE,
    val versionName: String = "",
    val versionCode: Long = 0L,
    val nativeLibraryDir: String = "",
    val sourceApkDir: String = "",
    val supportsArm64: Boolean = false
)

object MinecraftLauncher {
    const val MINECRAFT_PACKAGE = "com.mojang.minecraftpe"
    private val CANDIDATE_PACKAGES = listOf(
        "com.mojang.minecraftpe",
        "com.mojang.minecraftpe.beta",
        "com.mojang.minecraftpe.preview"
    )

    fun hasOverlayPermission(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun requestOverlayPermission(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun detectMinecraft(context: Context): MinecraftInstallInfo {
        val pm = context.packageManager
        for (pkg in CANDIDATE_PACKAGES) {
            try {
                val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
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
                return MinecraftInstallInfo(
                    installed = true,
                    packageName = pkg,
                    versionName = pkgInfo.versionName ?: "Unknown",
                    versionCode = versionCode,
                    nativeLibraryDir = nativeDir,
                    sourceApkDir = appInfo?.sourceDir.orEmpty(),
                    supportsArm64 = libMc.exists() || nativeDir.contains("arm64")
                )
            } catch (_: Exception) {
                // Try next package
            }
        }
        return MinecraftInstallInfo(installed = false)
    }

    /**
     * Launches Minecraft Bedrock reliably via Android PackageManager + starts the Atlas Open
     * floating in-game HUD/Menu overlay if overlay permission is granted.
     */
    fun launchWithAtlas(
        context: Context,
        configPath: String,
        safeMode: Boolean,
        mcInfo: MinecraftInstallInfo
    ): Result<Unit> = runCatching {
        require(mcInfo.installed) {
            "Chưa cài Minecraft Bedrock (com.mojang.minecraftpe) trên máy."
        }

        // Start floating Atlas Open HUD & Menu overlay if permitted
        if (hasOverlayPermission(context)) {
            val overlayIntent = Intent(context, AtlasOverlayService::class.java).apply {
                action = AtlasOverlayService.ACTION_START
            }
            context.startService(overlayIntent)
        }

        // Launch Minecraft Bedrock cleanly via its official launch intent
        val pm = context.packageManager
        val launchIntent = pm.getLaunchIntentForPackage(mcInfo.packageName)
            ?: Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(mcInfo.packageName, "com.mojang.minecraftpe.MainActivity")
            }

        launchIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        )
        context.startActivity(launchIntent)
    }

    fun stopOverlay(context: Context) {
        val intent = Intent(context, AtlasOverlayService::class.java).apply {
            action = AtlasOverlayService.ACTION_STOP
        }
        context.startService(intent)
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
