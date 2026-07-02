package pt.iadi.flight.controller

import org.springframework.cloud.openfeign.FeignClient
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import pt.iadi.flight.config.FeignConfig
import pt.iadi.flight.dto.AircraftTypeResponse
import pt.iadi.flight.dto.AirlineResponse

@FeignClient(name = "airline-service", configuration = [FeignConfig::class])
interface AirlineFeignClient {
    @GetMapping("/api/airlines/{id}")
    fun getAirlineById(
        @PathVariable("id") id: Long
    ): AirlineResponse

    @GetMapping("/api/airlines/{id}/aircraft-types/{typeId}")
    fun getAircraftTypeById(
        @PathVariable("id") id: Long,
        @PathVariable("typeId") typeId: Long
    ): AircraftTypeResponse
}