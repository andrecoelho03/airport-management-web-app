package pt.iadi.booking.controller

import org.springframework.cloud.openfeign.FeignClient
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import pt.iadi.booking.config.FeignConfig
import pt.iadi.booking.dto.FlightResponse

@FeignClient(name = "flight-service", configuration = [FeignConfig::class])
interface FlightFeignClient {
    @GetMapping("/api/flights/{id}")
    fun getFlightById(
        @PathVariable id: Long
    ): FlightResponse
}