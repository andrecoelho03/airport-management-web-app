package pt.iadi.baggage.dto

data class LostAndFoundResponse(
    val id: Long,
    val description: String,
    val status: String,
    val baggageClaimId: Long,
    val passengerId: Long,
    val itemId: Long?
)
