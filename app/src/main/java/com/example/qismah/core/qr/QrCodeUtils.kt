package com.example.qismah.core.qr

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** بادئة رموز دعوة قِسمة. المحتوى: QISMA1:uid */
const val QISMA_QR_PREFIX = "QISMA1:"

/** يبني محتوى QR الخاص بمستخدم. */
fun buildUserQrContent(userId: String): String = "$QISMA_QR_PREFIX$userId"

/** يستخرج userId من رمز ممسوح، أو null إن لم يكن رمز قِسمة صالحاً. */
fun parseUserQrContent(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    val trimmed = raw.trim()
    if (!trimmed.startsWith(QISMA_QR_PREFIX)) return null
    return trimmed.removePrefix(QISMA_QR_PREFIX).takeIf { it.isNotBlank() }
}

/** توليد Bitmap لرمز QR (يعمل offline تماماً). */
suspend fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? =
    withContext(Dispatchers.Default) {
        runCatching {
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
            val pixels = IntArray(sizePx * sizePx)
            for (y in 0 until sizePx) {
                for (x in 0 until sizePx) {
                    pixels[y * sizePx + x] =
                        if (matrix.get(x, y)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
                }
            }
            Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.RGB_565).apply {
                setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
            }
        }.getOrNull()
    }

/** State يحمل صورة QR جاهزة للعرض في Compose. */
@Composable
fun rememberQrImage(content: String, sizePx: Int = 512): ImageBitmap? {
    val state = produceState<ImageBitmap?>(initialValue = null, content) {
        value = generateQrBitmap(content, sizePx)?.asImageBitmap()
    }
    return state.value
}
