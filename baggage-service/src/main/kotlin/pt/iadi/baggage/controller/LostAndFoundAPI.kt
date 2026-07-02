package pt.iadi.baggage.controller

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import pt.iadi.baggage.dto.*

@RequestMapping("/api/lost-and-found")
interface LostAndFoundAPI {

    @PostMapping
    fun createReport(@RequestBody request: LostAndFoundRequest): ResponseEntity<LostAndFoundResponse>

    @GetMapping
    fun listReports(@RequestParam(required = false) status: String?): ResponseEntity<List<LostAndFoundResponse>>

    @GetMapping("/{id}")
    fun getReport(@PathVariable id: Long): ResponseEntity<LostAndFoundResponse>

    @PatchMapping("/{id}/status")
    fun updateStatus(
        @PathVariable id: Long,
        @RequestBody request: UpdateLostAndFoundStatusRequest
    ): ResponseEntity<LostAndFoundResponse>

    @PatchMapping("/{id}/match")
    fun matchItem(
        @PathVariable id: Long,
        @RequestBody request: MatchLostAndFoundRequest
    ): ResponseEntity<LostAndFoundResponse>
}
