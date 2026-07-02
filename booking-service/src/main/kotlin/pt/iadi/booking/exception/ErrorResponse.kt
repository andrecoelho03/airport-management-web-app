package pt.iadi.booking.exception

data class ErrorResponse(
    val error: String,
    val message: String
)