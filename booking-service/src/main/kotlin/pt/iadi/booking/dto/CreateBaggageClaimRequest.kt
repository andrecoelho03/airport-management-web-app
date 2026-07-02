package pt.iadi.booking.dto

data class CreateBaggageClaimRequest(
    val passengerId: Long,
    val bookingId: Long,
    val flightId: Long
)
