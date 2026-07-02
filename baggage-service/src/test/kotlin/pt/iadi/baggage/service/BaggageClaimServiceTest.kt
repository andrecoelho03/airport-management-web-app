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
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.transaction.annotation.Transactional
import pt.iadi.baggage.controller.BookingFeignClient
import pt.iadi.baggage.controller.FlightFeignClient
import pt.iadi.baggage.controller.PassengerFeignClient
import pt.iadi.baggage.domain.BaggageClaim
import pt.iadi.baggage.dto.BookingResponse
import pt.iadi.baggage.dto.CreateBaggageClaimRequest
import pt.iadi.baggage.dto.FlightResponse
import pt.iadi.baggage.dto.PassengerResponse
import pt.iadi.baggage.dto.SearchBaggageClaimRequest
import pt.iadi.baggage.exception.ResourceAlreadyExistsException
import pt.iadi.baggage.exception.UnauthorizedException
import pt.iadi.baggage.repository.BaggageClaimRepository
import pt.iadi.baggage.security.UserPrincipal
import java.nio.charset.Charset

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BaggageClaimServiceTest {

    @Autowired
    lateinit var baggageClaimService: BaggageClaimService

    @Autowired
    lateinit var baggageClaimRepository: BaggageClaimRepository

    @MockitoBean
    lateinit var passengerFeignClient: PassengerFeignClient

    @MockitoBean
    lateinit var flightFeignClient: FlightFeignClient

    @MockitoBean
    lateinit var bookingFeignClient: BookingFeignClient

    @BeforeEach
    fun setUp() {
        SecurityContextHolder.clearContext()
        baggageClaimRepository.deleteAll()
    }

    @AfterEach
    fun tearDown() {
        SecurityContextHolder.clearContext()
    }

    private fun authenticateAs(
        role: String,
        passengerId: Long? = null,
        airlineId: Long? = null
    ) {
        val authorities = listOf(SimpleGrantedAuthority("ROLE_$role"))

        val principal = UserPrincipal(
            username = "testuser",
            airlineId = airlineId,
            passengerId = passengerId,
            authorities = authorities
        )

        SecurityContextHolder.getContext().authentication =
            UsernamePasswordAuthenticationToken(principal, null, authorities)
    }

    private fun feignNotFound(method: Request.HttpMethod, url: String, message: String): FeignException.NotFound {
        val feignRequest = Request.create(
            method,
            url,
            emptyMap(),
            null,
            Charset.defaultCharset(),
            null
        )

        return FeignException.NotFound(message, feignRequest, null, null)
    }

    @Test
    fun `createBaggageClaim successfully`() {
        authenticateAs(role = "CHECKIN_AGENT")

        val request = CreateBaggageClaimRequest(
            passengerId = 1L,
            bookingId = 2L,
            flightId = 3L
        )

        `when`(passengerFeignClient.getPassengerById(1L))
            .thenReturn(mock(PassengerResponse::class.java))
        `when`(bookingFeignClient.getBookingById(2L))
            .thenReturn(mock(BookingResponse::class.java))
        `when`(flightFeignClient.getFlightById(3L))
            .thenReturn(mock(FlightResponse::class.java))

        val result = baggageClaimService.createBaggageClaim(request)

        assertNotNull(result)
        assertEquals(1L, result.passengerId)
        assertEquals(2L, result.bookingId)
        assertEquals(3L, result.flightId)
        assertFalse(result.receiptIssued)

        val saved = baggageClaimRepository.findById(result.id).get()
        assertEquals(1L, saved.passengerId)
        assertEquals(2L, saved.bookingId)
        assertEquals(3L, saved.flightId)
    }

    @Test
    fun `createBaggageClaim as passenger uses authenticated passenger id`() {
        authenticateAs(role = "PASSENGER", passengerId = 5L)

        val request = CreateBaggageClaimRequest(
            passengerId = 999L,
            bookingId = 2L,
            flightId = 3L
        )

        `when`(passengerFeignClient.getPassengerById(5L))
            .thenReturn(mock(PassengerResponse::class.java))
        `when`(bookingFeignClient.getBookingById(2L))
            .thenReturn(mock(BookingResponse::class.java))
        `when`(flightFeignClient.getFlightById(3L))
            .thenReturn(mock(FlightResponse::class.java))

        val result = baggageClaimService.createBaggageClaim(request)

        assertEquals(5L, result.passengerId)
        assertEquals(2L, result.bookingId)
        assertEquals(3L, result.flightId)
        assertFalse(result.receiptIssued)
    }

    @Test
    fun `createBaggageClaim as passenger without passenger id throws unauthorized`() {
        authenticateAs(role = "PASSENGER", passengerId = null)

        val request = CreateBaggageClaimRequest(
            passengerId = 1L,
            bookingId = 2L,
            flightId = 3L
        )

        val exception = assertThrows<UnauthorizedException> {
            baggageClaimService.createBaggageClaim(request)
        }

        assertEquals("User is not linked to a passenger profile", exception.message)
    }

    @Test
    fun `createBaggageClaim throws exception when passenger not found`() {
        authenticateAs(role = "CHECKIN_AGENT")

        val request = CreateBaggageClaimRequest(
            passengerId = 1L,
            bookingId = 2L,
            flightId = 3L
        )

        `when`(passengerFeignClient.getPassengerById(1L))
            .thenThrow(
                feignNotFound(
                    method = Request.HttpMethod.GET,
                    url = "/api/passengers/1",
                    message = "Passenger ID 1 not found"
                )
            )

        val exception = assertThrows<NoSuchElementException> {
            baggageClaimService.createBaggageClaim(request)
        }

        assertEquals("Passenger ID 1 not found", exception.message)
    }

    @Test
    fun `createBaggageClaim throws exception when flight not found`() {
        authenticateAs(role = "CHECKIN_AGENT")

        val request = CreateBaggageClaimRequest(
            passengerId = 1L,
            bookingId = 2L,
            flightId = 3L
        )

        `when`(passengerFeignClient.getPassengerById(1L))
            .thenReturn(mock(PassengerResponse::class.java))

        `when`(flightFeignClient.getFlightById(3L))
            .thenThrow(
                feignNotFound(
                    method = Request.HttpMethod.GET,
                    url = "/api/flights/3",
                    message = "Flight ID 3 not found"
                )
            )

        val exception = assertThrows<NoSuchElementException> {
            baggageClaimService.createBaggageClaim(request)
        }

        assertEquals("Flight ID 3 not found", exception.message)
    }

    @Test
    fun `createBaggageClaim throws exception when booking not found`() {
        authenticateAs(role = "CHECKIN_AGENT")

        val request = CreateBaggageClaimRequest(
            passengerId = 1L,
            bookingId = 2L,
            flightId = 3L
        )

        `when`(passengerFeignClient.getPassengerById(1L))
            .thenReturn(mock(PassengerResponse::class.java))
        `when`(flightFeignClient.getFlightById(3L))
            .thenReturn(mock(FlightResponse::class.java))

        `when`(bookingFeignClient.getBookingById(2L))
            .thenThrow(
                feignNotFound(
                    method = Request.HttpMethod.GET,
                    url = "/api/bookings/2",
                    message = "Booking ID 2 not found"
                )
            )

        val exception = assertThrows<NoSuchElementException> {
            baggageClaimService.createBaggageClaim(request)
        }

        assertEquals("Booking ID 2 not found", exception.message)
    }

    @Test
    fun `createBaggageClaim throws exception when claim already exists`() {
        authenticateAs(role = "CHECKIN_AGENT")

        val request = CreateBaggageClaimRequest(
            passengerId = 1L,
            bookingId = 2L,
            flightId = 3L
        )

        `when`(passengerFeignClient.getPassengerById(1L))
            .thenReturn(mock(PassengerResponse::class.java))
        `when`(bookingFeignClient.getBookingById(2L))
            .thenReturn(mock(BookingResponse::class.java))
        `when`(flightFeignClient.getFlightById(3L))
            .thenReturn(mock(FlightResponse::class.java))

        baggageClaimService.createBaggageClaim(request)

        val exception = assertThrows<ResourceAlreadyExistsException> {
            baggageClaimService.createBaggageClaim(request)
        }

        assertEquals(
            "Baggage claim already exists for Passenger ID 1 and Booking ID 2",
            exception.message
        )
    }

    @Test
    fun `findBaggageClaims as staff returns all claims when no filters`() {
        authenticateAs(role = "CHECKIN_AGENT")

        baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 1L,
                bookingId = 10L,
                flightId = 20L,
                receiptIssued = false
            )
        )

        baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 2L,
                bookingId = 11L,
                flightId = 21L,
                receiptIssued = true
            )
        )

        val result = baggageClaimService.findBaggageClaims(
            SearchBaggageClaimRequest()
        )

        assertEquals(2, result.size)
    }

    @Test
    fun `findBaggageClaims as staff filters by passenger id`() {
        authenticateAs(role = "AIRPORT_ADMIN")

        baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 1L,
                bookingId = 10L,
                flightId = 20L,
                receiptIssued = false
            )
        )

        baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 2L,
                bookingId = 11L,
                flightId = 21L,
                receiptIssued = true
            )
        )

        val result = baggageClaimService.findBaggageClaims(
            SearchBaggageClaimRequest(
                passengerId = 1L
            )
        )

        assertEquals(1, result.size)
        assertEquals(1L, result[0].passengerId)
    }

    @Test
    fun `findBaggageClaims filters by flight booking and receipt issued`() {
        authenticateAs(role = "CHECKIN_AGENT")

        baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 1L,
                bookingId = 10L,
                flightId = 20L,
                receiptIssued = false
            )
        )

        baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 1L,
                bookingId = 11L,
                flightId = 21L,
                receiptIssued = true
            )
        )

        val result = baggageClaimService.findBaggageClaims(
            SearchBaggageClaimRequest(
                passengerId = 1L,
                bookingId = 11L,
                flightId = 21L,
                receiptIssued = true
            )
        )

        assertEquals(1, result.size)
        assertEquals(11L, result[0].bookingId)
        assertEquals(21L, result[0].flightId)
        assertTrue(result[0].receiptIssued)
    }

    @Test
    fun `findBaggageClaims as passenger returns only own claims`() {
        authenticateAs(role = "PASSENGER", passengerId = 1L)

        baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 1L,
                bookingId = 10L,
                flightId = 20L,
                receiptIssued = false
            )
        )

        baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 2L,
                bookingId = 11L,
                flightId = 21L,
                receiptIssued = true
            )
        )

        val result = baggageClaimService.findBaggageClaims(
            SearchBaggageClaimRequest()
        )

        assertEquals(1, result.size)
        assertEquals(1L, result[0].passengerId)
    }

    @Test
    fun `findBaggageClaims as passenger without passenger id throws unauthorized`() {
        authenticateAs(role = "PASSENGER", passengerId = null)

        val exception = assertThrows<UnauthorizedException> {
            baggageClaimService.findBaggageClaims(SearchBaggageClaimRequest())
        }

        assertEquals("User is not a passenger", exception.message)
    }

    @Test
    fun `getBaggageClaimById returns claim for staff`() {
        authenticateAs(role = "CHECKIN_AGENT")

        val claim = baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 1L,
                bookingId = 10L,
                flightId = 20L,
                receiptIssued = false
            )
        )

        val result = baggageClaimService.getBaggageClaimById(claim.id)

        assertEquals(claim.id, result.id)
        assertEquals(1L, result.passengerId)
        assertEquals(10L, result.bookingId)
        assertEquals(20L, result.flightId)
    }

    @Test
    fun `getBaggageClaimById returns claim for owner passenger`() {
        authenticateAs(role = "PASSENGER", passengerId = 1L)

        val claim = baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 1L,
                bookingId = 10L,
                flightId = 20L,
                receiptIssued = false
            )
        )

        val result = baggageClaimService.getBaggageClaimById(claim.id)

        assertEquals(claim.id, result.id)
        assertEquals(1L, result.passengerId)
    }

    @Test
    fun `getBaggageClaimById throws unauthorized when passenger does not own claim`() {
        authenticateAs(role = "PASSENGER", passengerId = 1L)

        val claim = baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 2L,
                bookingId = 10L,
                flightId = 20L,
                receiptIssued = false
            )
        )

        val exception = assertThrows<UnauthorizedException> {
            baggageClaimService.getBaggageClaimById(claim.id)
        }

        assertEquals("You do not have access to this baggage claim", exception.message)
    }

    @Test
    fun `getBaggageClaimById throws not found when claim does not exist`() {
        authenticateAs(role = "CHECKIN_AGENT")

        val exception = assertThrows<NoSuchElementException> {
            baggageClaimService.getBaggageClaimById(999L)
        }

        assertEquals("Baggage Claim 999 not found", exception.message)
    }
}