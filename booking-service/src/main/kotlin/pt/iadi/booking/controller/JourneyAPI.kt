package pt.iadi.booking.controller

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import pt.iadi.booking.dto.JourneyResponse
import pt.iadi.booking.dto.SearchJourneyRequest
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.RequestParam
import pt.iadi.booking.domain.Ticket
import pt.iadi.booking.dto.CreateTicketRequest
import pt.iadi.booking.dto.TicketResponse
import pt.iadi.booking.dto.UpdateJourneyRequest
import pt.iadi.booking.dto.UpdateTicketRequest

@RequestMapping("/api/journeys")
interface JourneyAPI {

    @GetMapping(params = ["current=true"])
    fun getCurrentJourney(): ResponseEntity<JourneyResponse>

    @GetMapping("/{id}")
    fun getJourneyById(@PathVariable id: Long): ResponseEntity<JourneyResponse>

    @GetMapping
    fun listJourneys(@ModelAttribute filter: SearchJourneyRequest): ResponseEntity<List<JourneyResponse>>

    @PatchMapping
    fun updateJourneysByFlight(@RequestParam flightId: Long, @RequestBody update: UpdateJourneyRequest): ResponseEntity<JourneyResponse>

    @PatchMapping("/{id}")
    fun updateJourney(@PathVariable id: Long, @RequestBody update: UpdateJourneyRequest): ResponseEntity<JourneyResponse>
}