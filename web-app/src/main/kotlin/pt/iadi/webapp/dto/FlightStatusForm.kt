package pt.iadi.webapp.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern

/**
 * Form para AIRPORT_ADMIN atualizar o status operacional de um voo.
 * Usado em /flights/{id}/edit (GET) + /flights/{id} (PUT via _method).
 */
data class FlightStatusForm(
    @field:NotBlank(message = "Status is required")
    @field:Pattern(
        regexp = "SCHEDULED|BOARDING|IN_FLIGHT|ARRIVED|CANCELLED|DELAYED",
        message = "Invalid status"
    )
    val status: String? = null
) {
    fun toRequest(): UpdateFlightStatusRequest =
        UpdateFlightStatusRequest(status = status!!)
}
