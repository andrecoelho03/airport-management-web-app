package pt.iadi.booking.dto

data class SearchBookingRequest(
    val passengerId: Long? = null,
    val flightId: Long? = null,
    val status: String? = null,
    val bookingReference: String? = null
)
