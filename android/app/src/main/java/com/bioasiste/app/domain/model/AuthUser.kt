package com.bioasiste.app.domain.model

/**
 * Representa al empleado autenticado en el sistema BioAsiste.
 */
data class AuthUser(
    val id: String,
    val email: String,
    val firstName: String,
    val lastName: String,
    val role: String,
    val department: String,
    val token: String
)
