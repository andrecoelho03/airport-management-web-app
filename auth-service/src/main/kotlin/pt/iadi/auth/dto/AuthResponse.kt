package pt.iadi.auth.dto

data class AuthResponse(
    val id: Long,
    val username: String,
    val role: String,
    val passengerId: Long?,
    val airlineId: Long?,
    val token: String
)
