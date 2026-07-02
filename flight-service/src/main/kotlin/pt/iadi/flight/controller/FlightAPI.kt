package pt.iadi.flight.controller

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import pt.iadi.flight.dto.CreateFlightRequest
import pt.iadi.flight.dto.FlightResponse 
import pt.iadi.flight.dto.SearchFlightRequest
import pt.iadi.flight.dto.UpdateFlightStatusRequest
import jakarta.validation.Valid

@RequestMapping("/api/flights")
interface FlightAPI {

    @PostMapping
    fun createFlight(@RequestBody flight: CreateFlightRequest): ResponseEntity<FlightResponse>

    @GetMapping
    fun listFlights(@ModelAttribute filter: SearchFlightRequest): ResponseEntity<List<FlightResponse>>

    @GetMapping("/{id}")
    fun getFlightById(@PathVariable id: Long): ResponseEntity<FlightResponse>

    @PatchMapping("/{id}")
    fun  updateFlightStatus(@PathVariable id: Long, @Valid @RequestBody request: UpdateFlightStatusRequest): ResponseEntity<FlightResponse>
}
