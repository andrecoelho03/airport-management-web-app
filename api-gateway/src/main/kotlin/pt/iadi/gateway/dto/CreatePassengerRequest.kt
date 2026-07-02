package pt.iadi.gateway.dto

data class CreatePassengerRequest(
    val email: String? = null,
    val name: String? = null
)