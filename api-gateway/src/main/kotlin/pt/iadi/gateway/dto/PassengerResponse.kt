package pt.iadi.gateway.dto

data class PassengerResponse(
    val id: Long,
    val email: String? = null,
    val name: String? = null,
    val travelDocuments: List<TravelDocumentResponse> = emptyList()
)
