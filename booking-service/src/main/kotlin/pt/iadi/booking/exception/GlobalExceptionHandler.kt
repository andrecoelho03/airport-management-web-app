package pt.iadi.booking.exception

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.MethodArgumentNotValidException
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

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(ex: MethodArgumentNotValidException): ResponseEntity<ErrorResponse> {
        val msg = ex.bindingResult.fieldErrors.joinToString("; ") { "${it.field}: ${it.defaultMessage}" }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(ErrorResponse("BAD_REQUEST", msg))
    }
    @ExceptionHandler(UnauthorizedException::class)
    fun handleUnauthorized(ex: Exception): ResponseEntity<ErrorResponse> {
        val msg = ex.message ?: "Unauthorized"
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body(ErrorResponse("UNAUTHORIZED", msg))
    }

    @ExceptionHandler(SecurityException::class)
    fun handleForbidden(ex: Exception): ResponseEntity<ErrorResponse> {
        val msg = ex.message ?: "Forbidden"
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body(ErrorResponse("FORBIDDEN", msg))
    }

    @ExceptionHandler(ServiceUnavailableException::class)
    fun handleServerUnavailableError(ex: Exception): ResponseEntity<ErrorResponse> {
        val msg = ex.message ?: "Server Unavailable Error"
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(ErrorResponse("SERVICE_UNAVAILABLE_ERROR", msg))
    }
}