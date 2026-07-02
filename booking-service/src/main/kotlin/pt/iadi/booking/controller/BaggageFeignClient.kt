package pt.iadi.booking.controller

import org.springframework.cloud.openfeign.FeignClient
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import pt.iadi.booking.config.FeignConfig
import pt.iadi.booking.dto.BaggageClaimResponse
import pt.iadi.booking.dto.CreateBaggageClaimRequest

@FeignClient(name = "baggage-service", configuration = [FeignConfig::class])
interface BaggageFeignClient {
    @PostMapping("/api/baggage-claims")
    fun createBaggageClaim(
        @RequestBody baggageClaim: CreateBaggageClaimRequest
    ): BaggageClaimResponse
}