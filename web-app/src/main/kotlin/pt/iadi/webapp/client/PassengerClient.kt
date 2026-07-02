package pt.iadi.webapp.client

import org.springframework.cloud.openfeign.FeignClient
import org.springframework.cloud.openfeign.SpringQueryMap
import org.springframework.web.bind.annotation.*
import pt.iadi.webapp.dto.CreatePassengerRequest
import pt.iadi.webapp.dto.CreateTravelDocumentRequest
import pt.iadi.webapp.dto.PassengerResponse
import pt.iadi.webapp.dto.SearchPassengerFilter
import pt.iadi.webapp.dto.TravelDocumentResponse

@FeignClient(
    name = "passenger-client",
    url = "\${api.gateway.url}",
    configuration = [FeignConfig::class]
)
interface PassengerClient {

    @GetMapping("/api/passengers/{id}")
    fun getPassengerById(@PathVariable id: Long): PassengerResponse

    @GetMapping("/api/passengers")
    fun searchPassengers(@SpringQueryMap filter: SearchPassengerFilter): List<PassengerResponse>

    @PostMapping("/api/passengers")
    fun createPassenger(@RequestBody request: CreatePassengerRequest): PassengerResponse

    @PostMapping("/api/passengers/{id}/travel-documents")
    fun addTravelDocument(
        @PathVariable id: Long,
        @RequestBody request: CreateTravelDocumentRequest
    ): TravelDocumentResponse
}