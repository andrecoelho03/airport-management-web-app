package pt.iadi.booking.dto

data class BaggageClaimResponse(
    val id: Long,
    val receiptIssued: Boolean,
    val passengerId: Long,
    val bookingId: Long,
    val flightId: Long
)
