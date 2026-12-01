package com.example.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.YuvImage
import android.util.LruCache
import androidx.camera.core.ImageProxy
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ShippingQrData(
    val customerName: String = "",
    val address: String = "",
    val city: String = "",
    val state: String = "",
    val country: String = "India",
    val mobileNumber: String = "",
    val productPrice: String = "",
    val awbNumber: String = "",
    val courierName: String = ""
) {
    fun toPayload(): String {
        return buildString {
            append("GYANVI DRESSES SHIPPING QR\n")
            append("Customer: $customerName\n")
            append("Mobile: $mobileNumber\n")
            append("Address: $address\n")
            append("City: $city, State: $state, Country: $country\n")
            append("Price: ₹$productPrice\n")
            append("AWB: $awbNumber\n")
            append("Courier: $courierName")
        }
    }
}

object QrCodeUtils {
    private const val QR_DARK_COLOR = 0xFF23191B.toInt()
    private val qrCache = LruCache<String, Bitmap>(24)

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap {
        val safeContent = content.ifBlank { "GYANVI DRESSES" }
        val cacheKey = "$sizePx|$safeContent"
        qrCache.get(cacheKey)?.let { cached ->
            if (!cached.isRecycled) return cached
        }

        val bitMatrix = QRCodeWriter().encode(safeContent, BarcodeFormat.QR_CODE, sizePx, sizePx)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val rowOffset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[rowOffset + x] = if (bitMatrix[x, y]) QR_DARK_COLOR else Color.WHITE
            }
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        qrCache.put(cacheKey, bitmap)
        return bitmap
    }

    suspend fun generateQrBitmapAsync(content: String, sizePx: Int = 512): Bitmap =
        withContext(Dispatchers.Default) {
            generateQrBitmap(content, sizePx)
        }

    fun decodeQrFromBitmap(bitmap: Bitmap): String? {
        return try {
            val width = bitmap.width
            val height = bitmap.height
            val pixels = IntArray(width * height)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            val source = RGBLuminanceSource(width, height, pixels)
            val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
            val result = MultiFormatReader().decode(binaryBitmap)
            result.text
        } catch (_: Exception) {
            null
        }
    }

    suspend fun decodeQrFromBitmapAsync(bitmap: Bitmap): String? =
        withContext(Dispatchers.Default) {
            decodeQrFromBitmap(bitmap)
        }

    fun decodeQrFromImageProxy(imageProxy: ImageProxy): String? {
        return try {
            val bitmap = imageProxyToBitmap(imageProxy) ?: return null
            decodeQrFromBitmap(bitmap)
        } catch (_: Exception) {
            null
        }
    }

    private fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
        if (image.format != ImageFormat.YUV_420_888) {
            val buffer = image.planes.firstOrNull()?.buffer ?: return null
            val bytes = ByteArray(buffer.remaining())
            buffer.get(bytes)
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }
        val yBuffer = image.planes[0].buffer
        val uBuffer = image.planes[1].buffer
        val vBuffer = image.planes[2].buffer
        val ySize = yBuffer.remaining()
        val uSize = uBuffer.remaining()
        val vSize = vBuffer.remaining()
        val nv21 = ByteArray(ySize + uSize + vSize)
        yBuffer.get(nv21, 0, ySize)
        vBuffer.get(nv21, ySize, vSize)
        uBuffer.get(nv21, ySize + vSize, uSize)
        val yuvImage = YuvImage(nv21, ImageFormat.NV21, image.width, image.height, null)
        val out = ByteArrayOutputStream()
        yuvImage.compressToJpeg(Rect(0, 0, image.width, image.height), 85, out)
        val raw = BitmapFactory.decodeByteArray(out.toByteArray(), 0, out.size()) ?: return null
        val matrix = Matrix().apply { postRotate(image.imageInfo.rotationDegrees.toFloat()) }
        return Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
    }
}
