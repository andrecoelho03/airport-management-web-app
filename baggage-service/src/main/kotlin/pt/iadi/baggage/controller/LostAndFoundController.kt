package pt.iadi.baggage.controller

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.RestController
import pt.iadi.baggage.dto.*
import pt.iadi.baggage.service.LostAndFoundService

@RestController
class LostAndFoundController(
    private val lostAndFoundService: LostAndFoundService
) : LostAndFoundAPI {

    @PreAuthorize("hasAnyRole('PASSENGER', 'AIRPORT_ADMIN')")
    override fun createReport(request: LostAndFoundRequest): ResponseEntity<LostAndFoundResponse> {
        return ResponseEntity.status(HttpStatus.CREATED).body(lostAndFoundService.createReport(request))
    }

    @PreAuthorize("hasAnyRole('PASSENGER', 'AIRPORT_ADMIN', 'BAGGAGE_HANDLER')")
    override fun listReports(status: String?): ResponseEntity<List<LostAndFoundResponse>> {
        return ResponseEntity.ok(lostAndFoundService.listReports(status))
    }

    @PreAuthorize("hasAnyRole('PASSENGER', 'AIRPORT_ADMIN', 'BAGGAGE_HANDLER')")
    override fun getReport(id: Long): ResponseEntity<LostAndFoundResponse> {
        return ResponseEntity.ok(lostAndFoundService.getReportById(id))
    }

    @PreAuthorize("hasRole('AIRPORT_ADMIN')")
    override fun updateStatus(id: Long, request: UpdateLostAndFoundStatusRequest): ResponseEntity<LostAndFoundResponse> {
        return ResponseEntity.ok(lostAndFoundService.updateStatus(id, request.status))
    }

    @PreAuthorize("hasRole('BAGGAGE_HANDLER')")
    override fun matchItem(id: Long, request: MatchLostAndFoundRequest): ResponseEntity<LostAndFoundResponse> {
        return ResponseEntity.ok(lostAndFoundService.matchItem(id, request.itemId))
    }
}
