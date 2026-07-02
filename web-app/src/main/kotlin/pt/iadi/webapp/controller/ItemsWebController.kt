package pt.iadi.webapp.controller

import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import pt.iadi.webapp.client.BaggageClient
import pt.iadi.webapp.dto.ItemResponse

@Controller
@RequestMapping("/web/items")
class ItemsWebController(
    private val baggageClient: BaggageClient
) {

    @GetMapping
    fun list(
        @RequestParam(required = false) baggageClaimId: Long?,
        model: Model
    ): String {
        val items = try {
            baggageClient.listItems(baggageClaimId)
        } catch (e: Exception) {
            model.addAttribute("error", "Could not load items.")
            emptyList<ItemResponse>()
        }
        model.addAttribute("items", items)
        model.addAttribute("baggageClaimId", baggageClaimId)
        return "items/list"
    }
}
