package pt.iadi.baggage.controller

import org.springframework.cloud.openfeign.FeignClient
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import pt.iadi.baggage.config.FeignConfig
import pt.iadi.baggage.dto.FlightResponse

@FeignClient(name = "flight-service", configuration = [FeignConfig::class])
interface FlightFeignClient {
    @GetMapping("/api/flights/{id}")
    fun getFlightById(
        @PathVariable id: Long
    ): FlightResponse
}