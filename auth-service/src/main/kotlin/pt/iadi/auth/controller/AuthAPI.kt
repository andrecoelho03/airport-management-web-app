package pt.iadi.auth.controller

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import pt.iadi.auth.dto.AuthResponse
import pt.iadi.auth.dto.OauthLoginRequest
import pt.iadi.auth.dto.StaffLoginRequest
import pt.iadi.auth.dto.UpdateAppUserRequest

@RequestMapping("/api/auth")
interface AuthAPI {

    @PostMapping("/login")
    fun staffLogin(@RequestBody request: StaffLoginRequest): ResponseEntity<AuthResponse>

    @PostMapping("/login/oauth2")
    fun passengerAuth(@RequestBody request: OauthLoginRequest): ResponseEntity<AuthResponse>

    @PatchMapping("/users/{id}")
    fun updateAppUser(
        @PathVariable id: Long,
        @RequestBody request: UpdateAppUserRequest
    ): ResponseEntity<Void>
}