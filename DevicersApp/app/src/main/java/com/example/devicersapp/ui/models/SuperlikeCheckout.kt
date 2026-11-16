package com.example.devicersapp.ui.models

/** Datos públicos de una compra preparada y firmada por el servidor. */
data class SuperlikeCheckout(
    val reference: String,
    val amountInCents: Long,
    val currency: String,
    val publicKey: String,
    val signature: String
)
