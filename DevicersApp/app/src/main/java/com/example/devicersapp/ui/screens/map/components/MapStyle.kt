package com.example.devicersapp.ui.screens.map.components

import androidx.compose.ui.graphics.toArgb
import com.example.devicersapp.BuildConfig
import com.example.devicersapp.ui.theme.DevicersColorPalette
import com.maptiler.maptilersdk.map.style.MTMapReferenceStyle
import com.maptiler.maptilersdk.map.style.MTMapStyleVariant
import com.maptiler.maptilersdk.map.style.MTStyle
import com.maptiler.maptilersdk.map.style.dsl.PropertyValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URL

/** Aplica colores legibles de la paleta a los nombres y vías sobre la imagen satelital. */
internal suspend fun applySatelliteLabelColors(
    style: MTStyle,
    styleUrl: URL,
    colors: DevicersColorPalette
) {
    val layerJson = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(styleUrl).build()
        OkHttpClient().newCall(request).execute().use { response ->
            check(response.isSuccessful)
            checkNotNull(response.body?.string())
        }
    }
    val layers = JSONObject(layerJson).getJSONArray("layers")
    for (index in 0 until layers.length()) {
        val layer = layers.getJSONObject(index)
        val id = layer.getString("id")
        when (layer.getString("type")) {
            "symbol" -> {
                style.setPaintPropertyAwait(
                    id,
                    "text-color",
                    PropertyValue.Color(colors.textOnPrimary.toArgb())
                )
                style.setPaintPropertyAwait(
                    id,
                    "text-halo-color",
                    PropertyValue.Color(colors.primary.toArgb())
                )
                style.setPaintPropertyAwait(
                    id,
                    "icon-opacity",
                    PropertyValue.Num(0.0)
                )
            }
            "line" -> style.setPaintPropertyAwait(
                id,
                "line-color",
                PropertyValue.Color(colors.mapMajorRoad.toArgb())
            )
        }
    }
}

/**
 * Descarga el estilo de calles y adapta cada parte a los colores del tema de Devicers.
 * Los nombres de las capas permiten distinguir, por ejemplo, el agua de los parques y vías.
 */
internal suspend fun applyDevicersMapColors(
    style: MTStyle,
    variant: MTMapStyleVariant,
    colors: DevicersColorPalette
) {
    val styleUrl = checkNotNull(
        MTMapReferenceStyle.STREETS.fetchStyleUrl(
            variant,
            BuildConfig.MAPTILER_API_KEY
        )
    )
    // Descargamos la descripción sin bloquear la pantalla mientras esperamos.
    val layerJson = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(styleUrl).build()
        OkHttpClient().newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@withContext null
            response.body?.string()
        }
    }
    checkNotNull(layerJson)
    val layers = JSONObject(layerJson).getJSONArray("layers")
    // Un mapa está formado por capas: fondo, zonas, líneas y nombres, entre
    // otras. A cada tipo le corresponde una propiedad de color diferente.
    for (index in 0 until layers.length()) {
        val layer = layers.getJSONObject(index)
        val id = layer.getString("id")
        val paint = layer.optJSONObject("paint")
        val color = when (layer.getString("type")) {
            "background" -> "background-color" to colors.mapLand
            "fill" -> "fill-color" to when {
                id.contains("water", ignoreCase = true) -> colors.mapWater
                id.contains("park", ignoreCase = true) || id.contains("wood", ignoreCase = true) ||
                    id.contains("forest", ignoreCase = true) || id.contains("grass", ignoreCase = true) -> colors.mapPark
                id.contains("building", ignoreCase = true) -> colors.mapBuilding
                else -> colors.mapLand
            }
            "line" -> "line-color" to when {
                id.contains("water", ignoreCase = true) -> colors.mapWater
                id.contains("motorway", ignoreCase = true) || id.contains("primary", ignoreCase = true) ||
                    id.contains("trunk", ignoreCase = true) -> colors.mapMajorRoad
                else -> colors.mapRoad
            }
            "fill-extrusion" -> "fill-extrusion-color" to colors.mapBuilding
            "symbol" -> "text-color" to colors.textSecondary
            else -> continue
        }
        // Algunos dibujos ya traen colores incorporados. Se ocultan para que
        // el mapa respete la paleta de la aplicación.
        if (paint?.has("fill-pattern") == true) {
            style.setLayoutPropertyAwait(
                id,
                "visibility",
                PropertyValue.Str("none")
            )
            continue
        }
        style.setPaintPropertyAwait(
            id,
            color.first,
            PropertyValue.Color(color.second.toArgb())
        )
        // Ajustamos el borde de los nombres y ocultamos iconos cuyos colores
        // originales no se pueden adaptar mediante estas propiedades.
        if (layer.getString("type") == "symbol") {
            style.setPaintPropertyAwait(
                id,
                "text-halo-color",
                PropertyValue.Color(colors.background.toArgb())
            )
            style.setPaintPropertyAwait(
                id,
                "icon-opacity",
                PropertyValue.Num(0.0)
            )
        }
        if (layer.getString("type") == "fill" && paint?.has("fill-outline-color") == true) {
            style.setPaintPropertyAwait(
                id,
                "fill-outline-color",
                PropertyValue.Color(colors.border.toArgb())
            )
        }
    }
}
