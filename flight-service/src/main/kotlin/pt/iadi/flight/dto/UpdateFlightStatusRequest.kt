package pt.iadi.flight.dto

import java.time.LocalDateTime
import jakarta.validation.constraints.NotBlank

data class UpdateFlightStatusRequest(
    @field:NotBlank
    val status:String
)
