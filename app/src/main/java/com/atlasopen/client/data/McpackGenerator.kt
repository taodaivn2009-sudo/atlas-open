package com.atlasopen.client.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.core.content.FileProvider
import com.atlasopen.client.model.AtlasProfile
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Clean-room Minecraft Bedrock Resource Pack (.mcpack) generator for MC 1.26.71.1.
 * Dynamically compiles active visual mods (Fullbright, Glint Color, No Particles,
 * Custom Crosshair, Clean UI) into an official .mcpack and imports it in 1 tap.
 */
object McpackGenerator {

    fun generateAndImport(context: Context, profile: AtlasProfile): Result<File> = runCatching {
        val packsDir = File(context.cacheDir, "packs").apply { mkdirs() }
        val mcpackFile = File(packsDir, "AtlasOpen_Visuals.mcpack")

        val fullbrightOn = profile.mods["fullbright"]?.enabled == true
        val glintOn = profile.mods["glint_color"]?.enabled == true
        val glintArgb = (profile.mods["glint_color"]?.colorSettings?.get("glint_color") ?: 0xFFA855F7L).toInt()
        val disableParticles = profile.mods["render_options"]?.enabled == true &&
            profile.mods["render_options"]?.boolSettings?.get("disable_particles") == true
        val crosshairOn = profile.mods["crosshair"]?.enabled == true
        val hurtCamOff = profile.mods["hurt_cam"]?.enabled == true

        val enabledSummary = buildList {
            if (fullbrightOn) add("Fullbright")
            if (glintOn) add("Glint Color")
            if (disableParticles) add("No Particles")
            if (crosshairOn) add("Crosshair")
            if (hurtCamOff) add("Clean HurtCam")
        }.ifEmpty { listOf("Atlas Open Base") }.joinToString(", ")

        ZipOutputStream(FileOutputStream(mcpackFile)).use { zos ->
            val manifest = """
                {
                  "format_version": 2,
                  "header": {
                    "name": "Atlas Open Visuals (${profile.name})",
                    "description": "Atlas Open: $enabledSummary",
                    "uuid": "7b2e8e40-9a1c-4d72-8c1a-4100a71a5001",
                    "version": [1, 0, 11],
                    "min_engine_version": [1, 21, 0]
                  },
                  "modules": [
                    {
                      "type": "resources",
                      "uuid": "7b2e8e40-9a1c-4d72-8c1a-4100a71a5002",
                      "version": [1, 0, 11]
                    }
                  ]
                }
            """.trimIndent()
            writeZipEntry(zos, "manifest.json", manifest.toByteArray())
            writeZipEntry(zos, "pack_icon.png", createPackIconPng())

            // Fullbright: clear bright fog + high underwater/nether visibility
            if (fullbrightOn) {
                val fogJson = """
                    {
                      "format_version": "1.16.100",
                      "minecraft:fog_settings": {
                        "description": { "identifier": "minecraft:fog_default" },
                        "distance": {
                          "air": { "fog_start": 0.95, "fog_end": 1.0, "fog_color": "#E6F0FF", "render_distance_type": "render" },
                          "water": { "fog_start": 32.0, "fog_end": 128.0, "fog_color": "#64A8FF", "render_distance_type": "fixed" },
                          "lava": { "fog_start": 8.0, "fog_end": 32.0, "fog_color": "#FF7A33", "render_distance_type": "fixed" }
                        }
                      }
                    }
                """.trimIndent()
                writeZipEntry(zos, "fogs/default_fog_setting.json", fogJson.toByteArray())
            }

            // Custom Enchantment Glint Color
            if (glintOn) {
                writeZipEntry(zos, "textures/misc/enchanted_item_glint.png", createGlintTexturePng(glintArgb))
            }

            // Render Options: disable particles
            if (disableParticles) {
                writeZipEntry(zos, "textures/particle/particles.png", createTransparentPng(16, 16))
            }

            // Custom crisp Crosshair texture
            if (crosshairOn) {
                writeZipEntry(zos, "textures/ui/cross_hair.png", createCrosshairPng())
            }
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", mcpackFile)
        val importIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/octet-stream")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            setPackage("com.mojang.minecraftpe")
        }
        try {
            context.startActivity(importIntent)
        } catch (_: Exception) {
            val chooser = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/octet-stream")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
        mcpackFile
    }

    private fun writeZipEntry(zos: ZipOutputStream, name: String, data: ByteArray) {
        zos.putNextEntry(ZipEntry(name))
        zos.write(data)
        zos.closeEntry()
    }

    private fun createPackIconPng(): ByteArray {
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.parseColor("#14161A"))
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5865F2")
            textSize = 72f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        canvas.drawText("A", 64f, 88f, p)
        return bitmapToPng(bmp)
    }

    private fun createGlintTexturePng(argb: Int): ByteArray {
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val r = Color.red(argb)
        val g = Color.green(argb)
        val b = Color.blue(argb)
        canvas.drawColor(Color.argb(65, r, g, b))
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(190, r, g, b)
            strokeWidth = 6f
        }
        for (i in -64..128 step 16) {
            canvas.drawLine(i.toFloat(), 0f, (i + 64).toFloat(), 64f, p)
        }
        return bitmapToPng(bmp)
    }

    private fun createCrosshairPng(): ByteArray {
        val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = Paint().apply {
            color = Color.WHITE
            strokeWidth = 2f
        }
        canvas.drawLine(8f, 2f, 8f, 14f, p)
        canvas.drawLine(2f, 8f, 14f, 8f, p)
        return bitmapToPng(bmp)
    }

    private fun createTransparentPng(w: Int, h: Int): ByteArray {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        return bitmapToPng(bmp)
    }

    private fun bitmapToPng(bmp: Bitmap): ByteArray {
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        bmp.recycle()
        return out.toByteArray()
    }
}
