package pt.iadi.booking.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Positive


data class CreateTicketRequest(
    @field:Positive(message = "Passenger ID must be valid")
    val passengerId: Long,

    @field:NotBlank(message = "Ticket travel class must not be blank")
    val travelClass: String
)