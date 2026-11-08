package com.example.devicersapp.data.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.example.devicersapp.ui.models.ReviewLocation
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

/**
 * Se encarga de pedirle al teléfono una ubicación cuando otra parte de la app la necesita.
 * Lo usan el mapa para centrar la vista y el formulario al publicar una reseña con ubicación.
 * No muestra la pregunta de permisos, no sigue al usuario continuamente y no guarda por sí
 * mismo la posición en Firestore. Recibe el contexto necesario de la aplicación mediante Hilt.
 */
class LocationProvider @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    /** Revisa si Android ya permitió acceder a la ubicación precisa o a la aproximada. */
    fun hasPermission(): Boolean {
        val precisePermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        )
        val approximatePermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        return precisePermission == PackageManager.PERMISSION_GRANTED ||
            approximatePermission == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Pide una ubicación en este momento usando los servicios de ubicación de Google Play.
     * Se solicita buena precisión, pero Android puede entregar un punto aproximado según el
     * permiso elegido. Si no hay permiso, ocurre un error o pasan 15 segundos sin respuesta,
     * devuelve null: eso indica a quien llamó que no fue posible conseguir el punto.
     */
    suspend fun getCurrentLocation(): ReviewLocation? {
        if (!hasPermission()) return null
        return try {
            // Se limita la espera para que la pantalla no quede bloqueada indefinidamente.
            withTimeoutOrNull(15_000) {
                val location = LocationServices.getFusedLocationProviderClient(context)
                    .getCurrentLocation(
                        Priority.PRIORITY_HIGH_ACCURACY,
                        null
                    ).await() ?: return@withTimeoutOrNull null
                // Convertimos la respuesta del teléfono al modelo de ubicación de la app.
                ReviewLocation(
                    latitude = location.latitude,
                    longitude = location.longitude
                )
            }
        // Si la operación se cancela porque ya no se necesita, dejamos que esa cancelación continúe.
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: SecurityException) {
            // El permiso puede retirarse después de comprobarlo y antes de obtener el punto.
            null
        } catch (_: Exception) {
            null
        }
    }
}
