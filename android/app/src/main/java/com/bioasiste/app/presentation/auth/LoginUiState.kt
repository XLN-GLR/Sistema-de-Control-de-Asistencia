package com.bioasiste.app.presentation.auth

import com.bioasiste.app.domain.model.AuthUser

/**
 * Estados de la pantalla de autenticación según DESIGN.md.
 */
sealed interface LoginUiState {
    object Idle : LoginUiState
    object Loading : LoginUiState
    data class Success(val user: AuthUser) : LoginUiState
    data class Error(val message: String) : LoginUiState
    data class DeviceIncompatible(val message: String) : LoginUiState
}
