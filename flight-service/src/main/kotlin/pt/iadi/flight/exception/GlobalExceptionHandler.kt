package pt.iadi.flight.exception

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(ResourceAlreadyExistsException::class)
    fun handleConflict(ex: Exception): ResponseEntity<ErrorResponse> {
        val msg = ex.message ?: "Resource already exists"
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(ErrorResponse("CONFLICT", msg))
    }

    @ExceptionHandler(NoSuchElementException::class)
    fun handleNotFound(ex: Exception): ResponseEntity<ErrorResponse> {
        val msg = ex.message ?: "Resource not found"
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(ErrorResponse("NOT_FOUND", msg))
    }

    @ExceptionHandler(IllegalArgumentException::class)
    fun handleBadRequest(ex: Exception): ResponseEntity<ErrorResponse> {
        val msg = ex.message ?: "Bad Request"
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(ErrorResponse("BAD_REQUEST", msg))
    }

    @ExceptionHandler(ServiceUnavailableException::class)
    fun handleServerUnavailableError(ex: Exception): ResponseEntity<ErrorResponse> {
        val msg = ex.message ?: "Server Unavailable Error"
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(ErrorResponse("SERVICE_UNAVAILABLE_ERROR", msg))
    }
}