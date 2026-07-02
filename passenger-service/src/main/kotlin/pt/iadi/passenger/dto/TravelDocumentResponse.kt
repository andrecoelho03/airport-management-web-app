package pt.iadi.passenger.dto

data class TravelDocumentResponse(
    val id: Long,
    val type: String,
    val issueCountry: String,
    val documentNumber: String
)
