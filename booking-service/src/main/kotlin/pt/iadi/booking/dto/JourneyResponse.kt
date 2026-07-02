package pt.iadi.booking.dto

import java.time.LocalDateTime

data class JourneyResponse(
    val id: Long,
    val state: String,
    val bookingId: Long,
    val flightId: Long,
    val passengerId: Long,
    val baggageClaimId: Long?
)
