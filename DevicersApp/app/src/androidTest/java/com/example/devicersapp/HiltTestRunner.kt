package com.example.devicersapp

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.test.runner.AndroidJUnitRunner
import com.example.devicersapp.data.datasource.services.MyFirebaseMessagingService
import dagger.hilt.android.testing.HiltTestApplication
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore
import com.google.firebase.storage.storage

/** Usa la aplicación de pruebas de Hilt al ejecutar los tests instrumentados. */
class HiltTestRunner : AndroidJUnitRunner() {
    /** Fija el entorno local antes de abrir actividades; @Before conserva la comprobación del host. */
    override fun onStart() {
        // Firebase arranca este servicio cuando recibe un token nuevo, lo que ocurre en cada instalación limpia.
        // Con HiltTestApplication el componente de Hilt solo existe dentro de una prueba con HiltAndroidRule,
        // así que el servicio cerraría el proceso si llega durante una prueba que no la usa.
        setMessagingServiceState(PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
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

    /** Devuelve el servicio al estado del manifiesto para que la app instalada siga recibiendo notificaciones. */
    override fun finish(
        resultCode: Int,
        results: Bundle?
    ) {
        setMessagingServiceState(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
        super.finish(
            resultCode,
            results
        )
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

    /** Cambia solo el servicio de notificaciones de la app probada, sin reiniciar su proceso. */
    private fun setMessagingServiceState(state: Int) {
        targetContext.packageManager.setComponentEnabledSetting(
            ComponentName(
                targetContext,
                MyFirebaseMessagingService::class.java
            ),
            state,
            PackageManager.DONT_KILL_APP
        )
    }
}
