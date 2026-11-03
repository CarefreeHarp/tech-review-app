package com.example.devicersapp

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner
import dagger.hilt.android.testing.HiltTestApplication
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore
import com.google.firebase.storage.storage

/** Usa la aplicación de pruebas de Hilt al ejecutar los tests instrumentados. */
class HiltTestRunner : AndroidJUnitRunner() {
    /** Fija el entorno local antes de abrir actividades; @Before conserva la comprobación del host. */
    override fun onStart() {
        Firebase.auth.useEmulator(
            "10.0.2.2",
            9099
        )
        Firebase.firestore.useEmulator(
            "10.0.2.2",
            8080
        )
        Firebase.storage.useEmulator(
            "10.0.2.2",
            9199
        )
        // La actividad no debe arrancar con una sesión persistida de otra ejecución.
        Firebase.auth.signOut()
        super.onStart()
    }

    override fun newApplication(
        classLoader: ClassLoader,
        className: String,
        context: Context
    ): Application = super.newApplication(
        classLoader,
        HiltTestApplication::class.java.name,
        context
    )
}
