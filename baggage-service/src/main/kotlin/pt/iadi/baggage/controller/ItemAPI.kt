package pt.iadi.baggage.controller

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import pt.iadi.baggage.dto.ItemResponse

@RequestMapping("/api/items")
interface ItemAPI {

    @GetMapping
    fun listItems(
        @RequestParam(required = false) baggageClaimId: Long?
    ): ResponseEntity<List<ItemResponse>>

    @GetMapping("/{id}")
    fun getItem(
        @PathVariable id: Long
    ): ResponseEntity<ItemResponse>
}
