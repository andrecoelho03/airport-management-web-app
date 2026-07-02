package pt.iadi.booking.dto

data class TravelDocumentResponse(
    val id: Long,
    val type: String,
    val issueCountry: String,
    val documentNumber: String
)
