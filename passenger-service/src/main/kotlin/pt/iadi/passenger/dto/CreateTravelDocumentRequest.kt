package pt.iadi.passenger.dto

data class CreateTravelDocumentRequest(
    val type: String,           // PASSPORT, ID_CARD, etc.
    val issueCountry: String,
    val documentNumber: String
)
