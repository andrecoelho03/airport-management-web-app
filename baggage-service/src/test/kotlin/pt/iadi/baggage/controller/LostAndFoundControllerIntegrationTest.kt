package pt.iadi.baggage.controller

import com.fasterxml.jackson.databind.ObjectMapper
import feign.FeignException
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.`when`
import org.mockito.Mockito.mock
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.transaction.annotation.Transactional
import pt.iadi.baggage.domain.BaggageClaim
import pt.iadi.baggage.domain.Item
import pt.iadi.baggage.domain.LostAndFound
import pt.iadi.baggage.dto.LostAndFoundRequest
import pt.iadi.baggage.dto.MatchLostAndFoundRequest
import pt.iadi.baggage.dto.PassengerResponse
import pt.iadi.baggage.dto.UpdateLostAndFoundStatusRequest
import pt.iadi.baggage.repository.BaggageClaimRepository
import pt.iadi.baggage.repository.ItemRepository
import pt.iadi.baggage.repository.LostAndFoundRepository
import pt.iadi.baggage.security.UserPrincipal

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class LostAndFoundControllerIntegrationTest {

    @Autowired
    lateinit var mvc: MockMvc

    @Autowired
    lateinit var objectMapper: ObjectMapper

    @Autowired
    lateinit var lostAndFoundRepository: LostAndFoundRepository

    @Autowired
    lateinit var baggageClaimRepository: BaggageClaimRepository

    @Autowired
    lateinit var itemRepository: ItemRepository

    @MockitoBean
    lateinit var passengerFeignClient: PassengerFeignClient

    @BeforeEach
    fun setUp() {
        lostAndFoundRepository.deleteAll()
        itemRepository.deleteAll()
        baggageClaimRepository.deleteAll()
    }

    @Test
    fun `create lost and found report returns created status as passenger`() {
        val claim = baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 1L,
                bookingId = 10L,
                flightId = 20L
            )
        )

        `when`(passengerFeignClient.getPassengerById(1L))
            .thenReturn(mock(PassengerResponse::class.java))

        val request = LostAndFoundRequest(
            baggageClaimId = claim.id,
            description = "Black backpack missing"
        )

        mvc.perform(
            post("/api/lost-and-found")
                .with(authenticatedUser(role = "PASSENGER", passengerId = 1L))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.description").value("Black backpack missing"))
            .andExpect(jsonPath("$.status").value("REPORTED"))
            .andExpect(jsonPath("$.baggageClaimId").value(claim.id))
            .andExpect(jsonPath("$.passengerId").value(1L))
    }

    @Test
    fun `create lost and found report returns created status as admin`() {
        val claim = baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 2L,
                bookingId = 11L,
                flightId = 21L
            )
        )

        `when`(passengerFeignClient.getPassengerById(2L))
            .thenReturn(mock(PassengerResponse::class.java))

        val request = LostAndFoundRequest(
            baggageClaimId = claim.id,
            passengerId = 2L,
            description = "Blue suitcase missing"
        )

        mvc.perform(
            post("/api/lost-and-found")
                .with(authenticatedUser(role = "AIRPORT_ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.description").value("Blue suitcase missing"))
            .andExpect(jsonPath("$.status").value("REPORTED"))
            .andExpect(jsonPath("$.baggageClaimId").value(claim.id))
            .andExpect(jsonPath("$.passengerId").value(2L))
    }

    @Test
    fun `create lost and found report without authentication returns unauthorized`() {
        val request = LostAndFoundRequest(
            baggageClaimId = 1L,
            description = "Missing item"
        )

        mvc.perform(
            post("/api/lost-and-found")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isUnauthorized)
    }

    @Test
    fun `create lost and found report as checkin agent returns forbidden`() {
        val request = LostAndFoundRequest(
            baggageClaimId = 1L,
            description = "Missing item"
        )

        mvc.perform(
            post("/api/lost-and-found")
                .with(authenticatedUser(role = "CHECKIN_AGENT"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isForbidden)
    }

    @Test
    fun `create lost and found report returns not found when passenger does not exist`() {
        val claim = baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 1L,
                bookingId = 10L,
                flightId = 20L
            )
        )

        `when`(passengerFeignClient.getPassengerById(1L))
            .thenThrow(mock(FeignException.NotFound::class.java))

        val request = LostAndFoundRequest(
            baggageClaimId = claim.id,
            description = "Missing item"
        )

        mvc.perform(
            post("/api/lost-and-found")
                .with(authenticatedUser(role = "PASSENGER", passengerId = 1L))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.error").value("NOT_FOUND"))
            .andExpect(jsonPath("$.message").value("Passenger 1 not found"))
    }

    @Test
    fun `create lost and found report returns forbidden when passenger does not own baggage claim`() {
        val claim = baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 2L,
                bookingId = 10L,
                flightId = 20L
            )
        )

        `when`(passengerFeignClient.getPassengerById(1L))
            .thenReturn(mock(PassengerResponse::class.java))

        val request = LostAndFoundRequest(
            baggageClaimId = claim.id,
            description = "Missing item"
        )

        mvc.perform(
            post("/api/lost-and-found")
                .with(authenticatedUser(role = "PASSENGER", passengerId = 1L))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isForbidden)
            .andExpect(jsonPath("$.error").value("Forbidden"))
    }

    @Test
    fun `list lost and found reports returns reports for passenger`() {
        val claim1 = baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 1L,
                bookingId = 10L,
                flightId = 20L
            )
        )

        val claim2 = baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 2L,
                bookingId = 11L,
                flightId = 21L
            )
        )

        lostAndFoundRepository.save(
            LostAndFound(
                description = "Passenger 1 report",
                status = "REPORTED",
                baggageClaimId = claim1.id,
                passengerId = 1L
            )
        )

        lostAndFoundRepository.save(
            LostAndFound(
                description = "Passenger 2 report",
                status = "REPORTED",
                baggageClaimId = claim2.id,
                passengerId = 2L
            )
        )

        mvc.perform(
            get("/api/lost-and-found")
                .with(authenticatedUser(role = "PASSENGER", passengerId = 1L))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].description").value("Passenger 1 report"))
            .andExpect(jsonPath("$[0].passengerId").value(1L))
    }

    @Test
    fun `list lost and found reports returns all reports for admin`() {
        val claim1 = baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 1L,
                bookingId = 10L,
                flightId = 20L
            )
        )

        val claim2 = baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 2L,
                bookingId = 11L,
                flightId = 21L
            )
        )

        lostAndFoundRepository.save(
            LostAndFound(
                description = "Report 1",
                status = "REPORTED",
                baggageClaimId = claim1.id,
                passengerId = 1L
            )
        )

        lostAndFoundRepository.save(
            LostAndFound(
                description = "Report 2",
                status = "RESOLVED",
                baggageClaimId = claim2.id,
                passengerId = 2L
            )
        )

        mvc.perform(
            get("/api/lost-and-found")
                .with(authenticatedUser(role = "AIRPORT_ADMIN"))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(2))
    }

    @Test
    fun `list lost and found reports filters by status`() {
        val claim1 = baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 1L,
                bookingId = 10L,
                flightId = 20L
            )
        )

        val claim2 = baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 2L,
                bookingId = 11L,
                flightId = 21L
            )
        )

        lostAndFoundRepository.save(
            LostAndFound(
                description = "Reported item",
                status = "REPORTED",
                baggageClaimId = claim1.id,
                passengerId = 1L
            )
        )

        lostAndFoundRepository.save(
            LostAndFound(
                description = "Resolved item",
                status = "RESOLVED",
                baggageClaimId = claim2.id,
                passengerId = 2L
            )
        )

        mvc.perform(
            get("/api/lost-and-found")
                .param("status", "REPORTED")
                .with(authenticatedUser(role = "AIRPORT_ADMIN"))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].status").value("REPORTED"))
            .andExpect(jsonPath("$[0].description").value("Reported item"))
    }

    @Test
    fun `get lost and found report returns report`() {
        val claim = baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 1L,
                bookingId = 10L,
                flightId = 20L
            )
        )

        val report = lostAndFoundRepository.save(
            LostAndFound(
                description = "Missing suitcase",
                status = "REPORTED",
                baggageClaimId = claim.id,
                passengerId = 1L
            )
        )

        mvc.perform(
            get("/api/lost-and-found/${report.id}")
                .with(authenticatedUser(role = "PASSENGER", passengerId = 1L))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(report.id))
            .andExpect(jsonPath("$.description").value("Missing suitcase"))
            .andExpect(jsonPath("$.passengerId").value(1L))
    }

    @Test
    fun `get lost and found report returns forbidden when passenger does not own report`() {
        val claim = baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 2L,
                bookingId = 10L,
                flightId = 20L
            )
        )

        val report = lostAndFoundRepository.save(
            LostAndFound(
                description = "Other passenger report",
                status = "REPORTED",
                baggageClaimId = claim.id,
                passengerId = 2L
            )
        )

        mvc.perform(
            get("/api/lost-and-found/${report.id}")
                .with(authenticatedUser(role = "PASSENGER", passengerId = 1L))
        )
            .andExpect(status().isForbidden)
            .andExpect(jsonPath("$.error").value("Forbidden"))
    }

    @Test
    fun `update lost and found status returns updated report`() {
        val claim = baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 1L,
                bookingId = 10L,
                flightId = 20L
            )
        )

        val report = lostAndFoundRepository.save(
            LostAndFound(
                description = "Missing suitcase",
                status = "REPORTED",
                baggageClaimId = claim.id,
                passengerId = 1L
            )
        )

        val request = UpdateLostAndFoundStatusRequest(
            status = "INVESTIGATING"
        )

        mvc.perform(
            patch("/api/lost-and-found/${report.id}/status")
                .with(authenticatedUser(role = "AIRPORT_ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(report.id))
            .andExpect(jsonPath("$.status").value("INVESTIGATING"))
    }

    @Test
    fun `update lost and found status as passenger returns forbidden`() {
        val request = UpdateLostAndFoundStatusRequest(
            status = "INVESTIGATING"
        )

        mvc.perform(
            patch("/api/lost-and-found/1/status")
                .with(authenticatedUser(role = "PASSENGER", passengerId = 1L))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isForbidden)
    }

    @Test
    fun `match lost and found report with item returns matched report`() {
        val claim = baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 1L,
                bookingId = 10L,
                flightId = 20L
            )
        )

        val item = itemRepository.save(
            Item(
                tagNumber = 1001,
                baggageClaim = claim
            )
        )

        val report = lostAndFoundRepository.save(
            LostAndFound(
                description = "Missing suitcase",
                status = "REPORTED",
                baggageClaimId = claim.id,
                passengerId = 1L
            )
        )

        val request = MatchLostAndFoundRequest(
            itemId = item.id
        )

        mvc.perform(
            patch("/api/lost-and-found/${report.id}/match")
                .with(authenticatedUser(role = "BAGGAGE_HANDLER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(report.id))
            .andExpect(jsonPath("$.itemId").value(item.id))
            .andExpect(jsonPath("$.status").value("MATCHED"))
    }

    @Test
    fun `match lost and found report as passenger returns forbidden`() {
        val request = MatchLostAndFoundRequest(
            itemId = 1L
        )

        mvc.perform(
            patch("/api/lost-and-found/1/match")
                .with(authenticatedUser(role = "PASSENGER", passengerId = 1L))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isForbidden)
    }

    private fun authenticatedUser(
        role: String,
        passengerId: Long? = null,
        airlineId: Long? = null
    ) = authentication(
        UsernamePasswordAuthenticationToken(
            UserPrincipal(
                username = role.lowercase(),
                passengerId = passengerId,
                airlineId = airlineId,
                authorities = listOf(SimpleGrantedAuthority("ROLE_$role"))
            ),
            null,
            listOf(SimpleGrantedAuthority("ROLE_$role"))
        )
    )
}