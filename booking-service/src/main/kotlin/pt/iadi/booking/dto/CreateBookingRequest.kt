package pt.iadi.booking.dto

import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Positive

data class CreateBookingRequest(
    @field:Positive
    val passengerId: Long? = null,

    @field:Positive
    val flightId: Long,

    @field:NotBlank(message = "Travel class is required")
    val travelClass: String,
)
