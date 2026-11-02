package com.example.devicersapp.data.datasource

import android.net.Uri
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/** Almacena archivos y devuelve su URL pública para guardarla en cualquiera de las bases. */
class StorageRemoteDataSource @Inject constructor(private val storage: FirebaseStorage) {
    /** Resuelve una ruta persistida sin almacenar URLs temporales en el mensaje. */
    suspend fun getImageUrl(path: String): String = storage.reference.child(path).downloadUrl.await().toString()

    /** El llamador elige la ruta; la operación conserva las excepciones originales del SDK. */
    suspend fun uploadImage(
        path: String,
        uri: Uri
    ): String {
        val reference = storage.reference.child(path)
        reference.putFile(uri).await()
        return reference.downloadUrl.await().toString()
    }
}
