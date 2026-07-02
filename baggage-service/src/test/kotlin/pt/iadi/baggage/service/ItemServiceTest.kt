package pt.iadi.baggage.service

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.transaction.annotation.Transactional
import pt.iadi.baggage.domain.BaggageClaim
import pt.iadi.baggage.domain.Item
import pt.iadi.baggage.repository.BaggageClaimRepository
import pt.iadi.baggage.repository.ItemRepository

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ItemServiceTest {

    @Autowired
    lateinit var itemService: ItemService

    @Autowired
    lateinit var itemRepository: ItemRepository

    @Autowired
    lateinit var baggageClaimRepository: BaggageClaimRepository

    @Test
    fun `listItems returns all items when no filter`() {
        val claim = baggageClaimRepository.save(
            BaggageClaim(passengerId = 1L, bookingId = 10L, flightId = 100L)
        )
        itemRepository.save(Item(tagNumber = 1001, baggageClaim = claim))
        itemRepository.save(Item(tagNumber = 1002, baggageClaim = claim))

        val result = itemService.listItems(null)

        assertEquals(2, result.size)
    }

    @Test
    fun `listItems filtered by baggage claim id returns only matching items`() {
        val claim1 = baggageClaimRepository.save(
            BaggageClaim(passengerId = 1L, bookingId = 10L, flightId = 100L)
        )
        val claim2 = baggageClaimRepository.save(
            BaggageClaim(passengerId = 2L, bookingId = 20L, flightId = 200L)
        )
        itemRepository.save(Item(tagNumber = 1001, baggageClaim = claim1))
        itemRepository.save(Item(tagNumber = 1002, baggageClaim = claim1))
        itemRepository.save(Item(tagNumber = 2001, baggageClaim = claim2))

        val result = itemService.listItems(claim1.id)

        assertEquals(2, result.size)
        assertTrue(result.all { it.baggageClaimId == claim1.id })
    }

    @Test
    fun `listItems filtered by non existing baggage claim returns empty list`() {
        val result = itemService.listItems(99999L)

        assertEquals(0, result.size)
    }

    @Test
    fun `listItems response has correct fields`() {
        val claim = baggageClaimRepository.save(
            BaggageClaim(passengerId = 1L, bookingId = 10L, flightId = 100L)
        )
        val item = itemRepository.save(Item(tagNumber = 1001, baggageClaim = claim))

        val result = itemService.listItems(claim.id)

        assertEquals(1, result.size)
        assertEquals(item.id, result[0].id)
        assertEquals(1001, result[0].tagNumber)
        assertEquals(claim.id, result[0].baggageClaimId)
    }

    @Test
    fun `getItem returns item by id`() {
        val claim = baggageClaimRepository.save(
            BaggageClaim(passengerId = 1L, bookingId = 10L, flightId = 100L)
        )
        val item = itemRepository.save(Item(tagNumber = 1001, baggageClaim = claim))

        val result = itemService.getItem(item.id)

        assertEquals(item.id, result.id)
        assertEquals(1001, result.tagNumber)
        assertEquals(claim.id, result.baggageClaimId)
    }

    @Test
    fun `getItem throws not found when item does not exist`() {
        val exception = assertThrows<NoSuchElementException> {
            itemService.getItem(99999L)
        }

        assertEquals("Item ID 99999 not found", exception.message)
    }
}
