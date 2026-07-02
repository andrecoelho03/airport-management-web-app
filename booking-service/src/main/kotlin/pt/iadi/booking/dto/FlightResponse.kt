package pt.iadi.booking.dto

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
    val aircraftTypeId: Long
)
