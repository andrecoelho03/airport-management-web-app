package pt.iadi.booking.dto

data class BookingResponse(
    val id: Long,
    val status: String,
    val bookingReference: String,
    val passengerId: Long,
    val flightId: Long,
    val tickets: List<TicketResponse> = emptyList()
)
