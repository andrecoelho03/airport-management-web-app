package pt.iadi.flight.exception

data class ErrorResponse(
    val error: String,
    val message: String
)