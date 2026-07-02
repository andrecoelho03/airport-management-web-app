package pt.iadi.baggage.service

import feign.FeignException
import feign.Request
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.Mockito.`when`
import org.mockito.Mockito.mock
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.transaction.annotation.Transactional
import pt.iadi.baggage.controller.PassengerFeignClient
import pt.iadi.baggage.domain.BaggageClaim
import pt.iadi.baggage.domain.Item
import pt.iadi.baggage.domain.LostAndFound
import pt.iadi.baggage.dto.LostAndFoundRequest
import pt.iadi.baggage.dto.PassengerResponse
import pt.iadi.baggage.exception.UnauthorizedException
import pt.iadi.baggage.repository.BaggageClaimRepository
import pt.iadi.baggage.repository.ItemRepository
import pt.iadi.baggage.repository.LostAndFoundRepository
import pt.iadi.baggage.security.UserPrincipal
import java.nio.charset.Charset

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class LostAndFoundServiceTest {

    @Autowired
    lateinit var lostAndFoundService: LostAndFoundService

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
        SecurityContextHolder.clearContext()
        lostAndFoundRepository.deleteAll()
        itemRepository.deleteAll()
        baggageClaimRepository.deleteAll()
    }

    @AfterEach
    fun clearSecurityContext() {
        SecurityContextHolder.clearContext()
    }

    @Test
    fun `createReport successfully as passenger`() {
        authenticateAsPassenger(passengerId = 1L)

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

        val result = lostAndFoundService.createReport(request)

        assertNotNull(result)
        assertEquals("Black backpack missing", result.description)
        assertEquals("REPORTED", result.status)
        assertEquals(claim.id, result.baggageClaimId)
        assertEquals(1L, result.passengerId)
        assertNull(result.itemId)

        val saved = lostAndFoundRepository.findById(result.id).get()
        assertEquals("Black backpack missing", saved.description)
        assertEquals("REPORTED", saved.status)
        assertEquals(claim.id, saved.baggageClaimId)
        assertEquals(1L, saved.passengerId)
    }

    @Test
    fun `createReport successfully as admin with passenger id`() {
        authenticateAsAdmin()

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

        val result = lostAndFoundService.createReport(request)

        assertNotNull(result)
        assertEquals("Blue suitcase missing", result.description)
        assertEquals("REPORTED", result.status)
        assertEquals(claim.id, result.baggageClaimId)
        assertEquals(2L, result.passengerId)
    }

    @Test
    fun `createReport throws exception when admin does not provide passenger id`() {
        authenticateAsAdmin()

        val request = LostAndFoundRequest(
            baggageClaimId = 1L,
            passengerId = null,
            description = "Missing item"
        )

        val exception = assertThrows<IllegalStateException> {
            lostAndFoundService.createReport(request)
        }

        assertEquals("Admin must provide passenger ID", exception.message)
    }

    @Test
    fun `createReport throws unauthorized when user is not passenger`() {
        authenticateWithoutPassengerId()

        val request = LostAndFoundRequest(
            baggageClaimId = 1L,
            description = "Missing item"
        )

        val exception = assertThrows<UnauthorizedException> {
            lostAndFoundService.createReport(request)
        }

        assertEquals("User is not a passenger", exception.message)
    }

    @Test
    fun `createReport throws not found when passenger does not exist`() {
        authenticateAsPassenger(passengerId = 1L)

        val claim = baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 1L,
                bookingId = 10L,
                flightId = 20L
            )
        )

        val feignRequest = Request.create(
            Request.HttpMethod.GET,
            "/api/passengers/1",
            emptyMap(),
            null,
            Charset.defaultCharset(),
            null
        )

        `when`(passengerFeignClient.getPassengerById(1L))
            .thenThrow(FeignException.NotFound("Passenger not found", feignRequest, null, null))

        val request = LostAndFoundRequest(
            baggageClaimId = claim.id,
            description = "Missing item"
        )

        val exception = assertThrows<NoSuchElementException> {
            lostAndFoundService.createReport(request)
        }

        assertEquals("Passenger 1 not found", exception.message)
    }

    @Test
    fun `createReport throws not found when baggage claim does not exist`() {
        authenticateAsPassenger(passengerId = 1L)

        `when`(passengerFeignClient.getPassengerById(1L))
            .thenReturn(mock(PassengerResponse::class.java))

        val request = LostAndFoundRequest(
            baggageClaimId = 999L,
            description = "Missing item"
        )

        val exception = assertThrows<NoSuchElementException> {
            lostAndFoundService.createReport(request)
        }

        assertEquals("Baggage Claim 999 not found", exception.message)
    }

    @Test
    fun `createReport throws access denied when passenger does not own baggage claim`() {
        authenticateAsPassenger(passengerId = 1L)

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

        val exception = assertThrows<AccessDeniedException> {
            lostAndFoundService.createReport(request)
        }

        assertEquals(
            "Passenger 1 does not own Baggage Claim ${claim.id}",
            exception.message
        )
    }

    @Test
    fun `listReports returns only passenger reports when user is passenger`() {
        authenticateAsPassenger(passengerId = 1L)

        val claim1 = baggageClaimRepository.save(
            BaggageClaim(passengerId = 1L, bookingId = 10L, flightId = 20L)
        )
        val claim2 = baggageClaimRepository.save(
            BaggageClaim(passengerId = 2L, bookingId = 11L, flightId = 21L)
        )

        lostAndFoundRepository.save(
            LostAndFound(
                description = "Report from passenger 1",
                status = "REPORTED",
                baggageClaimId = claim1.id,
                passengerId = 1L
            )
        )

        lostAndFoundRepository.save(
            LostAndFound(
                description = "Report from passenger 2",
                status = "REPORTED",
                baggageClaimId = claim2.id,
                passengerId = 2L
            )
        )

        val result = lostAndFoundService.listReports(null)

        assertEquals(1, result.size)
        assertEquals("Report from passenger 1", result[0].description)
        assertEquals(1L, result[0].passengerId)
    }

    @Test
    fun `listReports filters by status`() {
        authenticateAsAdmin()

        val claim1 = baggageClaimRepository.save(
            BaggageClaim(passengerId = 1L, bookingId = 10L, flightId = 20L)
        )
        val claim2 = baggageClaimRepository.save(
            BaggageClaim(passengerId = 2L, bookingId = 11L, flightId = 21L)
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

        val result = lostAndFoundService.listReports("REPORTED")

        assertEquals(1, result.size)
        assertEquals("REPORTED", result[0].status)
        assertEquals("Reported item", result[0].description)
    }

    @Test
    fun `getReportById returns report when passenger owns it`() {
        authenticateAsPassenger(passengerId = 1L)

        val claim = baggageClaimRepository.save(
            BaggageClaim(passengerId = 1L, bookingId = 10L, flightId = 20L)
        )

        val report = lostAndFoundRepository.save(
            LostAndFound(
                description = "Missing bag",
                status = "REPORTED",
                baggageClaimId = claim.id,
                passengerId = 1L
            )
        )

        val result = lostAndFoundService.getReportById(report.id)

        assertEquals(report.id, result.id)
        assertEquals("Missing bag", result.description)
        assertEquals(1L, result.passengerId)
    }

    @Test
    fun `getReportById throws access denied when passenger does not own it`() {
        authenticateAsPassenger(passengerId = 1L)

        val claim = baggageClaimRepository.save(
            BaggageClaim(passengerId = 2L, bookingId = 10L, flightId = 20L)
        )

        val report = lostAndFoundRepository.save(
            LostAndFound(
                description = "Other passenger report",
                status = "REPORTED",
                baggageClaimId = claim.id,
                passengerId = 2L
            )
        )

        val exception = assertThrows<AccessDeniedException> {
            lostAndFoundService.getReportById(report.id)
        }

        assertEquals("Access denied to report ${report.id}", exception.message)
    }

    @Test
    fun `getReportById throws not found when report does not exist`() {
        authenticateAsAdmin()

        val exception = assertThrows<NoSuchElementException> {
            lostAndFoundService.getReportById(999L)
        }

        assertEquals("Lost & Found report 999 not found", exception.message)
    }

    @Test
    fun `updateStatus successfully`() {
        authenticateAsAdmin()

        val claim = baggageClaimRepository.save(
            BaggageClaim(passengerId = 1L, bookingId = 10L, flightId = 20L)
        )

        val report = lostAndFoundRepository.save(
            LostAndFound(
                description = "Missing suitcase",
                status = "REPORTED",
                baggageClaimId = claim.id,
                passengerId = 1L
            )
        )

        val result = lostAndFoundService.updateStatus(report.id, "INVESTIGATING")

        assertEquals(report.id, result.id)
        assertEquals("INVESTIGATING", result.status)

        val saved = lostAndFoundRepository.findById(report.id).get()
        assertEquals("INVESTIGATING", saved.status)
    }

    @Test
    fun `updateStatus throws exception when status is invalid`() {
        authenticateAsAdmin()

        val exception = assertThrows<IllegalArgumentException> {
            lostAndFoundService.updateStatus(1L, "WRONG_STATUS")
        }

        assertTrue(exception.message!!.contains("Invalid status"))
    }

    @Test
    fun `matchItem successfully`() {
        authenticateAsBaggageHandler()

        val claim = baggageClaimRepository.save(
            BaggageClaim(passengerId = 1L, bookingId = 10L, flightId = 20L)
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

        val result = lostAndFoundService.matchItem(report.id, item.id)

        assertEquals(report.id, result.id)
        assertEquals(item.id, result.itemId)
        assertEquals("MATCHED", result.status)
    }

    @Test
    fun `matchItem throws not found when item does not exist`() {
        authenticateAsBaggageHandler()

        val claim = baggageClaimRepository.save(
            BaggageClaim(passengerId = 1L, bookingId = 10L, flightId = 20L)
        )

        val report = lostAndFoundRepository.save(
            LostAndFound(
                description = "Missing suitcase",
                status = "REPORTED",
                baggageClaimId = claim.id,
                passengerId = 1L
            )
        )

        val exception = assertThrows<NoSuchElementException> {
            lostAndFoundService.matchItem(report.id, 999L)
        }

        assertEquals("Item 999 not found", exception.message)
    }

    private fun authenticateAsPassenger(passengerId: Long) {
        authenticate(
            username = "passenger",
            role = "PASSENGER",
            passengerId = passengerId
        )
    }

    private fun authenticateAsAdmin() {
        authenticate(
            username = "admin",
            role = "AIRPORT_ADMIN",
            passengerId = null
        )
    }

    private fun authenticateAsBaggageHandler() {
        authenticate(
            username = "handler",
            role = "BAGGAGE_HANDLER",
            passengerId = null
        )
    }

    private fun authenticateWithoutPassengerId() {
        authenticate(
            username = "passenger",
            role = "PASSENGER",
            passengerId = null
        )
    }

    private fun authenticate(username: String, role: String, passengerId: Long?) {
        val authorities = listOf(SimpleGrantedAuthority("ROLE_$role"))

        val principal = UserPrincipal(
            username = username,
            passengerId = passengerId,
            authorities = authorities
        )

        val authentication = UsernamePasswordAuthenticationToken(
            principal,
            null,
            authorities
        )

        SecurityContextHolder.getContext().authentication = authentication
    }
}