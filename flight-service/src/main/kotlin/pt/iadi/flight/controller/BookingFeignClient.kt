package pt.iadi.flight.controller

import org.springframework.cloud.openfeign.FeignClient
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import pt.iadi.flight.config.FeignConfig
import pt.iadi.flight.dto.AirlineResponse
import pt.iadi.flight.dto.JourneyResponse
import pt.iadi.flight.dto.UpdateJourneyRequest

@FeignClient(name = "booking-service", configuration = [FeignConfig::class])
interface BookingFeignClient {
    @PatchMapping("/api/journeys")
    fun updateJourneysByFlight(
        @RequestParam flightId: Long,
        @RequestBody request: UpdateJourneyRequest
    )
}