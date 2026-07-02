package pt.iadi.airline.dto

data class AircraftTypeResponse(
    val id: Long,
    val model: String,
    val airlineId: Long
)
