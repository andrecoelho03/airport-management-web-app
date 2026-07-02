package pt.iadi.baggage.controller

import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import pt.iadi.baggage.dto.BaggageClaimResponse
import pt.iadi.baggage.dto.CreateBaggageClaimRequest
import pt.iadi.baggage.dto.SearchBaggageClaimRequest

@RequestMapping("/api/baggage-claims")
interface BaggageClaimAPI {

    @GetMapping
    fun listBaggageClaims(
        @ModelAttribute filter: SearchBaggageClaimRequest
    ): ResponseEntity<List<BaggageClaimResponse>>

    @GetMapping("/{id}")
    fun getBaggageClaim(
        @PathVariable id: Long
    ): ResponseEntity<BaggageClaimResponse>

    @PostMapping
    fun createBaggageClaim(
        @Valid @RequestBody baggageClaim: CreateBaggageClaimRequest
    ): ResponseEntity<BaggageClaimResponse>
}