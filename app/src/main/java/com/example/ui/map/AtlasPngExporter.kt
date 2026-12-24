package com.example.ui.map

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.domain.DsPixelChunkRasterizer
import com.example.domain.TimeOfDay
import com.example.domain.TtrpgPin
import com.example.domain.TtrpgRegion
import com.example.domain.WorldSeason
import java.io.File
import java.io.FileOutputStream

/**
 * Offline Nearest-Neighbor DS Pixel Atlas PNG Exporter.
 *
 * Uses Android scoped MediaStore on API 29+ (zero broad storage permissions!)
 * and app-private cache + share intent fallback on older APIs.
 */
object AtlasPngExporter {

    data class ExportOptions(
        val includeGrid: Boolean = true,
        val includeLabels: Boolean = true,
        val scaleFactor: Int = 1 // 1 = 16px/tile crisp DS pixel native
    )

    fun renderRegionBitmap(
        region: TtrpgRegion,
        pins: List<TtrpgPin>,
        season: WorldSeason,
        timeOfDay: TimeOfDay,
        darkTheme: Boolean,
        options: ExportOptions = ExportOptions()
    ): Bitmap {
        val tile = DsPixelChunkRasterizer.TILE
        val wPx = region.width * tile
        val hPx = region.height * tile
        val pixels = IntArray(wPx * hPx)
        val waterDist = computeQuickWaterDist(region)

        DsPixelChunkRasterizer.rasterizeSurfaceChunk(
            out = pixels,
            region = region,
            waterDist = waterDist,
            pins = pins,
            sx = 0,
            sy = 0,
            ex = region.width,
            ey = region.height,
            season = season,
            timeOfDay = timeOfDay,
            darkTheme = darkTheme,
            foamFrame = 0,
            allowNightWindowGlow = timeOfDay == TimeOfDay.NIGHT,
            drawProps = true,
            drawLandmarks = true
        )

        val rawBmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        rawBmp.setPixels(pixels, 0, wPx, 0, 0, wPx, hPx)
        val bmp = rawBmp

        if (options.includeGrid || options.includeLabels) {
            val canvas = Canvas(bmp)
            if (options.includeGrid) {
                val gridPaint = Paint().apply {
                    color = Color.argb(52, 255, 255, 255)
                    strokeWidth = 1f
                    isAntiAlias = false
                }
                for (tx in 0..region.width step 8) {
                    val x = tx * tile.toFloat()
                    canvas.drawLine(x, 0f, x, hPx.toFloat(), gridPaint)
                }
                for (ty in 0..region.height step 8) {
                    val y = ty * tile.toFloat()
                    canvas.drawLine(0f, y, wPx.toFloat(), y, gridPaint)
                }
            }
            if (options.includeLabels) {
                val textPaint = Paint().apply {
                    color = Color.WHITE
                    textSize = 18f
                    isFakeBoldText = true
                    isAntiAlias = false
                    textAlign = Paint.Align.CENTER
                    setShadowLayer(2f, 1f, 1f, Color.rgb(12, 16, 28))
                }
                pins.forEach { pin ->
                    val px = (pin.tileX + 0.5f) * tile
                    val py = (pin.tileY + 1.4f) * tile
                    canvas.drawText(pin.title, px, py.coerceAtMost(hPx - 6f), textPaint)
                }
                val bannerPaint = Paint().apply { color = Color.argb(215, 15, 23, 42) }
                canvas.drawRect(0f, 0f, wPx.toFloat(), 28f, bannerPaint)
                textPaint.textAlign = Paint.Align.LEFT
                textPaint.textSize = 16f
                canvas.drawText("${region.name.uppercase()}  ·  ${season.name}  ·  ${timeOfDay.name}", 10f, 20f, textPaint)
            }
        }
        return bmp
    }

    /** Saves a crisp PNG to Pictures/DexTactics via scoped MediaStore (API 29+) or app external files. */
    fun saveRegionPng(
        context: Context,
        region: TtrpgRegion,
        pins: List<TtrpgPin>,
        season: WorldSeason,
        timeOfDay: TimeOfDay,
        darkTheme: Boolean,
        options: ExportOptions = ExportOptions()
    ): Result<Uri> = runCatching {
        val bmp = renderRegionBitmap(region, pins, season, timeOfDay, darkTheme, options)
        val safeName = region.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "region" }
        val fileName = "dextactics_${safeName}_${System.currentTimeMillis()}.png"

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/DexTactics")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create MediaStore entry")
                try {
                    resolver.openOutputStream(uri)?.use { out ->
                        check(bmp.compress(Bitmap.CompressFormat.PNG, 100, out)) { "PNG compression failed" }
                    } ?: error("Could not open MediaStore stream")
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                } catch (e: Exception) {
                    runCatching { resolver.delete(uri, null, null) }
                    throw e
                }
                uri
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "DexTactics")
                dir.mkdirs()
                val file = File(dir, fileName)
                FileOutputStream(file).use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                Uri.fromFile(file)
            }
        } finally {
            bmp.recycle()
        }
    }

    fun launchShareSheet(context: Context, uri: Uri, title: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && uri.scheme == "file") {
            return
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Atlas Map"))
    }

    private fun computeQuickWaterDist(region: TtrpgRegion): IntArray {
        val w = region.width
        val h = region.height
        val dist = IntArray(w * h) { 4 }
        for (y in 0 until h) {
            for (x in 0 until w) {
                val i = y * w + x
                if (!region.biomeAt(x, y).isWater) {
                    dist[i] = 0
                }
            }
        }
        for (y in 0 until h) {
            for (x in 0 until w) {
                val i = y * w + x
                if (dist[i] == 0) continue
                var minN = dist[i]
                if (x > 0) minN = minOf(minN, dist[i - 1] + 1)
                if (y > 0) minN = minOf(minN, dist[i - w] + 1)
                dist[i] = minN.coerceAtMost(4)
            }
        }
        for (y in h - 1 downTo 0) {
            for (x in w - 1 downTo 0) {
                val i = y * w + x
                if (dist[i] == 0) continue
                var minN = dist[i]
                if (x < w - 1) minN = minOf(minN, dist[i + 1] + 1)
                if (y < h - 1) minN = minOf(minN, dist[i + w] + 1)
                dist[i] = minN.coerceAtMost(4)
            }
        }
        return dist
    }
}
