package pt.iadi.airline.controller

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
//import pt.iadi.airline.dto.Request
import pt.iadi.airline.dto.AirlineResponse
import pt.iadi.airline.dto.AircraftTypeResponse

@RequestMapping("/api/airlines")
interface AirlineAPI {

    @GetMapping("/{id}")
    fun getAirlineById(@PathVariable("id")id: Long): ResponseEntity<AirlineResponse>

    @GetMapping("/{id}/aircraft-types/{typeId}")
    fun getAircraftTypeById(@PathVariable("id") id: Long, @PathVariable("typeId") typeId: Long): ResponseEntity<AircraftTypeResponse>
}
