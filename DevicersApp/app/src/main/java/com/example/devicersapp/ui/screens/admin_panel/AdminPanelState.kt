package com.example.devicersapp.ui.screens.admin_panel

import androidx.annotation.StringRes
import com.example.devicersapp.ui.models.Holiday
import com.example.devicersapp.ui.models.ProductRequestInfo
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize

/**
 * Estado completo de la bandeja de solicitudes pendientes del administrador.
 *
 * @param requests Solicitudes sin resolver, de la más antigua a la más reciente.
 * @param processingRequestId Solicitud que se está rechazando; bloquea una segunda acción sobre ella.
 * @param errorMessageResId Error que impide mostrar la bandeja, como no ser administrador.
 * @param actionErrorResId Error de una acción sobre una solicitud; la lista sigue visible.
 * @param holidayPreview Festividad forzada en este teléfono, o `null` si se sigue la fecha real.
 * @param birthdayPreviewEnabled Indica si el administrador simula su cumpleaños en este teléfono.
 * @param showCelebrationPreview Indica si está abierto el diálogo de la vista previa.
 */
data class AdminPanelState(
    val windowSize: AppWindowSize = AppWindowSize.Compact,
    val contentWidthFraction: Float = 1f,
    val loading: Boolean = true,
    val requests: List<ProductRequestInfo> = emptyList(),
    val processingRequestId: String? = null,
    @param:StringRes val errorMessageResId: Int? = null,
    @param:StringRes val actionErrorResId: Int? = null,
    val holidayPreview: Holiday? = null,
    val birthdayPreviewEnabled: Boolean = false,
    val showCelebrationPreview: Boolean = false
)
