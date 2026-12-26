package com.example.ui.map

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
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

    private const val TAG = "AtlasPngExporter"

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
        val scale = options.scaleFactor.coerceIn(1, 4)
        var rawBmp: Bitmap? = null
        var bmp: Bitmap? = null
        try {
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

            val nativeBmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
            rawBmp = nativeBmp
            nativeBmp.setPixels(pixels, 0, wPx, 0, 0, wPx, hPx)

            val scaledW = wPx * scale
            val scaledH = hPx * scale
            val workingBmp = if (scale > 1) {
                val scaled = Bitmap.createScaledBitmap(nativeBmp, scaledW, scaledH, false)
                if (scaled !== nativeBmp && !nativeBmp.isRecycled) {
                    nativeBmp.recycle()
                }
                rawBmp = null
                if (!scaled.isMutable && (options.includeGrid || options.includeLabels)) {
                    val copy = scaled.copy(Bitmap.Config.ARGB_8888, true)
                    scaled.recycle()
                    copy
                } else {
                    scaled
                }
            } else {
                rawBmp = null
                nativeBmp
            }
            bmp = workingBmp

            if (options.includeGrid || options.includeLabels) {
                val canvas = Canvas(workingBmp)
                val effTile = tile * scale
                if (options.includeGrid) {
                    val gridPaint = Paint().apply {
                        color = Color.argb(52, 255, 255, 255)
                        strokeWidth = scale.toFloat()
                        isAntiAlias = false
                    }
                    for (tx in 0..region.width step 8) {
                        val x = tx * effTile.toFloat()
                        canvas.drawLine(x, 0f, x, scaledH.toFloat(), gridPaint)
                    }
                    for (ty in 0..region.height step 8) {
                        val y = ty * effTile.toFloat()
                        canvas.drawLine(0f, y, scaledW.toFloat(), y, gridPaint)
                    }
                }
                if (options.includeLabels) {
                    val textScale = scale.coerceAtMost(2).toFloat()
                    val bannerH = 28f * textScale
                    val textPaint = Paint().apply {
                        color = Color.WHITE
                        textSize = 15f * textScale
                        isFakeBoldText = true
                        isAntiAlias = true
                        textAlign = Paint.Align.CENTER
                    }
                    val pillPaint = Paint().apply {
                        color = Color.argb(198, 10, 16, 28)
                        isAntiAlias = true
                    }
                    val pillStroke = Paint().apply {
                        color = Color.argb(96, 148, 210, 240)
                        style = Paint.Style.STROKE
                        strokeWidth = (1f * textScale).coerceAtLeast(1f)
                        isAntiAlias = true
                    }
                    val fm = textPaint.fontMetrics
                    val textHeight = fm.descent - fm.ascent
                    val padX = 6f * textScale
                    val padY = 3f * textScale
                    val corner = 4f * textScale
                    val placed = ArrayList<RectF>(pins.size + 1)
                    placed.add(RectF(0f, 0f, scaledW.toFloat(), bannerH + 2f * textScale))

                    val sortedPins = pins.sortedBy { it.tileY }
                    val candidate = RectF()
                    for (pin in sortedPins) {
                        val label = pin.title
                        if (label.isBlank()) continue
                        val textW = textPaint.measureText(label)
                        val boxW = textW + padX * 2f
                        val boxH = textHeight + padY * 2f
                        val cx = ((pin.tileX + 0.5f) * effTile)
                            .coerceIn(boxW * 0.5f + 2f, (scaledW - boxW * 0.5f - 2f).coerceAtLeast(boxW * 0.5f + 2f))
                        var boxTop = (pin.tileY + 1.05f) * effTile
                        val maxTop = (scaledH - boxH - 2f).coerceAtLeast(bannerH + 2f)
                        boxTop = boxTop.coerceIn(bannerH + 2f, maxTop)

                        var placedOk = false
                        for (attempt in 0..6) {
                            candidate.set(cx - boxW * 0.5f, boxTop, cx + boxW * 0.5f, boxTop + boxH)
                            if (placed.none { RectF.intersects(it, candidate) }) {
                                placedOk = true
                                break
                            }
                            val nextDown = boxTop + boxH + 3f * textScale
                            if (nextDown <= maxTop) {
                                boxTop = nextDown
                            } else {
                                break
                            }
                        }
                        if (!placedOk) {
                            // Try directly above the pin before falling back
                            val aboveTop = ((pin.tileY - 0.1f) * effTile - boxH).coerceIn(bannerH + 2f, maxTop)
                            candidate.set(cx - boxW * 0.5f, aboveTop, cx + boxW * 0.5f, aboveTop + boxH)
                            boxTop = aboveTop
                        }
                        placed.add(RectF(candidate))
                        canvas.drawRoundRect(candidate, corner, corner, pillPaint)
                        canvas.drawRoundRect(candidate, corner, corner, pillStroke)
                        val baseline = boxTop + padY - fm.ascent
                        canvas.drawText(label, cx, baseline, textPaint)
                    }

                    val bannerPaint = Paint().apply { color = Color.argb(220, 12, 18, 32) }
                    canvas.drawRect(0f, 0f, scaledW.toFloat(), bannerH, bannerPaint)
                    textPaint.textAlign = Paint.Align.LEFT
                    textPaint.textSize = 14f * textScale
                    val bFm = textPaint.fontMetrics
                    val bannerBase = (bannerH - (bFm.descent + bFm.ascent)) * 0.5f
                    canvas.drawText(
                        "${region.name.uppercase()}  ·  ${season.name}  ·  ${timeOfDay.name}  ·  ${scale}X",
                        10f * textScale,
                        bannerBase,
                        textPaint
                    )
                }
            }
            val result = bmp
            bmp = null
            return result
        } catch (t: Throwable) {
            if (rawBmp != null && !rawBmp.isRecycled) rawBmp.recycle()
            if (bmp != null && bmp !== rawBmp && !bmp.isRecycled) bmp.recycle()
            throw t
        }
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
    ): Result<Uri> {
        var bmp: Bitmap? = null
        return try {
            val rendered = renderRegionBitmap(region, pins, season, timeOfDay, darkTheme, options)
            bmp = rendered
            val safeName = region.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "region" }
            val fileName = "dextactics_${safeName}_${System.currentTimeMillis()}.png"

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
                        check(rendered.compress(Bitmap.CompressFormat.PNG, 100, out)) { "PNG compression failed" }
                    } ?: error("Could not open MediaStore stream")
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                } catch (e: Exception) {
                    runCatching { resolver.delete(uri, null, null) }
                    throw e
                }
                Result.success(uri)
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "DexTactics")
                if (!dir.exists() && !dir.mkdirs()) {
                    error("Could not create export directory")
                }
                val file = File(dir, fileName)
                val compressed = FileOutputStream(file).use { out ->
                    rendered.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                if (!compressed) {
                    runCatching { file.delete() }
                    error("PNG compression failed")
                }
                Result.success(Uri.fromFile(file))
            }
        } catch (oom: OutOfMemoryError) {
            Log.e(TAG, "Out of memory exporting PNG at ${options.scaleFactor}x", oom)
            Result.failure(IllegalStateException("Not enough memory to export PNG at ${options.scaleFactor}x scale", oom))
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            if (bmp != null && !bmp.isRecycled) {
                bmp.recycle()
            }
        }
    }

    /**
     * Opens the Android share sheet for [uri].
     * Returns true if the chooser was launched, or false when sharing is unavailable
     * (for example on API 24-28 with a file:// URI when no FileProvider is registered).
     */
    fun launchShareSheet(context: Context, uri: Uri, title: String): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && uri.scheme == "file") {
            Log.w(
                TAG,
                "Cannot share file:// URI directly on API ${Build.VERSION.SDK_INT} without FileProvider: ${uri.path}"
            )
            return false
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Atlas Map")
        if (context !is Activity) {
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(chooser)
            true
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "No activity available to share PNG", e)
            false
        }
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
