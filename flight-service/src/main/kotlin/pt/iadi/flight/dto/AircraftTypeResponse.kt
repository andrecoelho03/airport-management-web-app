package pt.iadi.flight.dto

data class AircraftTypeResponse(
    val id: Long,
    val model: String,
    val airlineId: Long
)
