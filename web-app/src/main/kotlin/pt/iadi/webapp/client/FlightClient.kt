package pt.iadi.webapp.client

import org.springframework.cloud.openfeign.FeignClient
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import pt.iadi.webapp.dto.CreateFlightRequest
import pt.iadi.webapp.dto.FlightResponse
import pt.iadi.webapp.dto.SearchFlightFilter
import org.springframework.cloud.openfeign.SpringQueryMap
import pt.iadi.webapp.dto.UpdateFlightStatusRequest

@FeignClient(
    name = "flight-client",
    url = "\${api.gateway.url}",
    configuration = [FeignConfig::class]
)
interface FlightClient {

    @GetMapping("/api/flights")
    fun listFlights(
        @SpringQueryMap filter: SearchFlightFilter
    ): List<FlightResponse>

    @GetMapping("/api/flights/{id}")
    fun getFlightById(
        @PathVariable id: Long
    ): FlightResponse

    @PostMapping("/api/flights")
    fun createFlight(
        @RequestBody request: CreateFlightRequest
    ): FlightResponse

    @PatchMapping("/api/flights/{id}")
    fun updateFlightStatus(
        @PathVariable id: Long,
        @RequestBody request: UpdateFlightStatusRequest
    ): FlightResponse
}