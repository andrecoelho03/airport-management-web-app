package pt.iadi.baggage.dto

data class SearchBaggageClaimRequest(
    val passengerId: Long? = null,
    val flightId: Long? = null,
    val bookingId: Long? = null,
    val receiptIssued: Boolean? = null
)
