package pt.iadi.passenger.exception

data class ErrorResponse(
    val error: String,
    val message: String
)