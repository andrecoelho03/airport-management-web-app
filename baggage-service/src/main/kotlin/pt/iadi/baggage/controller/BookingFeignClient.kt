package pt.iadi.baggage.controller

import org.springframework.cloud.openfeign.FeignClient
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import pt.iadi.baggage.config.FeignConfig
import pt.iadi.baggage.dto.BookingResponse

@FeignClient(name = "booking-service", configuration = [FeignConfig::class])
interface BookingFeignClient {
    @GetMapping("/api/bookings/{id}")
    fun getBookingById(
        @PathVariable id: Long
    ): BookingResponse
}