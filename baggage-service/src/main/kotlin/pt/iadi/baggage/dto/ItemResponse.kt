package pt.iadi.baggage.dto

data class ItemResponse(
    val id: Long,
    val tagNumber: Int,
    val baggageClaimId: Long
)
