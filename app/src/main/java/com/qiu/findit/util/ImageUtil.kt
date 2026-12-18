package com.qiu.findit.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import java.io.ByteArrayOutputStream

/**
 * Photos are stored as small Base64 JPEG text inside Firestore,
 * so the app does not need paid Firebase Storage.
 */
object ImageUtil {
    fun toBase64(bitmap: Bitmap, maxSide: Int = 640, quality: Int = 70): String {
        val scale = maxSide.toFloat() / maxOf(bitmap.width, bitmap.height)
        val bmp = if (scale < 1f) Bitmap.createScaledBitmap(
            bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true
        ) else bitmap
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    fun fromBase64(text: String): Bitmap? = try {
        if (text.isBlank()) null else {
            val bytes = Base64.decode(text, Base64.NO_WRAP)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }
    } catch (e: Exception) { null }
}
