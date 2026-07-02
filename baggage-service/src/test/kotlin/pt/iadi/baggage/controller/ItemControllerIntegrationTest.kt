package pt.iadi.baggage.controller

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.transaction.annotation.Transactional
import pt.iadi.baggage.domain.BaggageClaim
import pt.iadi.baggage.domain.Item
import pt.iadi.baggage.repository.BaggageClaimRepository
import pt.iadi.baggage.repository.ItemRepository
import pt.iadi.baggage.security.UserPrincipal

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ItemControllerIntegrationTest {

    @Autowired
    lateinit var mvc: MockMvc

    @Autowired
    lateinit var itemRepository: ItemRepository

    @Autowired
    lateinit var baggageClaimRepository: BaggageClaimRepository

    private fun mockAuth(
        role: String,
        passengerId: Long? = null,
        airlineId: Long? = null
    ) = authentication(
        UsernamePasswordAuthenticationToken(
            UserPrincipal(
                username = "testuser",
                airlineId = airlineId,
                passengerId = passengerId,
                authorities = listOf(SimpleGrantedAuthority("ROLE_$role"))
            ),
            null,
            listOf(SimpleGrantedAuthority("ROLE_$role"))
        )
    )

    @Test
    fun `listItems as baggage handler returns all items`() {
        val claim = baggageClaimRepository.save(
            BaggageClaim(passengerId = 1L, bookingId = 10L, flightId = 100L)
        )
        itemRepository.save(Item(tagNumber = 1001, baggageClaim = claim))
        itemRepository.save(Item(tagNumber = 1002, baggageClaim = claim))

        mvc.perform(
            get("/api/items")
                .with(mockAuth(role = "BAGGAGE_HANDLER"))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(2))
    }

    @Test
    fun `listItems as airport admin returns all items`() {
        val claim = baggageClaimRepository.save(
            BaggageClaim(passengerId = 1L, bookingId = 10L, flightId = 100L)
        )
        itemRepository.save(Item(tagNumber = 1001, baggageClaim = claim))

        mvc.perform(
            get("/api/items")
                .with(mockAuth(role = "AIRPORT_ADMIN"))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(1))
    }

    @Test
    fun `listItems filtered by baggage claim returns only that claim items`() {
        val claim1 = baggageClaimRepository.save(
            BaggageClaim(passengerId = 1L, bookingId = 10L, flightId = 100L)
        )
        val claim2 = baggageClaimRepository.save(
            BaggageClaim(passengerId = 2L, bookingId = 20L, flightId = 200L)
        )
        itemRepository.save(Item(tagNumber = 1001, baggageClaim = claim1))
        itemRepository.save(Item(tagNumber = 1002, baggageClaim = claim1))
        itemRepository.save(Item(tagNumber = 2001, baggageClaim = claim2))

        mvc.perform(
            get("/api/items?baggageClaimId=${claim1.id}")
                .with(mockAuth(role = "BAGGAGE_HANDLER"))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].baggageClaimId").value(claim1.id))
            .andExpect(jsonPath("$[1].baggageClaimId").value(claim1.id))
    }

    @Test
    fun `listItems filtered by non existing baggage claim returns empty list`() {
        mvc.perform(
            get("/api/items?baggageClaimId=99999")
                .with(mockAuth(role = "BAGGAGE_HANDLER"))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(0))
    }

    @Test
    fun `listItems response payload has correct fields`() {
        val claim = baggageClaimRepository.save(
            BaggageClaim(passengerId = 1L, bookingId = 10L, flightId = 100L)
        )
        itemRepository.save(Item(tagNumber = 1001, baggageClaim = claim))

        mvc.perform(
            get("/api/items?baggageClaimId=${claim.id}")
                .with(mockAuth(role = "BAGGAGE_HANDLER"))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].id").exists())
            .andExpect(jsonPath("$[0].tagNumber").value(1001))
            .andExpect(jsonPath("$[0].baggageClaimId").value(claim.id))
    }

    @Test
    fun `listItems as passenger returns returns ok`() {
        mvc.perform(
            get("/api/items")
                .with(mockAuth(role = "PASSENGER", passengerId = 1L))
        )
            .andExpect(status().isOk)
    }

    @Test
    fun `listItems as checkin agent returns forbidden`() {
        mvc.perform(
            get("/api/items")
                .with(mockAuth(role = "CHECKIN_AGENT"))
        )
            .andExpect(status().isForbidden)
    }

    @Test
    fun `listItems as airline rep returns forbidden`() {
        mvc.perform(
            get("/api/items")
                .with(mockAuth(role = "AIRLINE_REP", airlineId = 1L))
        )
            .andExpect(status().isForbidden)
    }

    @Test
    fun `listItems without authentication returns unauthorized`() {
        mvc.perform(get("/api/items"))
            .andExpect(status().isUnauthorized)
    }

    @Test
    fun `getItem by id as baggage handler returns the item`() {
        val claim = baggageClaimRepository.save(
            BaggageClaim(passengerId = 1L, bookingId = 10L, flightId = 100L)
        )
        val item = itemRepository.save(Item(tagNumber = 1001, baggageClaim = claim))

        mvc.perform(
            get("/api/items/${item.id}")
                .with(mockAuth(role = "BAGGAGE_HANDLER"))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(item.id))
            .andExpect(jsonPath("$.tagNumber").value(1001))
            .andExpect(jsonPath("$.baggageClaimId").value(claim.id))
    }

    @Test
    fun `getItem by id as airport admin returns the item`() {
        val claim = baggageClaimRepository.save(
            BaggageClaim(passengerId = 2L, bookingId = 20L, flightId = 200L)
        )
        val item = itemRepository.save(Item(tagNumber = 2001, baggageClaim = claim))

        mvc.perform(
            get("/api/items/${item.id}")
                .with(mockAuth(role = "AIRPORT_ADMIN"))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(item.id))
            .andExpect(jsonPath("$.tagNumber").value(2001))
            .andExpect(jsonPath("$.baggageClaimId").value(claim.id))
    }

    @Test
    fun `getItem returns not found when item does not exist`() {
        mvc.perform(
            get("/api/items/99999")
                .with(mockAuth(role = "BAGGAGE_HANDLER"))
        )
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.error").value("NOT_FOUND"))
            .andExpect(jsonPath("$.message").value("Item ID 99999 not found"))
    }

    @Test
    fun `getItem as passenger returns forbidden`() {
        val claim = baggageClaimRepository.save(
            BaggageClaim(passengerId = 1L, bookingId = 10L, flightId = 100L)
        )
        val item = itemRepository.save(Item(tagNumber = 1001, baggageClaim = claim))

        mvc.perform(
            get("/api/items/${item.id}")
                .with(mockAuth(role = "PASSENGER", passengerId = 1L))
        )
            .andExpect(status().isForbidden)
    }

    @Test
    fun `getItem as checkin agent returns forbidden`() {
        val claim = baggageClaimRepository.save(
            BaggageClaim(passengerId = 1L, bookingId = 10L, flightId = 100L)
        )
        val item = itemRepository.save(Item(tagNumber = 1001, baggageClaim = claim))

        mvc.perform(
            get("/api/items/${item.id}")
                .with(mockAuth(role = "CHECKIN_AGENT"))
        )
            .andExpect(status().isForbidden)
    }

    @Test
    fun `getItem as airline rep returns forbidden`() {
        val claim = baggageClaimRepository.save(
            BaggageClaim(passengerId = 1L, bookingId = 10L, flightId = 100L)
        )
        val item = itemRepository.save(Item(tagNumber = 1001, baggageClaim = claim))

        mvc.perform(
            get("/api/items/${item.id}")
                .with(mockAuth(role = "AIRLINE_REP", airlineId = 1L))
        )
            .andExpect(status().isForbidden)
    }

    @Test
    fun `getItem without authentication returns unauthorized`() {
        val claim = baggageClaimRepository.save(
            BaggageClaim(passengerId = 1L, bookingId = 10L, flightId = 100L)
        )
        val item = itemRepository.save(Item(tagNumber = 1001, baggageClaim = claim))

        mvc.perform(get("/api/items/${item.id}"))
            .andExpect(status().isUnauthorized)
    }
}
