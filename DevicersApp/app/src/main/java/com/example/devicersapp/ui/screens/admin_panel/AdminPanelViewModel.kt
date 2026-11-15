package com.example.devicersapp.ui.screens.admin_panel

import androidx.compose.ui.unit.Dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.devicersapp.R
import com.example.devicersapp.data.repository.CelebrationRepository
import com.example.devicersapp.data.repository.ProductRequestRepository
import com.example.devicersapp.ui.models.Holiday
import com.example.devicersapp.data.repository.UserRepository
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Carga las solicitudes pendientes para el administrador y permite rechazarlas.
 * También controla la vista previa de celebraciones, que solo afecta a este teléfono.
 *
 * Aprobar una solicitud no ocurre aquí: se hace al guardar el producto en el formulario, para que
 * el producto y la solicitud cambien en la misma operación.
 */
@HiltViewModel
class AdminPanelViewModel @Inject constructor(
    private val users: UserRepository,
    private val requests: ProductRequestRepository,
    private val celebrations: CelebrationRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(AdminPanelState())
    val uiState: StateFlow<AdminPanelState> = _uiState

    init {
        // La vista previa vive en este teléfono, así que se lee al instante sin esperar a la red.
        _uiState.update {
            it.copy(
                holidayPreview = celebrations.getHolidayPreview(),
                birthdayPreviewEnabled = celebrations.isBirthdayPreviewEnabled()
            )
        }
    }

    /** Abre el diálogo de la vista previa de celebraciones. */
    fun onCelebrationPreviewClick() {
        _uiState.update { it.copy(showCelebrationPreview = true) }
    }

    /** Cierra el diálogo; las elecciones ya quedaron guardadas al tocarlas. */
    fun onCelebrationPreviewDismiss() {
        _uiState.update { it.copy(showCelebrationPreview = false) }
    }

    /** Fuerza una festividad en este teléfono, o vuelve a la fecha real con `null`. */
    fun onHolidayPreviewSelected(holiday: Holiday?) {
        celebrations.setHolidayPreview(holiday)
        _uiState.update { it.copy(holidayPreview = holiday) }
    }

    /** Activa o desactiva la simulación del cumpleaños del administrador en este teléfono. */
    fun onBirthdayPreviewChange(enabled: Boolean) {
        celebrations.setBirthdayPreviewEnabled(enabled)
        _uiState.update { it.copy(birthdayPreviewEnabled = enabled) }
    }

    /** Ajusta los márgenes como el resto de formularios sin recargar la bandeja. */
    fun onWindowWidthChanged(windowWidth: Dp) {
        val windowSize = AppWindowSize.fromWidth(windowWidth)
        _uiState.update {
            it.copy(
                windowSize = windowSize,
                contentWidthFraction = when (windowSize) {
                    AppWindowSize.Compact -> 1f
                    AppWindowSize.Intermediate -> 0.8f
                    AppWindowSize.Large -> 0.6f
                }
            )
        }
    }

    /**
     * Consulta las solicitudes pendientes. Solo un administrador puede verlas: la marca is_admin del perfil
     * se vuelve a comprobar aquí porque la ruta existe para todos, aunque el acceso solo se muestre a ellos.
     */
    fun loadRequests() {
        _uiState.update {
            it.copy(
                loading = true,
                errorMessageResId = null,
                actionErrorResId = null
            )
        }
        viewModelScope.launch {
            try {
                if (!users.getAuthenticatedUser().isAdmin) {
                    _uiState.update {
                        it.copy(
                            loading = false,
                            errorMessageResId = R.string.admin_not_authorized
                        )
                    }
                    return@launch
                }
                val pending = requests.getPendingRequests().getOrThrow()
                _uiState.update {
                    it.copy(
                        loading = false,
                        requests = pending
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        loading = false,
                        errorMessageResId = R.string.admin_requests_load_error
                    )
                }
            }
        }
    }

    /** Rechaza una solicitud y la retira de la bandeja; ante un fallo conserva la lista y avisa. */
    fun onRejectRequest(requestId: String) {
        // Una sola acción a la vez evita resolver dos solicitudes con toques seguidos.
        if (_uiState.value.processingRequestId != null) return
        _uiState.update {
            it.copy(
                processingRequestId = requestId,
                actionErrorResId = null
            )
        }
        viewModelScope.launch {
            val result = requests.rejectRequest(requestId)
            _uiState.update { state ->
                state.copy(
                    processingRequestId = null,
                    requests = if (result.isSuccess) state.requests.filterNot { it.id == requestId } else state.requests,
                    actionErrorResId = if (result.isSuccess) null else R.string.admin_request_reject_error
                )
            }
        }
    }
}
