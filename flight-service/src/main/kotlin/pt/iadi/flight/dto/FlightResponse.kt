package pt.iadi.flight.dto

import java.time.LocalDateTime

data class FlightResponse(
    val id: Long,
    val flightNumber: String,
    val route: String,
    val origin: String,
    val destination: String,
    val status: String,
    val dateOfOperation: LocalDateTime,
    val airlineId: Long,
    val aircraftTypeId: Long,
    val scheduleDeparture: LocalDateTime,
    val scheduleArrival: LocalDateTime,
    val operationDays: Int
)