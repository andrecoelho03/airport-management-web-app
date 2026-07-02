package pt.iadi.flight.dto

import java.time.LocalDateTime

data class CreateFlightRequest(
    val flightNumber: String,
    val route: String,
    val origin: String,
    val destination: String,
    val dateOfOperation: LocalDateTime? = null,
    val airlineId: Long,
    val aircraftTypeId: Long,
    val scheduleDeparture: LocalDateTime,
    val scheduleArrival: LocalDateTime,
    val operationDays: Int
)
