package pt.iadi.booking.dto

data class PassengerResponse(
    val id: Long,
    val email: String? = null,
    val travelDocuments: List<TravelDocumentResponse> = emptyList()
)
