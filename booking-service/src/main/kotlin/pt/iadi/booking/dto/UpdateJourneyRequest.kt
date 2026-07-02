package pt.iadi.booking.dto

data class UpdateJourneyRequest(
    val state: String? = null,
    val baggageClaimId: Long? = null
)
