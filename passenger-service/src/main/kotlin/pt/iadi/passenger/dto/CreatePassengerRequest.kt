package pt.iadi.passenger.dto

data class CreatePassengerRequest(
    val email: String? = null,
    val name: String? = null
)