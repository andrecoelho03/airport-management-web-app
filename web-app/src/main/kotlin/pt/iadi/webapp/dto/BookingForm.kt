package pt.iadi.webapp.dto

import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Positive
import jakarta.validation.constraints.PositiveOrZero
import jakarta.validation.constraints.Size

/**
 * Form para PASSENGER criar uma reserva.
 * Usado em /bookings/new (GET) + /bookings (POST).
 *
 * Suporta booking de grupo: lista de tickets, 1 ticket = 1 passageiro.
 */
data class BookingForm(
    @field:NotNull(message = "Flight is required")
    @field:Positive
    var flightId: Long? = null,

    var passengerId: Long? = null,

    @field:NotBlank(message = "Travel class is required")
    var travelClass: String? = null
) {
    fun toRequest(): CreateBookingRequest = CreateBookingRequest(
        passengerId = passengerId,
        flightId = flightId!!,
        travelClass = travelClass!!
    )
}

/**
 * 1 ticket dentro do form de booking.
 */
data class TicketFormItem(
    // ID do passageiro do ticket. Preenchido no controller se for o principal.
    var passengerId: Long? = null,

    @field:NotBlank(message = "Travel class is required")
    val travelClass: String? = null
) {
    fun toRequest(): CreateTicketRequest = CreateTicketRequest(
        passengerId = passengerId!!,
        travelClass = travelClass!!
    )
}

/**
 * Form to add multiple tickets to existing booking
 */
data class AddTicketsForm(
    @field:NotEmpty(message = "At least one ticket is required")
    @field:Valid
    var tickets: MutableList<TicketFormItem> = mutableListOf(TicketFormItem())
)
