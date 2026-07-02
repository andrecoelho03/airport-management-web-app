package pt.iadi.auth.exception

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class GlobalExceptionHandler {

    /*@ExceptionHandler(ResourceAlreadyExistsException::class)
    fun handleConflict(ex: Exception): ResponseEntity<ErrorResponse> {
        val msg = ex.message ?: "Resource already exists"
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(ErrorResponse("CONFLICT", msg))
    }*/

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

    @ExceptionHandler(WrongPasswordException::class)
    fun handleUnauthorized(ex: Exception): ResponseEntity<ErrorResponse> {
        val msg = ex.message ?: "Unauthorized request"
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body(ErrorResponse("UNAUTHORIZED", msg))
    }
}