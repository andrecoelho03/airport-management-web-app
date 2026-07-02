package pt.iadi.webapp.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Positive
import jakarta.validation.constraints.PositiveOrZero
import org.springframework.format.annotation.DateTimeFormat
import java.time.LocalDateTime

/**
 * Form para AIRLINE_REP criar um voo.
 * Usado em /flights/new (GET) + /flights (POST).
 */
data class FlightForm(
    @field:NotBlank(message = "Flight number is required")
    val flightNumber: String? = null,

    @field:NotBlank(message = "Route is required")
    val route: String? = null,

    @field:NotBlank(message = "Origin is required")
    val origin: String? = null,

    @field:NotBlank(message = "Destination is required")
    val destination: String? = null,


    @field:NotNull(message = "Airline is required")
    @field:Positive
    val airlineId: Long? = null,

    @field:NotNull(message = "Aircraft type is required")
    @field:Positive
    val aircraftTypeId: Long? = null,

    @field:NotNull
    @field:DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    val scheduleDeparture: LocalDateTime? = null,

    @field:NotNull
    @field:DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    val scheduleArrival: LocalDateTime? = null,

    @field:PositiveOrZero(message = "Operation days must be >= 0")
    val operationDays: Int? = null
) {
    fun toRequest(): CreateFlightRequest = CreateFlightRequest(
        flightNumber = flightNumber!!,
        route = route!!,
        origin = origin!!,
        destination = destination!!,
        dateOfOperation = null,
        airlineId = airlineId!!,
        aircraftTypeId = aircraftTypeId!!,
        scheduleDeparture = scheduleDeparture!!,
        scheduleArrival = scheduleArrival!!,
        operationDays = operationDays ?: 0
    )
}
