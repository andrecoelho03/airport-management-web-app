package pt.iadi.booking.controller

import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Test
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.transaction.annotation.Transactional
import pt.iadi.booking.domain.Booking
import pt.iadi.booking.domain.Journey
import pt.iadi.booking.dto.FlightResponse
import pt.iadi.booking.dto.UpdateJourneyRequest
import pt.iadi.booking.repository.BookingRepository
import pt.iadi.booking.repository.JourneyRepository
import pt.iadi.booking.security.UserPrincipal
import java.time.LocalDateTime

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class JourneyControllerIntegrationTest {

    @Autowired
    lateinit var mvc: MockMvc

    @Autowired
    lateinit var objectMapper: ObjectMapper

    @Autowired
    lateinit var bookingRepository: BookingRepository

    @Autowired
    lateinit var journeyRepository: JourneyRepository

    @MockitoBean
    lateinit var flightFeignClient: FlightFeignClient

    private fun mockAuth(role: String, passengerId: Long? = null) = authentication(
        UsernamePasswordAuthenticationToken(
            UserPrincipal("testuser", null, passengerId, listOf(SimpleGrantedAuthority("ROLE_$role"))),
            null,
            listOf(SimpleGrantedAuthority("ROLE_$role"))
        )
    )

    private fun createJourney(passengerId: Long, flightId: Long, state: String = "BOOKED"): Journey {
        val booking = bookingRepository.save(
            Booking(status = "CONFIRMED", bookingReference = "REF-$passengerId-$flightId", passengerId = passengerId, flightId = flightId)
        )
        return journeyRepository.save(
            Journey(state = state, booking = booking, flightId = flightId, passengerId = passengerId)
        )
    }

    @Test
    fun `listJourneys as PASSENGER returns only own journeys`() {
        createJourney(passengerId = 1L, flightId = 10L)
        createJourney(passengerId = 2L, flightId = 20L)

        mvc.perform(
            get("/api/journeys")
                .with(mockAuth(role = "PASSENGER", passengerId = 1L))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].passengerId").value(1))
    }

    @Test
    fun `listJourneys as CHECKIN_AGENT returns all journeys`() {
        createJourney(passengerId = 1L, flightId = 10L)
        createJourney(passengerId = 2L, flightId = 20L)

        mvc.perform(
            get("/api/journeys")
                .with(mockAuth(role = "CHECKIN_AGENT"))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(2))
    }

    @Test
    fun `listJourneys as AIRPORT_ADMIN returns all journeys`() {
        createJourney(passengerId = 1L, flightId = 10L)
        createJourney(passengerId = 2L, flightId = 20L)

        mvc.perform(
            get("/api/journeys")
                .with(mockAuth(role = "AIRPORT_ADMIN"))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(2))
    }

    @Test
    fun `listJourneys filtered by state returns matching journeys`() {
        createJourney(passengerId = 1L, flightId = 10L, state = "BOOKED")
        createJourney(passengerId = 2L, flightId = 20L, state = "CHECKED_IN")

        mvc.perform(
            get("/api/journeys")
                .param("state", "BOOKED")
                .with(mockAuth(role = "AIRPORT_ADMIN"))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].state").value("BOOKED"))
    }

    @Test
    fun `listJourneys filtered by bookingId returns matching journeys`() {
        val journey = createJourney(passengerId = 1L, flightId = 10L)
        createJourney(passengerId = 2L, flightId = 20L)

        mvc.perform(
            get("/api/journeys")
                .param("bookingId", journey.booking.id.toString())
                .with(mockAuth(role = "AIRPORT_ADMIN"))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].bookingId").value(journey.booking.id))
    }

    @Test
    fun `listJourneys as AIRLINE_REP returns forbidden`() {
        mvc.perform(
            get("/api/journeys")
                .with(mockAuth(role = "AIRLINE_REP"))
        )
            .andExpect(status().isForbidden)
    }

    @Test
    fun `listJourneys without authentication returns unauthorized`() {
        mvc.perform(get("/api/journeys"))
            .andExpect(status().isUnauthorized)
    }

    @Test
    fun `getJourneyById as AIRPORT_ADMIN returns journey`() {
        val journey = createJourney(passengerId = 1L, flightId = 10L)

        mvc.perform(
            get("/api/journeys/${journey.id}")
                .with(mockAuth(role = "AIRPORT_ADMIN"))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(journey.id))
            .andExpect(jsonPath("$.passengerId").value(1))
            .andExpect(jsonPath("$.flightId").value(10))
    }

    @Test
    fun `getJourneyById as CHECKIN_AGENT returns journey`() {
        val journey = createJourney(passengerId = 1L, flightId = 10L)

        mvc.perform(
            get("/api/journeys/${journey.id}")
                .with(mockAuth(role = "CHECKIN_AGENT"))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(journey.id))
    }

    @Test
    fun `getJourneyById as owner PASSENGER returns journey`() {
        val journey = createJourney(passengerId = 1L, flightId = 10L)

        mvc.perform(
            get("/api/journeys/${journey.id}")
                .with(mockAuth(role = "PASSENGER", passengerId = 1L))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(journey.id))
    }

    @Test
    fun `getJourneyById as non-owner PASSENGER returns forbidden`() {
        val journey = createJourney(passengerId = 1L, flightId = 10L)

        mvc.perform(
            get("/api/journeys/${journey.id}")
                .with(mockAuth(role = "PASSENGER", passengerId = 99L))
        )
            .andExpect(status().isForbidden)
    }

    @Test
    @WithMockUser(roles = ["AIRPORT_ADMIN"])
    fun `getJourneyById returns not found when journey does not exist`() {
        mvc.perform(get("/api/journeys/99999"))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.message").value("Journey ID 99999 not found"))
    }

    @Test
    fun `getJourneyById without authentication returns unauthorized`() {
        val journey = createJourney(passengerId = 1L, flightId = 10L)

        mvc.perform(get("/api/journeys/${journey.id}"))
            .andExpect(status().isUnauthorized)
    }

    @Test
    fun `getCurrentJourney as PASSENGER with active journey returns journey`() {
        val journey = createJourney(passengerId = 1L, flightId = 10L, state = "CHECKED_IN")

        `when`(flightFeignClient.getFlightById(10L)).thenReturn(
            FlightResponse(id = 10L, flightNumber = "TP100", route = "LIS-OPO", origin = "LIS",
                destination = "OPO", status = "SCHEDULED", dateOfOperation = LocalDateTime.now(),
                airlineId = 1L, aircraftTypeId = 1L)
        )

        mvc.perform(
            get("/api/journeys")
                .param("current", "true")
                .with(mockAuth(role = "PASSENGER", passengerId = 1L))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(journey.id))
    }

    @Test
    fun `getCurrentJourney as PASSENGER with no active journey returns not found`() {
        mvc.perform(
            get("/api/journeys")
                .param("current", "true")
                .with(mockAuth(role = "PASSENGER", passengerId = 1L))
        )
            .andExpect(status().isNotFound)
    }

    @Test
    fun `getCurrentJourney as AIRPORT_ADMIN returns forbidden`() {
        mvc.perform(
            get("/api/journeys")
                .param("current", "true")
                .with(mockAuth(role = "AIRPORT_ADMIN"))
        )
            .andExpect(status().isForbidden)
    }

    @Test
    fun `getCurrentJourney without authentication returns unauthorized`() {
        mvc.perform(
            get("/api/journeys")
                .param("current", "true")
        )
            .andExpect(status().isUnauthorized)
    }

    @Test
    fun `updateJourney as AIRPORT_ADMIN updates state`() {
        val journey = createJourney(passengerId = 1L, flightId = 10L, state = "BOOKED")
        val update = UpdateJourneyRequest(state = "CHECKED_IN")

        mvc.perform(
            patch("/api/journeys/${journey.id}")
                .with(mockAuth(role = "AIRPORT_ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.state").value("CHECKED_IN"))
    }

    @Test
    fun `updateJourney as owner PASSENGER updates state`() {
        val journey = createJourney(passengerId = 1L, flightId = 10L, state = "BOOKED")
        val update = UpdateJourneyRequest(state = "CHECKED_IN")

        mvc.perform(
            patch("/api/journeys/${journey.id}")
                .with(mockAuth(role = "PASSENGER", passengerId = 1L))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.state").value("CHECKED_IN"))
    }

    @Test
    fun `updateJourney as non-owner PASSENGER returns forbidden`() {
        val journey = createJourney(passengerId = 1L, flightId = 10L)
        val update = UpdateJourneyRequest(state = "CHECKED_IN")

        mvc.perform(
            patch("/api/journeys/${journey.id}")
                .with(mockAuth(role = "PASSENGER", passengerId = 99L))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update))
        )
            .andExpect(status().isForbidden)
    }

    @Test
    fun `updateJourney as CHECKIN_AGENT returns forbidden`() {
        val journey = createJourney(passengerId = 1L, flightId = 10L)
        val update = UpdateJourneyRequest(state = "CHECKED_IN")

        mvc.perform(
            patch("/api/journeys/${journey.id}")
                .with(mockAuth(role = "CHECKIN_AGENT"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update))
        )
            .andExpect(status().isForbidden)
    }

    @Test
    @WithMockUser(roles = ["AIRPORT_ADMIN"])
    fun `updateJourney returns not found when journey does not exist`() {
        val update = UpdateJourneyRequest(state = "CHECKED_IN")

        mvc.perform(
            patch("/api/journeys/99999")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update))
        )
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.message").value("Journey ID 99999 not found"))
    }

    @Test
    fun `updateJourney without authentication returns unauthorized`() {
        val journey = createJourney(passengerId = 1L, flightId = 10L)
        val update = UpdateJourneyRequest(state = "CHECKED_IN")

        mvc.perform(
            patch("/api/journeys/${journey.id}")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update))
        )
            .andExpect(status().isUnauthorized)
    }

    @Test
    fun `updateJourneysByFlight as AIRPORT_ADMIN updates all journeys for flight`() {
        createJourney(passengerId = 1L, flightId = 10L, state = "CHECKED_IN")
        createJourney(passengerId = 2L, flightId = 10L, state = "CHECKED_IN")
        val update = UpdateJourneyRequest(state = "IN_FLIGHT")

        mvc.perform(
            patch("/api/journeys")
                .param("flightId", "10")
                .with(mockAuth(role = "AIRPORT_ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update))
        )
            .andExpect(status().isOk)
    }

    @Test
    fun `updateJourneysByFlight as CHECKIN_AGENT returns forbidden`() {
        val update = UpdateJourneyRequest(state = "IN_FLIGHT")

        mvc.perform(
            patch("/api/journeys")
                .param("flightId", "10")
                .with(mockAuth(role = "CHECKIN_AGENT"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update))
        )
            .andExpect(status().isForbidden)
    }

    @Test
    fun `updateJourneysByFlight as PASSENGER returns forbidden`() {
        val update = UpdateJourneyRequest(state = "IN_FLIGHT")

        mvc.perform(
            patch("/api/journeys")
                .param("flightId", "10")
                .with(mockAuth(role = "PASSENGER", passengerId = 1L))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update))
        )
            .andExpect(status().isForbidden)
    }

    @Test
    fun `updateJourneysByFlight without authentication returns unauthorized`() {
        val update = UpdateJourneyRequest(state = "IN_FLIGHT")

        mvc.perform(
            patch("/api/journeys")
                .param("flightId", "10")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update))
        )
            .andExpect(status().isUnauthorized)
    }
}
