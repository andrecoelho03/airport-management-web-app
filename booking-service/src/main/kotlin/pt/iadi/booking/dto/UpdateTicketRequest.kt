package pt.iadi.booking.dto

data class UpdateTicketRequest(
    val seat: String?,
    val travelClass: String?,
    val price: Double?,
)
