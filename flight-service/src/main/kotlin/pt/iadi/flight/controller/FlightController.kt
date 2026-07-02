package pt.iadi.flight.controller

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.RestController
import pt.iadi.flight.dto.CreateFlightRequest
import pt.iadi.flight.dto.SearchFlightRequest
import pt.iadi.flight.dto.FlightResponse
import pt.iadi.flight.service.FlightService
import pt.iadi.flight.dto.UpdateFlightStatusRequest

@RestController
class FlightController(private val flightService: FlightService) : FlightAPI {

    // 1. As an Airline Representative, I want to create flights so that they can be booked by passengers
    @PreAuthorize("hasRole('AIRPORT_ADMIN') or (hasRole('AIRLINE_REP') and @flightService.isFromAirline(#flight.airlineId))")
    override fun createFlight(flight: CreateFlightRequest): ResponseEntity<FlightResponse> {
        val result = flightService.createFlight(flight)

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(result)
    }

    // 2. As a Passenger, I want to search for flights by origin, destination, and travel date so that I can plan my trip
    @PreAuthorize("hasAnyRole('PASSENGER', 'AIRLINE_REP', 'CHECKIN_AGENT', 'AIRPORT_ADMIN')")
    override fun listFlights(filter: SearchFlightRequest): ResponseEntity<List<FlightResponse>> {
        val result = flightService.listFlights(filter)

        return ResponseEntity.ok(result)
    }

    @PreAuthorize("hasAnyRole('PASSENGER', 'AIRLINE_REP', 'CHECKIN_AGENT', 'AIRPORT_ADMIN')")
    override fun getFlightById(id: Long): ResponseEntity<FlightResponse> {
        val result = flightService.getFlightById(id)

        return ResponseEntity.ok(result)
    }

    // 10. As an Airport Administrator, I want to update a flight’s operational status (e.g., scheduled, in-flight, arrived) so that its real-time progress is accurately tracked
    @PreAuthorize("hasRole('AIRPORT_ADMIN')")
    override fun  updateFlightStatus(id: Long, request: UpdateFlightStatusRequest): ResponseEntity<FlightResponse> {
        val result = flightService.updateFlightStatus(id, request)

        return ResponseEntity.ok(result)
    }

}
