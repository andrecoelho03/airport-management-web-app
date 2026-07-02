package pt.iadi.gateway.dto

data class AuthResponse(
    val id: Long,
    val username: String,
    val role: String,
    val passengerId: Long?,
    val airlineId: Long?,
    val token: String
)
