package com.qiu.findit.util

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter

/** Each item gets a QR code like "findit:item:<id>". Scanning it opens the item. */
object QrUtil {
    private const val PREFIX = "findit:item:"

    fun contentFor(itemId: String) = PREFIX + itemId

    fun itemIdFrom(raw: String?): String? =
        if (raw != null && raw.startsWith(PREFIX)) raw.removePrefix(PREFIX) else null

    fun make(text: String, size: Int = 512): Bitmap {
        val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
        for (x in 0 until size) for (y in 0 until size) {
            bmp.setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
        }
        return bmp
    }
}
