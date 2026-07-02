package pt.iadi.webapp.client

import org.springframework.cloud.openfeign.FeignClient
import org.springframework.cloud.openfeign.SpringQueryMap
import org.springframework.web.bind.annotation.*
import pt.iadi.webapp.dto.*

@FeignClient(
    name = "baggage-client",
    url = "\${api.gateway.url}",
    configuration = [FeignConfig::class]
)
interface BaggageClient {

    @GetMapping("/api/baggage-claims")
    fun listBaggageClaims(@SpringQueryMap filter: SearchBaggageClaimFilter): List<BaggageClaimResponse>

    @PostMapping("/api/baggage-claims")
    fun createBaggageClaim(@RequestBody request: CreateBaggageClaimRequest): BaggageClaimResponse

    @PostMapping("/api/lost-and-found")
    fun createReport(@RequestBody request: LostAndFoundRequest): LostAndFoundResponse

    @GetMapping("/api/lost-and-found")
    fun listReports(
        @RequestParam(required = false) status: String?,
        @RequestParam(required = false) passengerId: Long?
    ): List<LostAndFoundResponse>

    @GetMapping("/api/lost-and-found/{id}")
    fun getReport(@PathVariable id: Long): LostAndFoundResponse

    @PatchMapping("/api/lost-and-found/{id}/status")
    fun updateStatus(
        @PathVariable id: Long,
        @RequestBody request: UpdateLostAndFoundStatusRequest
    ): LostAndFoundResponse

    @PatchMapping("/api/lost-and-found/{id}/match")
    fun matchItem(
        @PathVariable id: Long,
        @RequestBody request: MatchLostAndFoundRequest
    ): LostAndFoundResponse

    @GetMapping("/api/items")
    fun listItems(
        @RequestParam(required = false) baggageClaimId: Long?
    ): List<ItemResponse>

    @GetMapping("/api/items/{id}")
    fun getItem(@PathVariable id: Long): ItemResponse
}
