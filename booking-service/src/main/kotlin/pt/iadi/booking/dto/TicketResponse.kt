package pt.iadi.booking.dto

data class TicketResponse(
    val id: Long,
    val seat: String?,
    val travelClass: String,
    val price: Double,
    val passengerId: Long,
    val bookingId: Long
)
