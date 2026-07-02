package pt.iadi.baggage.service

import org.springframework.stereotype.Service
import pt.iadi.baggage.domain.Item
import pt.iadi.baggage.dto.ItemResponse
import pt.iadi.baggage.repository.ItemRepository

@Service
class ItemService(private val itemRepository: ItemRepository) {

    fun listItems(baggageClaimId: Long?): List<ItemResponse> {
        val items = if (baggageClaimId != null) {
            itemRepository.findByBaggageClaimId(baggageClaimId)
        } else {
            itemRepository.findAll()
        }
        return items.map { mapToResponse(it) }
    }

    fun getItem(id: Long): ItemResponse {
        val item = itemRepository.findById(id).orElseThrow {
            NoSuchElementException("Item ID $id not found")
        }
        return mapToResponse(item)
    }

    private fun mapToResponse(item: Item) = ItemResponse(
        id = item.id,
        tagNumber = item.tagNumber,
        baggageClaimId = item.baggageClaim.id
    )
}
