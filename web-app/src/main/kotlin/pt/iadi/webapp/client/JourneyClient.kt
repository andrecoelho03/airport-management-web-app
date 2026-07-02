package pt.iadi.webapp.client

import org.springframework.cloud.openfeign.FeignClient
import org.springframework.cloud.openfeign.SpringQueryMap
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import pt.iadi.webapp.dto.JourneyResponse
import pt.iadi.webapp.dto.SearchJourneyFilter
import pt.iadi.webapp.dto.UpdateJourneyBaggageRequest

@FeignClient(
    name = "journey-client",
    url = "\${api.gateway.url}",
    configuration = [FeignConfig::class]
)
interface JourneyClient {

    // params = ["current=true"] faz o Feign enviar ?current=true fixo no URL
    // → o gateway roteia para o endpoint @GetMapping(params = ["current=true"]) do serviço
    @GetMapping("/api/journeys", params = ["current=true"])
    fun getCurrentJourney(): JourneyResponse
    
    @GetMapping("/api/journeys/{id}")
    fun getJourneyById(
        @PathVariable id: Long
    ): JourneyResponse

    @GetMapping("/api/journeys")
    fun listJourneys(
        @SpringQueryMap filter: SearchJourneyFilter
    ): List<JourneyResponse>

    @PatchMapping("/api/journeys/{id}")
    fun updateJourney(
        @PathVariable id: Long,
        @RequestBody request: UpdateJourneyBaggageRequest
    ): JourneyResponse
}