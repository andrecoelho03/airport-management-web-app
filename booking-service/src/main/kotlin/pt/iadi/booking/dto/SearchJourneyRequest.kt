package pt.iadi.booking.dto

data class SearchJourneyRequest(
    val state: String? = null,
    val bookingId: Long? = null,
    val flightId: Long? = null,
    val passengerId: Long? = null
)
