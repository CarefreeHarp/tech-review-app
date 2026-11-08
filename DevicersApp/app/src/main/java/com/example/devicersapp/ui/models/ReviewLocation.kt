package com.example.devicersapp.ui.models

/**
 * Punto geográfico que usa la aplicación sin depender de un tipo específico de Firestore.
 * También representa la posición temporal usada para centrar el mapa; obtenerla no la guarda.
 *
 * @param latitude Posición norte o sur, en grados.
 * @param longitude Posición este u oeste, en grados.
 */
data class ReviewLocation(
    val latitude: Double,
    val longitude: Double
)
