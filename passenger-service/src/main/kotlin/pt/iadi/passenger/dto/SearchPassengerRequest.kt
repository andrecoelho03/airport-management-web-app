package pt.iadi.passenger.dto

data class SearchPassengerRequest(
    val email: String? = null,
    val documentNumber: String? = null
)