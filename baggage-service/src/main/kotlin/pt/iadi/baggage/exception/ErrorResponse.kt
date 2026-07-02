package pt.iadi.baggage.exception

data class ErrorResponse(
    val error: String,
    val message: String
)