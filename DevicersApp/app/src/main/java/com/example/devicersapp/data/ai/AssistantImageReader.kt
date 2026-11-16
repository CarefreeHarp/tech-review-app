package com.example.devicersapp.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lee la foto elegida en el selector y la reduce antes de enviarla a Gemini: una foto del celular
 * puede pesar varios MB, y para reconocer un dispositivo basta con unos 1024 px por lado.
 */
class AssistantImageReader @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    /** Devuelve la foto en JPEG y Base64, o falla si no se puede leer. */
    suspend fun read(uri: String): AssistantImage = withContext(Dispatchers.IO) {
        val source = Uri.parse(uri)
        val resolver = context.contentResolver
        // Primero solo se leen las medidas para decodificar la foto ya reducida y no gastar memoria.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(source).use { BitmapFactory.decodeStream(it, null, bounds) }
        check(bounds.outWidth > 0 && bounds.outHeight > 0) { "No se pudo leer la foto." }
        var sampleSize = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sampleSize * 2) >= MAX_SIDE) sampleSize *= 2
        val bitmap = resolver.openInputStream(source).use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sampleSize })
        }
        checkNotNull(bitmap) { "No se pudo leer la foto." }
        val scale = MAX_SIDE.toFloat() / maxOf(bitmap.width, bitmap.height)
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true)
        } else bitmap
        // Las fotos de la cámara suelen guardarse giradas con una marca de orientación; se enderezan.
        val degrees = runCatching {
            resolver.openInputStream(source)?.use { stream ->
                when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            }
        }.getOrNull() ?: 0f
        val resized = if (degrees == 0f) scaled else Bitmap.createBitmap(
            scaled, 0, 0, scaled.width, scaled.height, Matrix().apply { postRotate(degrees) }, true
        )
        val bytes = ByteArrayOutputStream().use { output ->
            resized.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
            output.toByteArray()
        }
        AssistantImage(
            mimeType = "image/jpeg",
            base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        )
    }

    /**
     * Crea el archivo donde la cámara guardará la nueva foto y devuelve su dirección compartible.
     * Antes borra solo las fotos de más de un día, para que la carpeta no crezca sin límite.
     */
    fun createCameraPhotoUri(): String {
        val folder = File(context.cacheDir, CAMERA_FOLDER).apply { mkdirs() }
        // Las fotos recientes pueden seguir en el editor (si se cancela la cámara) o en mensajes del chat.
        val oldestKept = System.currentTimeMillis() - MAX_PHOTO_AGE_MILLIS
        folder.listFiles()?.filter { it.lastModified() < oldestKept }?.forEach { it.delete() }
        val file = File(folder, "photo_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file).toString()
    }

    private companion object {
        const val CAMERA_FOLDER = "assistant_photos"
        const val MAX_SIDE = 1024
        const val JPEG_QUALITY = 80
        const val MAX_PHOTO_AGE_MILLIS = 24 * 60 * 60 * 1000L
    }
}
