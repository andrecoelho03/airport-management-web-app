package pt.iadi.baggage.controller

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.RestController
import pt.iadi.baggage.dto.BaggageClaimResponse
import pt.iadi.baggage.dto.CreateBaggageClaimRequest
import pt.iadi.baggage.dto.SearchBaggageClaimRequest
import pt.iadi.baggage.service.BaggageClaimService

@RestController
class BaggageClaimController(
    private val baggageClaimService: BaggageClaimService
) : BaggageClaimAPI {

    @PreAuthorize("hasAnyRole('PASSENGER', 'CHECKIN_AGENT', 'AIRPORT_ADMIN')")
    override fun listBaggageClaims(filter: SearchBaggageClaimRequest): ResponseEntity<List<BaggageClaimResponse>> {
        val results = baggageClaimService.findBaggageClaims(filter)

        return ResponseEntity.ok(results)
    }

    @PreAuthorize("hasAnyRole('PASSENGER', 'CHECKIN_AGENT', 'AIRPORT_ADMIN')")
    override fun getBaggageClaim(id: Long): ResponseEntity<BaggageClaimResponse> {
        val result = baggageClaimService.getBaggageClaimById(id)
        return ResponseEntity.ok(result)
    }

    @PreAuthorize("hasAnyRole( 'CHECKIN_AGENT', 'AIRPORT_ADMIN')")
    override fun createBaggageClaim(baggageClaim: CreateBaggageClaimRequest): ResponseEntity<BaggageClaimResponse> {
        val result = baggageClaimService.createBaggageClaim(baggageClaim)
        return ResponseEntity.status(HttpStatus.CREATED).body(result)
    }
}