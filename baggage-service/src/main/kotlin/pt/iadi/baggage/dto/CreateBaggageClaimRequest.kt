package pt.iadi.baggage.dto

data class CreateBaggageClaimRequest(
    val passengerId: Long,
    val bookingId: Long,
    val flightId: Long
)
