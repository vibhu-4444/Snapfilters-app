package com.snapfilters.core.common.image

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.File
import java.io.InputStream

/**
 * Shared EXIF orientation normalization and bounded bitmap decoder.
 * Ensures portrait camera captures from rotated hardware sensors render upright.
 */
object ExifOrientation {

    fun exifOrientationToDegrees(orientation: Int): Int = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90,
        ExifInterface.ORIENTATION_TRANSPOSE -> 90
        ExifInterface.ORIENTATION_ROTATE_180 -> 180
        ExifInterface.ORIENTATION_ROTATE_270,
        ExifInterface.ORIENTATION_TRANSVERSE -> 270
        else -> 0
    }

    fun shouldMirrorHorizontally(orientation: Int): Boolean = when (orientation) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL,
        ExifInterface.ORIENTATION_FLIP_VERTICAL,
        ExifInterface.ORIENTATION_TRANSPOSE,
        ExifInterface.ORIENTATION_TRANSVERSE -> true
        else -> false
    }

    fun computeInSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var sample = 1
        while ((width / sample) > maxDimension || (height / sample) > maxDimension) {
            sample *= 2
        }
        return sample
    }

    fun applyOrientation(source: Bitmap, orientation: Int): Bitmap {
        val degrees = exifOrientationToDegrees(orientation)
        val mirror = shouldMirrorHorizontally(orientation)
        if (degrees == 0 && !mirror) return source

        val matrix = Matrix().apply {
            if (mirror) {
                val scaleY = if (orientation == ExifInterface.ORIENTATION_FLIP_VERTICAL) -1f else 1f
                val scaleX = if (orientation == ExifInterface.ORIENTATION_FLIP_VERTICAL) 1f else -1f
                postScale(scaleX, scaleY)
            }
            if (degrees != 0) {
                postRotate(degrees.toFloat())
            }
        }
        val transformed = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        if (transformed !== source) {
            source.recycle()
        }
        return transformed
    }

    fun decodeOrientedBitmap(
        uriString: String,
        resolver: ContentResolver,
        maxDimension: Int = 2048
    ): Bitmap? {
        if (uriString.isBlank()) return null
        return try {
            val parsed = Uri.parse(uriString)
            if (parsed.scheme == "content") {
                val orientation = resolver.openInputStream(parsed)?.use { readOrientation(it) }
                    ?: ExifInterface.ORIENTATION_NORMAL
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                val bitmap = resolver.openInputStream(parsed)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                } ?: return null
                applyOrientation(bitmap, orientation)
            } else {
                val rawPath = parsed.path ?: return null
                decodeOrientedFile(File(rawPath), maxDimension = maxDimension)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun decodeOrientedFile(file: File, maxDimension: Int? = null): Bitmap? {
        if (!file.exists()) return null
        return try {
            val orientation = ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            val decodeOpts = BitmapFactory.Options()
            if (maxDimension != null) {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                decodeOpts.inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
            }
            val bitmap = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return null
            applyOrientation(bitmap, orientation)
        } catch (_: Exception) {
            null
        }
    }

    private fun readOrientation(stream: InputStream): Int {
        return ExifInterface(stream).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        )
    }
}
