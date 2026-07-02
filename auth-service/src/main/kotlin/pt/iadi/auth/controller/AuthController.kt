package pt.iadi.auth.controller

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RestController
import pt.iadi.auth.dto.AuthResponse
import pt.iadi.auth.dto.OauthLoginRequest
import pt.iadi.auth.dto.StaffLoginRequest
import pt.iadi.auth.dto.UpdateAppUserRequest
import pt.iadi.auth.service.AuthService

@RestController
class AuthController(private val authService: AuthService) : AuthAPI {

    override fun staffLogin(request: StaffLoginRequest): ResponseEntity<AuthResponse> {
        val result = authService.staffLogin(request)
        return ResponseEntity.ok(result)
    }

    override fun passengerAuth(request: OauthLoginRequest): ResponseEntity<AuthResponse> {
        val result = authService.passengerAuth(request)
        return ResponseEntity.ok(result)
    }

    override fun updateAppUser(id: Long, request: UpdateAppUserRequest): ResponseEntity<Void> {
        authService.updateAppUser(id, request)
        return ResponseEntity.noContent().build()
    }
}