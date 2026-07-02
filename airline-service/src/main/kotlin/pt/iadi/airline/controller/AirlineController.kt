package pt.iadi.airline.controller

import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.RestController
import pt.iadi.airline.dto.AirlineResponse
import pt.iadi.airline.dto.AircraftTypeResponse
import pt.iadi.airline.service.AirlineService

@RestController
class AirlineController(private val airlineService: AirlineService) : AirlineAPI {

    @PreAuthorize("hasAnyRole('PASSENGER', 'AIRLINE_REP', 'CHECKIN_AGENT', 'AIRPORT_ADMIN')")
    override fun getAirlineById(id: Long): ResponseEntity<AirlineResponse> {
        val result = airlineService.getAirlineById(id)

        return ResponseEntity.ok(result)
    }

    @PreAuthorize("hasAnyRole('PASSENGER', 'AIRLINE_REP', 'CHECKIN_AGENT', 'AIRPORT_ADMIN')")
    override fun getAircraftTypeById( id: Long, typeId: Long): ResponseEntity<AircraftTypeResponse> {
        val result = airlineService.getAircraftTypeById(id, typeId)

        return ResponseEntity.ok(result)
    }
    
}

