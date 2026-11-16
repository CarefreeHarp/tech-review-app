package com.example.devicersapp.data.datasource

import com.example.devicersapp.data.utils.Utils
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/** Solicita al servidor la eliminación de la cuenta autenticada sin enviar un ID editable. */
class AccountDeletionRemoteDataSource @Inject constructor(
    private val functions: FirebaseFunctions
) {
    /** La función recibe la identidad de Firebase Authentication en el contexto de la llamada. */
    suspend fun requestDeletion() {
        check(Utils.getCurrentUser() != null)
        functions.getHttpsCallable("requestAccountDeletion").call().await()
    }
}
