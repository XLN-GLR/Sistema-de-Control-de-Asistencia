package com.bioasiste.app.presentation.attendance

import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bioasiste.app.data.local.entity.AttendanceEventEntity
import com.bioasiste.app.data.repository.AttendanceRepository
import com.bioasiste.app.domain.model.AuthUser
import com.bioasiste.app.security.BiometricAuthManager
import com.bioasiste.app.security.BiometricAuthResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * ViewModel que orquesta el reloj digital, los observadores de Room
 * y la autenticación biométrica para el registro de marcaciones.
 */
class AttendanceViewModel(
    private val attendanceRepository: AttendanceRepository,
    private val biometricAuthManager: BiometricAuthManager = BiometricAuthManager(),
    private val authUser: AuthUser,
    private val deviceId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(AttendanceUiState())
    val uiState: StateFlow<AttendanceUiState> = _uiState.asStateFlow()

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private val dateFormat = SimpleDateFormat("EEEE, d 'de' MMMM", Locale("es", "ES"))

    init {
        startClockTicker()
        observePendingEvents()
        observeLatestEvent()
    }

    private fun startClockTicker() {
        viewModelScope.launch {
            while (isActive) {
                val now = Date()
                _uiState.update { current ->
                    current.copy(
                        currentTime = timeFormat.format(now),
                        currentDate = dateFormat.format(now).replaceFirstChar { it.uppercase() }
                    )
                }
                delay(1000)
            }
        }
    }

    private fun observePendingEvents() {
        viewModelScope.launch {
            attendanceRepository.observePendingCount()
                .collect { count ->
                    _uiState.update { it.copy(pendingSyncCount = count) }
                }
        }
    }

    private fun observeLatestEvent() {
        viewModelScope.launch {
            attendanceRepository.observeLatestEvent(authUser.id)
                .collect { event ->
                    _uiState.update { it.copy(latestEvent = event) }
                }
        }
    }

    /**
     * Dispara el flujo de marcación con autenticación obligatoria por huella dactilar.
     */
    fun recordClockIn(activity: FragmentActivity) {
        _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }

        val payload = "CLOCK_IN|${authUser.id}|$deviceId|${System.currentTimeMillis()}"

        biometricAuthManager.authenticateAndSign(
            activity = activity,
            payload = payload,
            onResult = { result ->
                when (result) {
                    is BiometricAuthResult.Success -> {
                        saveAttendanceEvent(result.signatureBase64)
                    }
                    is BiometricAuthResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = "Autenticación fallida: ${result.errorMessage}"
                            )
                        }
                    }
                    is BiometricAuthResult.Cancelled -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = "Marcación cancelada por el usuario"
                            )
                        }
                    }
                    is BiometricAuthResult.HardwareUnavailable -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = "Sensor de huella dactilar no disponible"
                            )
                        }
                    }
                }
            }
        )
    }

    private fun saveAttendanceEvent(signatureBase64: String) {
        viewModelScope.launch {
            val result = attendanceRepository.recordClockIn(
                employeeId = authUser.id,
                deviceId = deviceId,
                biometricSignature = signatureBase64
            )

            result.fold(
                onSuccess = { entity ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            successMessage = "¡Entrada registrada con éxito! Guardada localmente.",
                            errorMessage = null
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Error al guardar en base local: ${error.localizedMessage}"
                        )
                    }
                }
            )
        }
    }

    fun dismissMessage() {
        _uiState.update { it.copy(successMessage = null, errorMessage = null) }
    }
}
