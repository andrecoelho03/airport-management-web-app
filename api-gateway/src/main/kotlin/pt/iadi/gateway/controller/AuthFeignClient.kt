package pt.iadi.gateway.controller

import org.springframework.cloud.openfeign.FeignClient
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import pt.iadi.gateway.dto.AuthResponse
import pt.iadi.gateway.dto.OauthLoginRequest
import pt.iadi.gateway.dto.UpdateAppUserRequest

@FeignClient(name = "auth-service")
interface AuthFeignClient {
    @PostMapping("/api/auth/login/oauth2")
    fun passengerAuth(
        @RequestBody request: OauthLoginRequest
    ): AuthResponse

    @PatchMapping("/api/auth/users/{id}")
    fun updateAppUser(
        @PathVariable id: Long,
        @RequestBody request: UpdateAppUserRequest
    )
}