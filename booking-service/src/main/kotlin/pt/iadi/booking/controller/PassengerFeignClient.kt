package pt.iadi.booking.controller

import org.springframework.cloud.openfeign.FeignClient
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import pt.iadi.booking.config.FeignConfig
import pt.iadi.booking.dto.PassengerResponse

@FeignClient(name = "passenger-service", configuration = [FeignConfig::class])
interface PassengerFeignClient {
    @GetMapping("/api/passengers/{id}")
    fun getPassengerById(
        @PathVariable id: Long
    ): PassengerResponse
}