package pt.iadi.webapp.dto

import jakarta.validation.constraints.NotBlank

data class CheckinForm(
    @field:NotBlank(message = "Seat is required")
    val seat: String? = null,

    @field:NotBlank(message = "Travel class is required")
    val travelClass: String? = null
) {
    fun toRequest(): UpdateTicketRequest =
        UpdateTicketRequest(
            seat = seat,
            travelClass = travelClass,
            price = null
        )
}