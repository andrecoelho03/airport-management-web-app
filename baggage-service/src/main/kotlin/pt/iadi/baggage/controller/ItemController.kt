package pt.iadi.baggage.controller

import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.RestController
import pt.iadi.baggage.dto.ItemResponse
import pt.iadi.baggage.service.ItemService

@RestController
class ItemController(
    private val itemService: ItemService
) : ItemAPI {

    @PreAuthorize("hasAnyRole('BAGGAGE_HANDLER', 'AIRPORT_ADMIN', 'PASSENGER')")
    override fun listItems(baggageClaimId: Long?): ResponseEntity<List<ItemResponse>> {
        val result = itemService.listItems(baggageClaimId)

        return ResponseEntity.ok(result)
    }

    @PreAuthorize("hasAnyRole('BAGGAGE_HANDLER', 'AIRPORT_ADMIN')")
    override fun getItem(id: Long): ResponseEntity<ItemResponse> {
        val result = itemService.getItem(id)

        return ResponseEntity.ok(result)
    }
}
