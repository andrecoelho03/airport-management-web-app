package pt.iadi.baggage.controller

import com.fasterxml.jackson.databind.ObjectMapper
import feign.FeignException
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
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.transaction.annotation.Transactional
import pt.iadi.baggage.domain.BaggageClaim
import pt.iadi.baggage.dto.BookingResponse
import pt.iadi.baggage.dto.CreateBaggageClaimRequest
import pt.iadi.baggage.dto.FlightResponse
import pt.iadi.baggage.dto.PassengerResponse
import pt.iadi.baggage.repository.BaggageClaimRepository
import pt.iadi.baggage.security.UserPrincipal

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class BaggageClaimControllerIntegrationTest {

    @Autowired
    lateinit var mvc: MockMvc

    @Autowired
    lateinit var objectMapper: ObjectMapper

    @Autowired
    lateinit var baggageClaimRepository: BaggageClaimRepository

    @MockitoBean
    lateinit var passengerFeignClient: PassengerFeignClient

    @MockitoBean
    lateinit var flightFeignClient: FlightFeignClient

    @MockitoBean
    lateinit var bookingFeignClient: BookingFeignClient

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
    fun `create baggage claim returns created status`() {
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

        mvc.perform(
            post("/api/baggage-claims")
                .with(mockAuth(role = "CHECKIN_AGENT"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.passengerId").value(1L))
            .andExpect(jsonPath("$.bookingId").value(2L))
            .andExpect(jsonPath("$.flightId").value(3L))
    }

    @Test
    fun `create baggage claim returns not found when passenger does not exist`() {
        val request = CreateBaggageClaimRequest(
            passengerId = 1L,
            bookingId = 2L,
            flightId = 3L
        )

        `when`(passengerFeignClient.getPassengerById(1L))
            .thenThrow(mock(FeignException.NotFound::class.java))

        mvc.perform(
            post("/api/baggage-claims")
                .with(mockAuth(role = "CHECKIN_AGENT"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.error").value("NOT_FOUND"))
            .andExpect(jsonPath("$.message").value("Passenger ID 1 not found"))
    }

    @Test
    fun `create baggage claim returns conflict when claim already exists`() {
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

        baggageClaimRepository.save(
            BaggageClaim(
                passengerId = 1L,
                bookingId = 2L,
                flightId = 3L
            )
        )

        mvc.perform(
            post("/api/baggage-claims")
                .with(mockAuth(role = "CHECKIN_AGENT"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isConflict)
            .andExpect(jsonPath("$.error").value("CONFLICT"))
            .andExpect(jsonPath("$.message").value("Baggage claim already exists for Passenger ID 1 and Booking ID 2"))
    }

    @Test
    fun `create baggage claim as passenger returns forbidden`() {
        val request = CreateBaggageClaimRequest(
            passengerId = 1L,
            bookingId = 2L,
            flightId = 3L
        )

        mvc.perform(
            post("/api/baggage-claims")
                .with(mockAuth(role = "PASSENGER", passengerId = 1L))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isForbidden)
    }

    @Test
    fun `create baggage claim without authentication returns unauthorized`() {
        val request = CreateBaggageClaimRequest(
            passengerId = 1L,
            bookingId = 2L,
            flightId = 3L
        )

        mvc.perform(
            post("/api/baggage-claims")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isUnauthorized)
    }
}