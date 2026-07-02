package pt.iadi.passenger.controller

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import pt.iadi.passenger.dto.CreatePassengerRequest
import pt.iadi.passenger.dto.CreateTravelDocumentRequest
import pt.iadi.passenger.dto.PassengerResponse
import pt.iadi.passenger.dto.SearchPassengerRequest
import pt.iadi.passenger.dto.TravelDocumentResponse

@RequestMapping("/api/passengers")
interface PassengerAPI {

    @GetMapping("/{id}")
    fun getPassengerById(@PathVariable id: Long): ResponseEntity<PassengerResponse>

    @GetMapping
    fun searchPassengers(@ModelAttribute filter: SearchPassengerRequest): ResponseEntity<List<PassengerResponse>>

    @PostMapping
    fun createPassenger(@RequestBody request: CreatePassengerRequest): ResponseEntity<PassengerResponse>

    @PostMapping("/{id}/travel-documents")
    fun addTravelDocument(
        @PathVariable id: Long,
        @RequestBody request: CreateTravelDocumentRequest
    ): ResponseEntity<TravelDocumentResponse>
}