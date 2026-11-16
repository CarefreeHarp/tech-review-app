package com.example.devicersapp.ui.utils.intents

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.devicersapp.R

/*
 * Acciones que la app delega a otras apps mediante Intents. Son implícitos: indican qué se quiere
 * hacer (abrir un enlace) y Android elige o pregunta qué app lo resuelve.
 */

/**
 * Abre una página web con el navegador u otra app capaz de mostrarla (Intent.ACTION_VIEW).
 * Si el enlace llega sin protocolo, se completa con https para que Android lo reconozca como web.
 *
 * @param url Dirección de la página.
 * @return true si alguna app abrió el enlace.
 */
fun Context.openWebPage(url: String): Boolean {
    val address = url.trim().let { if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it" }
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(address))
    return launchOrWarn(intent)
}

/** Lanza el Intent y, si ninguna app puede atenderlo, avisa con un mensaje breve en vez de cerrar la app. */
private fun Context.launchOrWarn(intent: Intent): Boolean = try {
    startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    Toast.makeText(this, getString(R.string.intent_no_app_error), Toast.LENGTH_SHORT).show()
    false
}
