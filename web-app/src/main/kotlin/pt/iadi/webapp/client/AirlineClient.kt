package pt.iadi.webapp.client

import org.springframework.cloud.openfeign.FeignClient
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import pt.iadi.webapp.dto.AircraftTypeResponse
import pt.iadi.webapp.dto.AirlineResponse

/**
 * Feign client para os endpoints de airlines, expostos pelo api-gateway.
 *
 * Endpoints implementados (pelo airline-service, acedidos via gateway):
 *   GET /api/airlines/{id}
 *   GET /api/airlines/{id}/aircraft-types/{typeId}
 *
 * Todos os pedidos saem com:
 *   X-Api-Key             (validado pelo gateway)
 *   Authorization: Bearer (JWT do user logado)
 * Estes headers sao injetados automaticamente pelo FeignConfig.
 */
@FeignClient(
    name = "airline-client",
    url = "\${api.gateway.url}",
    configuration = [FeignConfig::class]
)
interface AirlineClient {

    @GetMapping("/api/airlines/{id}")
    fun getAirlineById(@PathVariable("id") id: Long): AirlineResponse

    @GetMapping("/api/airlines/{id}/aircraft-types/{typeId}")
    fun getAircraftTypeById(
        @PathVariable("id") id: Long,
        @PathVariable("typeId") typeId: Long
    ): AircraftTypeResponse
}
