package com.zenvora.app.core.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import kotlin.math.max

/**
 * Robust helper for detecting EXIF orientation, normalizing camera capture rotations,
 * and ensuring landscape remains landscape and portrait remains portrait across viewer,
 * editor, and PDF generation.
 */
object ImageOrientationHelper {

    /**
     * Reads the EXIF orientation degrees from a physical image file.
     * Returns 0, 90, 180, or 270 degrees.
     */
    fun getExifRotationDegrees(file: File): Int {
        if (!file.exists() || !file.canRead()) return 0
        return try {
            val exif = ExifInterface(file.absolutePath)
            exifToDegrees(exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL))
        } catch (_: Exception) {
            0
        }
    }

    /**
     * Reads the EXIF orientation degrees from a content or file URI.
     */
    fun getExifRotationDegrees(context: Context, uri: Uri): Int {
        return try {
            if (uri.scheme == "file") {
                val path = uri.path ?: return 0
                return getExifRotationDegrees(File(path))
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                exifToDegrees(exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL))
            } ?: 0
        } catch (_: Exception) {
            0
        }
    }

    private fun exifToDegrees(orientation: Int): Int {
        return when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
    }

    /**
     * Rotates a bitmap by the specified degrees.
     * If degrees == 0, returns the original bitmap.
     * Recycles the source bitmap if [recycleSource] is true and a new bitmap was created.
     */
    fun rotateBitmap(source: Bitmap, degrees: Float, recycleSource: Boolean = false): Bitmap {
        if (degrees % 360f == 0f || source.isRecycled) return source

        val matrix = Matrix().apply { postRotate(degrees) }
        val rotated = Bitmap.createBitmap(
            source, 0, 0, source.width, source.height, matrix, true
        )
        if (recycleSource && rotated != source && !source.isRecycled) {
            source.recycle()
        }
        return rotated
    }

    /**
     * Decodes a bitmap from a file, respects subsampling for memory safety,
     * and applies EXIF orientation normalization so the resulting bitmap
     * is right-side up.
     */
    fun decodeOrientedBitmap(file: File, maxDimension: Int? = null): Bitmap? {
        if (!file.exists() || !file.canRead()) return null
        return try {
            val rotationDegrees = getExifRotationDegrees(file)

            val options = BitmapFactory.Options()
            if (maxDimension != null && maxDimension > 0) {
                options.inJustDecodeBounds = true
                BitmapFactory.decodeFile(file.absolutePath, options)

                val largestDim = max(options.outWidth, options.outHeight)
                var sampleSize = 1
                while (largestDim / (sampleSize * 2) >= maxDimension) {
                    sampleSize *= 2
                }
                options.inSampleSize = sampleSize
                options.inJustDecodeBounds = false
            }

            options.inPreferredConfig = Bitmap.Config.ARGB_8888
            val raw = BitmapFactory.decodeFile(file.absolutePath, options) ?: return null

            if (rotationDegrees != 0) {
                rotateBitmap(raw, rotationDegrees.toFloat(), recycleSource = true)
            } else {
                raw
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Decodes a bitmap from a Uri, respects subsampling for memory safety,
     * and applies EXIF orientation normalization.
     */
    fun decodeOrientedBitmap(context: Context, uri: Uri, maxDimension: Int? = null): Bitmap? {
        return try {
            if (uri.scheme == "file") {
                val path = uri.path ?: return null
                return decodeOrientedBitmap(File(path), maxDimension)
            }

            val rotationDegrees = getExifRotationDegrees(context, uri)

            val options = BitmapFactory.Options()
            if (maxDimension != null && maxDimension > 0) {
                options.inJustDecodeBounds = true
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, options)
                }

                val largestDim = max(options.outWidth, options.outHeight)
                var sampleSize = 1
                while (largestDim / (sampleSize * 2) >= maxDimension) {
                    sampleSize *= 2
                }
                options.inSampleSize = sampleSize
                options.inJustDecodeBounds = false
            }

            options.inPreferredConfig = Bitmap.Config.ARGB_8888
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            } ?: return null

            if (rotationDegrees != 0) {
                rotateBitmap(raw, rotationDegrees.toFloat(), recycleSource = true)
            } else {
                raw
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Saves a bitmap to disk in normalized orientation (EXIF orientation normal = 1).
     */
    fun saveBitmapNormalized(
        bitmap: Bitmap,
        outputFile: File,
        format: Bitmap.CompressFormat = Bitmap.CompressFormat.JPEG,
        quality: Int = 92
    ): Boolean {
        return try {
            outputFile.parentFile?.mkdirs()
            FileOutputStream(outputFile).use { out ->
                bitmap.compress(format, quality, out)
            }
            // Ensure EXIF orientation is normalized on output
            try {
                val exif = ExifInterface(outputFile.absolutePath)
                exif.setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
                exif.saveAttributes()
            } catch (_: Exception) {}
            true
        } catch (_: Exception) {
            false
        }
    }
}
