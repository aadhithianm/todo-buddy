package io.github.aadhithianm.taskbuddy.feature.themes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

data class WallpaperImportResult(
    val localPath: String,
    val extractedSeedColor: Long?,
)

class WallpaperStorage(
    private val context: Context,
) {
    private val appContext = context.applicationContext

    suspend fun importWallpaper(uri: Uri): WallpaperImportResult? = withContext(Dispatchers.IO) {
        val bounds = decodeBounds(uri) ?: return@withContext null
        val sampleSize = calculateInSampleSize(bounds.first, bounds.second, MAX_DIMENSION_PX)
        val sampled = decodeSampledBitmap(uri, sampleSize) ?: return@withContext null
        val scaled = scaleDownIfNeeded(sampled, MAX_DIMENSION_PX)
        if (scaled !== sampled) {
            sampled.recycle()
        }

        return@withContext try {
            val extractedSeed = extractSeedColor(scaled)
            val targetFile = wallpaperFile()
            writeWebP(scaled, targetFile)
            WallpaperImportResult(
                localPath = targetFile.absolutePath,
                extractedSeedColor = extractedSeed,
            )
        } finally {
            scaled.recycle()
        }
    }

    suspend fun clearWallpaper() = withContext(Dispatchers.IO) {
        val file = wallpaperFile()
        if (file.exists()) {
            file.delete()
        }
    }

    suspend fun loadWallpaperBitmap(path: String): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(path)
        if (!file.exists()) return@withContext null
        BitmapFactory.decodeFile(file.absolutePath)
    }

    private fun wallpaperFile(): File = File(appContext.filesDir, WALLPAPER_FILENAME)

    private fun decodeBounds(uri: Uri): Pair<Int, Int>? =
        appContext.contentResolver.openInputStream(uri)?.use { stream ->
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeStream(stream, null, options)
            if (options.outWidth > 0 && options.outHeight > 0) {
                options.outWidth to options.outHeight
            } else {
                null
            }
        }

    private fun decodeSampledBitmap(uri: Uri, sampleSize: Int): Bitmap? =
        appContext.contentResolver.openInputStream(uri)?.use { stream ->
            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeStream(stream, null, options)
        }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        val largest = max(width, height)
        while (largest / (inSampleSize * 2) >= maxDim) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val targetWidth = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetHeight = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }

    private fun extractSeedColor(bitmap: Bitmap): Long? {
        val palette = Palette.from(bitmap).generate()
        val rgb = palette.vibrantSwatch?.rgb
            ?: palette.dominantSwatch?.rgb
            ?: palette.mutedSwatch?.rgb
            ?: return null
        return rgb.toLong() and ARGB_MASK
    }

    @Suppress("DEPRECATION")
    private fun writeWebP(bitmap: Bitmap, targetFile: File) {
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            Bitmap.CompressFormat.WEBP
        }
        FileOutputStream(targetFile).use { out ->
            bitmap.compress(format, WEBP_QUALITY, out)
        }
    }

    private companion object {
        const val MAX_DIMENSION_PX = 1080
        const val WEBP_QUALITY = 85
        const val WALLPAPER_FILENAME = "wallpaper.webp"
        const val ARGB_MASK = 0xFFFFFFFFL
    }
}
