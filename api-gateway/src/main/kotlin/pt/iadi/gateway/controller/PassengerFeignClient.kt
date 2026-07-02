package pt.iadi.gateway.controller

import org.springframework.cloud.openfeign.FeignClient
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import pt.iadi.gateway.dto.AuthResponse
import pt.iadi.gateway.dto.CreatePassengerRequest
import pt.iadi.gateway.dto.OauthLoginRequest
import pt.iadi.gateway.dto.PassengerResponse

@FeignClient(name = "passenger-service")
interface PassengerFeignClient {
    @PostMapping("/api/passengers")
    fun createPassenger(
        @RequestBody request: CreatePassengerRequest,
        @RequestHeader("Authorization") token: String
    ): PassengerResponse
}