package pt.iadi.passenger.controller

import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import pt.iadi.passenger.dto.CreatePassengerRequest
import pt.iadi.passenger.dto.CreateTravelDocumentRequest
import pt.iadi.passenger.dto.PassengerResponse
import pt.iadi.passenger.dto.SearchPassengerRequest
import pt.iadi.passenger.dto.TravelDocumentResponse
import pt.iadi.passenger.service.PassengerService

@RestController
class PassengerController(private val passengerService: PassengerService) : PassengerAPI {

    @PreAuthorize("hasAnyRole('PASSENGER', 'CHECKIN_AGENT', 'AIRPORT_ADMIN')")
    override fun getPassengerById(id: Long): ResponseEntity<PassengerResponse> {
        val result = passengerService.getPassengerById(id)
        return ResponseEntity.ok(result)
    }

    // 7. As a Check-in Agent, I want to look up passengers so that I can assist them
    @PreAuthorize("hasAnyRole('CHECKIN_AGENT', 'AIRPORT_ADMIN')")
    override fun searchPassengers(filter: SearchPassengerRequest): ResponseEntity<List<PassengerResponse>> {
        val result = passengerService.searchPassengers(filter)
        return ResponseEntity.ok(result)
    }

    // Called during OAuth2 first login — creates passenger profile
    @PreAuthorize("hasRole('PASSENGER')")
    override fun createPassenger(@RequestBody request: CreatePassengerRequest): ResponseEntity<PassengerResponse> {
        val result = passengerService.createPassenger(request)
        return ResponseEntity.ok(result)
    }

    // Passenger adds their own travel documents (passport, id card, etc.)
    @PreAuthorize("hasRole('PASSENGER')")
    override fun addTravelDocument(
        id: Long,
        request: CreateTravelDocumentRequest
    ): ResponseEntity<TravelDocumentResponse> {
        val result = passengerService.addTravelDocument(id, request)
        return ResponseEntity.ok(result)
    }
}