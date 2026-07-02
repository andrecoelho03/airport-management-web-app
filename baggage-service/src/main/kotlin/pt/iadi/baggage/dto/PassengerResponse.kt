package pt.iadi.baggage.dto

data class PassengerResponse(
    val id: Long,
    val email: String? = null,
    val travelDocuments: List<TravelDocumentResponse> = emptyList()
)
