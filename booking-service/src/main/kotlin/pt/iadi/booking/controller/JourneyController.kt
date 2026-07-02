package pt.iadi.booking.controller

import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.RestController
import pt.iadi.booking.dto.JourneyResponse
import pt.iadi.booking.dto.SearchJourneyRequest
import pt.iadi.booking.dto.UpdateJourneyRequest
import pt.iadi.booking.service.JourneyService


@RestController
class JourneyController(private val journeyService: JourneyService) : JourneyAPI {

    // 11. As a Passenger, I want to view my journeys so that I can track my travel progress
    @PreAuthorize("hasAnyRole('PASSENGER', 'CHECKIN_AGENT', 'AIRPORT_ADMIN')")
    override fun listJourneys(filter: SearchJourneyRequest): ResponseEntity<List<JourneyResponse>> {
        val result = journeyService.listJourneys(filter)

        return ResponseEntity.ok(result)
    }

    @PreAuthorize("hasRole('AIRPORT_ADMIN')")
    override fun updateJourneysByFlight(flightId: Long, update: UpdateJourneyRequest): ResponseEntity<JourneyResponse> {
        journeyService.updateJourneysByFlight(flightId, update)

        return ResponseEntity.ok().build()
    }

    // 12. As a Passenger, I want to view the details of my current journey so that I know my current status
    @PreAuthorize("hasRole('PASSENGER')")
    override fun getCurrentJourney(): ResponseEntity<JourneyResponse> {
        val result = journeyService.getCurrentJourney()

        return ResponseEntity.ok(result)
    }

    @PreAuthorize("hasAnyRole('AIRPORT_ADMIN', 'CHECKIN_AGENT') or (hasRole('PASSENGER') and @journeyService.isJourneyOwner(#id))")
    override fun getJourneyById(id: Long): ResponseEntity<JourneyResponse> {
        val result = journeyService.getJourney(id)

        return ResponseEntity.ok(result)
    }

    @PreAuthorize("hasRole('AIRPORT_ADMIN') or (hasRole('PASSENGER') and @journeyService.isJourneyOwner(#id))")
    override fun updateJourney(id: Long, update: UpdateJourneyRequest): ResponseEntity<JourneyResponse> {
        val result = journeyService.updateJourney(id, update)
        return ResponseEntity.ok(result)
    }
}