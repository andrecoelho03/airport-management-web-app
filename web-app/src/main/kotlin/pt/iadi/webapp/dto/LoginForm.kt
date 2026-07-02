package pt.iadi.webapp.dto

import jakarta.validation.constraints.NotBlank

/**
 * DTO do formulario de login (Thymeleaf).
 * NUNCA usar a entidade de dominio diretamente.
 */
data class LoginForm(
    @field:NotBlank(message = "Username is required")
    val username: String? = null,

    @field:NotBlank(message = "Password is required")
    val password: String? = null
)

// ===== Pedidos enviados ao auth-service (via gateway) =====

data class StaffLoginRequest(
    val username: String,
    val password: String
)

data class GithubLoginRequest(
    val oauthId: String,
    val username: String
)

// ===== Resposta do auth-service =====

/*data class LoginResponse(
    val token: String
)*/


data class LoginResponse(
    val id: Long,
    val username: String,
    val role: String,
    val passengerId: Long?,
    val airlineId: Long?,
    val token: String
)
