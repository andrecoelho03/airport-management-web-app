package pt.iadi.booking.service

import feign.FeignException
import feign.Request
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.transaction.annotation.Transactional
import pt.iadi.booking.controller.BaggageFeignClient
import pt.iadi.booking.controller.FlightFeignClient
import pt.iadi.booking.controller.PassengerFeignClient
import pt.iadi.booking.domain.Booking
import pt.iadi.booking.domain.Journey
import pt.iadi.booking.dto.FlightResponse
import pt.iadi.booking.dto.SearchJourneyRequest
import pt.iadi.booking.dto.UpdateJourneyRequest
import pt.iadi.booking.exception.UnauthorizedException
import pt.iadi.booking.repository.BookingRepository
import pt.iadi.booking.repository.JourneyRepository
import pt.iadi.booking.security.UserPrincipal
import java.time.LocalDateTime

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class JourneyServiceTest {

    @Autowired lateinit var journeyService: JourneyService
    @Autowired lateinit var journeyRepository: JourneyRepository
    @Autowired lateinit var bookingRepository: BookingRepository

    @MockitoBean lateinit var passengerFeignClient: PassengerFeignClient
    @MockitoBean lateinit var flightFeignClient: FlightFeignClient
    @MockitoBean lateinit var baggageFeignClient: BaggageFeignClient

    private lateinit var booking: Booking
    private lateinit var journey: Journey

    private fun setSecurityContext(passengerId: Long?, role: String) {
        val principal = UserPrincipal(
            "testuser", null, passengerId,
            listOf(SimpleGrantedAuthority("ROLE_$role"))
        )
        val auth = UsernamePasswordAuthenticationToken(principal, null, principal.authorities)
        val ctx = SecurityContextHolder.createEmptyContext()
        ctx.authentication = auth
        SecurityContextHolder.setContext(ctx)
    }

    private fun clearSecurityContext() = SecurityContextHolder.clearContext()

    @BeforeEach
    fun setup() {
        booking = bookingRepository.save(
            Booking(status = "BOOKED", bookingReference = "JRN001", passengerId = 1L, flightId = 10L)
        )
        journey = journeyRepository.save(
            Journey(state = "BOOKED", booking = booking, baggageClaimId = null, flightId = 10L, passengerId = 1L)
        )
    }

    @Test
    fun `listJourneys as PASSENGER returns only own journeys`() {
        setSecurityContext(passengerId = 1L, role = "PASSENGER")
        // Another passenger's journey
        val otherBooking = bookingRepository.save(
            Booking(status = "BOOKED", bookingReference = "JRN002", passengerId = 2L, flightId = 10L)
        )
        journeyRepository.save(Journey(state = "BOOKED", booking = otherBooking, baggageClaimId = null, flightId = 10L, passengerId = 2L))

        val result = journeyService.listJourneys(SearchJourneyRequest())

        assertTrue(result.all { it.passengerId == 1L })
        clearSecurityContext()
    }

    @Test
    fun `listJourneys as AIRPORT_ADMIN returns all journeys`() {
        setSecurityContext(passengerId = null, role = "AIRPORT_ADMIN")
        val otherBooking = bookingRepository.save(
            Booking(status = "BOOKED", bookingReference = "JRN002", passengerId = 2L, flightId = 10L)
        )
        journeyRepository.save(Journey(state = "BOOKED", booking = otherBooking, baggageClaimId = null, flightId = 10L, passengerId = 2L))

        val result = journeyService.listJourneys(SearchJourneyRequest())

        assertTrue(result.size >= 2)
        clearSecurityContext()
    }

    @Test
    fun `listJourneys filtered by state returns matching journeys`() {
        setSecurityContext(passengerId = null, role = "AIRPORT_ADMIN")
        val otherBooking = bookingRepository.save(
            Booking(status = "CHECKED_IN", bookingReference = "JRN003", passengerId = 3L, flightId = 10L)
        )
        journeyRepository.save(Journey(state = "CHECKED_IN", booking = otherBooking, baggageClaimId = null, flightId = 10L, passengerId = 3L))

        val result = journeyService.listJourneys(SearchJourneyRequest(state = "BOOKED"))

        assertTrue(result.all { it.state == "BOOKED" })
        clearSecurityContext()
    }

    @Test
    fun `getJourney returns journey when found`() {
        val result = journeyService.getJourney(journey.id)

        assertEquals(journey.id, result.id)
        assertEquals("BOOKED", result.state)
        assertEquals(1L, result.passengerId)
    }

    @Test
    fun `getJourney throws NoSuchElementException when not found`() {
        assertThrows<NoSuchElementException> {
            journeyService.getJourney(9999L)
        }
    }

    @Test
    fun `isJourneyOwner returns true when passenger owns journey`() {
        setSecurityContext(passengerId = 1L, role = "PASSENGER")

        assertTrue(journeyService.isJourneyOwner(journey.id))
        clearSecurityContext()
    }

    @Test
    fun `isJourneyOwner returns false when passenger does not own journey`() {
        setSecurityContext(passengerId = 2L, role = "PASSENGER")

        assertFalse(journeyService.isJourneyOwner(journey.id))
        clearSecurityContext()
    }

    @Test
    fun `isJourneyOwner returns false when journey does not exist`() {
        setSecurityContext(passengerId = 1L, role = "PASSENGER")

        assertFalse(journeyService.isJourneyOwner(9999L))
        clearSecurityContext()
    }

    @Test
    fun `updateJourneysByFlight updates matching journeys to IN_FLIGHT`() {
        journey.state = "CHECKED_IN"
        journeyRepository.save(journey)

        journeyService.updateJourneysByFlight(10L, UpdateJourneyRequest(state = "IN_FLIGHT"))

        val updated = journeyRepository.findById(journey.id).get()
        assertEquals("IN_FLIGHT", updated.state)
    }

    @Test
    fun `updateJourneysByFlight does nothing when no journeys exist for flight`() {
        // Should complete without throwing
        journeyService.updateJourneysByFlight(99999L, UpdateJourneyRequest(state = "IN_FLIGHT"))
    }

    @Test
    fun `updateJourney updates state and baggageClaimId`() {
        val result = journeyService.updateJourney(journey.id, UpdateJourneyRequest(state = "CHECKED_IN", baggageClaimId = 5L))

        assertEquals("CHECKED_IN", result.state)
        assertEquals(5L, result.baggageClaimId)
    }

    @Test
    fun `updateJourney throws NoSuchElementException when not found`() {
        assertThrows<NoSuchElementException> {
            journeyService.updateJourney(9999L, UpdateJourneyRequest(state = "CHECKED_IN"))
        }
    }

    @Test
    fun `getCurrentJourney returns most recent active journey for passenger`() {
        setSecurityContext(passengerId = 1L, role = "PASSENGER")
        journey.state = "CHECKED_IN"
        journeyRepository.save(journey)

        `when`(flightFeignClient.getFlightById(10L)).thenReturn(
            FlightResponse(
                id = 10L,
                flightNumber = "TP100",
                route = "LIS-OPO",
                origin = "LIS",
                destination = "OPO",
                status = "BOARDING",
                dateOfOperation = LocalDateTime.now().plusHours(2),
                airlineId = 1L,
                aircraftTypeId = 1L
            )
        )

        val result = journeyService.getCurrentJourney()

        assertNotNull(result)
        assertEquals(1L, result.passengerId)
        clearSecurityContext()
    }

    @Test
    fun `getCurrentJourney throws UnauthorizedException when not authenticated`() {
        val ctx = SecurityContextHolder.createEmptyContext()
        ctx.authentication = UsernamePasswordAuthenticationToken("anon", null, emptyList())
        SecurityContextHolder.setContext(ctx)

        assertThrows<UnauthorizedException> {
            journeyService.getCurrentJourney()
        }
        clearSecurityContext()
    }

    @Test
    fun `getCurrentJourney throws SecurityException when principal has no passengerId`() {
        setSecurityContext(passengerId = null, role = "AIRPORT_ADMIN")

        assertThrows<SecurityException> {
            journeyService.getCurrentJourney()
        }
        clearSecurityContext()
    }

    @Test
    fun `getCurrentJourney throws NoSuchElementException when no active journeys`() {
        setSecurityContext(passengerId = 99L, role = "PASSENGER")

        assertThrows<NoSuchElementException> {
            journeyService.getCurrentJourney()
        }
        clearSecurityContext()
    }
}
