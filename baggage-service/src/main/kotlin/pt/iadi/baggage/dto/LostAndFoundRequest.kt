package pt.iadi.baggage.dto

data class LostAndFoundRequest(
    val baggageClaimId: Long,
    val passengerId: Long? = null,
    val description: String
)