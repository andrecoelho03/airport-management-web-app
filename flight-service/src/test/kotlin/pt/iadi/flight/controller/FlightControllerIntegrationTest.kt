package pt.iadi.flight.controller

import com.fasterxml.jackson.databind.ObjectMapper
import feign.FeignException
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.eq
import org.mockito.Mockito.`when`
import org.mockito.Mockito.mock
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
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.transaction.annotation.Transactional
import pt.iadi.flight.dto.*
import pt.iadi.flight.security.UserPrincipal
import pt.iadi.flight.service.FlightService
import java.time.LocalDateTime

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class FlightControllerIntegrationTest {

    @Autowired
    lateinit var mvc: MockMvc

    @Autowired
    lateinit var objectMapper: ObjectMapper

    @Autowired
    lateinit var flightService: FlightService

    @MockitoBean
    lateinit var airlineFeignClient: AirlineFeignClient

    @MockitoBean
    lateinit var bookingFeignClient: BookingFeignClient

    private fun mockAuth(airlineId: Long?, role: String) = authentication(
        UsernamePasswordAuthenticationToken(
            UserPrincipal("testuser", airlineId, null, listOf(SimpleGrantedAuthority("ROLE_$role"))),
            null,
            listOf(SimpleGrantedAuthority("ROLE_$role"))
        )
    )

    @Test
    fun `create flight as airline rep for THEIR airline returns created`() {
        val request = CreateFlightRequest(
            flightNumber = "TP123",
            route = "LIS-POR",
            origin = "LIS",
            destination = "POR",
            dateOfOperation = LocalDateTime.now().plusDays(1),
            airlineId = 1L,
            aircraftTypeId = 1L,
            scheduleDeparture = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0),
            scheduleArrival = LocalDateTime.now().plusDays(1).withHour(11).withMinute(0),
            operationDays = 1
        )

        `when`(airlineFeignClient.getAirlineById(1L)).thenReturn(mock(AirlineResponse::class.java))
        `when`(airlineFeignClient.getAircraftTypeById(1L, 1L)).thenReturn(mock(AircraftTypeResponse::class.java))

        mvc.perform(
            post("/api/flights")
                .with(mockAuth(airlineId = 1L, role = "AIRLINE_REP"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.flightNumber").value("TP123"))
    }

    @Test
    fun `create flight as airline rep for DIFFERENT airline returns forbidden`() {
        val request = CreateFlightRequest(
            flightNumber = "TP123",
            route = "LIS-POR",
            origin = "LIS",
            destination = "POR",
            dateOfOperation = LocalDateTime.now().plusDays(1),
            airlineId = 999L,
            aircraftTypeId = 1L,
            scheduleDeparture = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0),
            scheduleArrival = LocalDateTime.now().plusDays(1).withHour(11).withMinute(0),
            operationDays = 1
        )

        mvc.perform(
            post("/api/flights")
                .with(mockAuth(airlineId = 1L, role = "AIRLINE_REP"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isForbidden)
    }

    @Test
    @WithMockUser(roles = ["AIRPORT_ADMIN"])
    fun `create flight as admin returns created regardless of airline`() {
        val request = CreateFlightRequest(
            flightNumber = "TP123",
            route = "LIS-POR",
            origin = "LIS",
            destination = "POR",
            dateOfOperation = LocalDateTime.now().plusDays(1),
            airlineId = 55L,
            aircraftTypeId = 1L,
            scheduleDeparture = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0),
            scheduleArrival = LocalDateTime.now().plusDays(1).withHour(11).withMinute(0),
            operationDays = 1
        )

        `when`(airlineFeignClient.getAirlineById(55L)).thenReturn(mock(AirlineResponse::class.java))
        `when`(airlineFeignClient.getAircraftTypeById(55L, 1L)).thenReturn(mock(AircraftTypeResponse::class.java))

        mvc.perform(
            post("/api/flights")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isCreated)
    }

    @Test
    @WithMockUser(roles = ["AIRPORT_ADMIN"])
    fun `create flight returns conflict when flight number already exists`() {
        val request = CreateFlightRequest(
            flightNumber = "TP123",
            route = "LIS-POR",
            origin = "LIS",
            destination = "POR",
            dateOfOperation = LocalDateTime.now().plusDays(1),
            airlineId = 1L,
            aircraftTypeId = 1L,
            scheduleDeparture = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0),
            scheduleArrival = LocalDateTime.now().plusDays(1).withHour(11).withMinute(0),
            operationDays = 1
        )

        `when`(airlineFeignClient.getAirlineById(1L)).thenReturn(mock(AirlineResponse::class.java))
        `when`(airlineFeignClient.getAircraftTypeById(1L, 1L)).thenReturn(mock(AircraftTypeResponse::class.java))

        flightService.createFlight(request)

        mvc.perform(
            post("/api/flights")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isConflict)
    }

    @Test
    @WithMockUser(roles = ["AIRPORT_ADMIN"])
    fun `create flight returns not found when airline does not exist`() {
        val request = CreateFlightRequest(
            flightNumber = "TP123",
            route = "LIS-POR",
            origin = "LIS",
            destination = "POR",
            dateOfOperation = LocalDateTime.now().plusDays(1),
            airlineId = 1L,
            aircraftTypeId = 1L,
            scheduleDeparture = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0),
            scheduleArrival = LocalDateTime.now().plusDays(1).withHour(11).withMinute(0),
            operationDays = 1
        )

        `when`(airlineFeignClient.getAirlineById(1L)).thenThrow(mock(FeignException.NotFound::class.java))

        mvc.perform(
            post("/api/flights")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.message").value("Airline ID 1 not found"))
    }

    @Test
    @WithMockUser(roles = ["AIRPORT_ADMIN"])
    fun `create flight with arrival before departure returns bad request status`() {
        val request = CreateFlightRequest(
            flightNumber = "TP123",
            route = "LIS-POR",
            origin = "LIS",
            destination = "POR",
            dateOfOperation = LocalDateTime.now().plusDays(1),
            airlineId = 1L,
            aircraftTypeId = 1L,
            scheduleDeparture = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0),
            scheduleArrival = LocalDateTime.now().plusDays(1).withHour(9).withMinute(0),
            operationDays = 1
        )

        mvc.perform(
            post("/api/flights")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.message").value("Schedule arrival must be after departure"))
    }

    @Test
    @WithMockUser(roles = ["PASSENGER"])
    fun `list flights returns ok status`() {
        mvc.perform(get("/api/flights"))
            .andExpect(status().isOk)
    }

    @Test
    @WithMockUser(roles = ["AIRPORT_ADMIN"])
    fun `get flight by id returns flight data`() {
        val request = CreateFlightRequest(
            flightNumber = "TP123",
            route = "LIS-POR",
            origin = "LIS",
            destination = "POR",
            dateOfOperation = LocalDateTime.now().plusDays(1),
            airlineId = 1L,
            aircraftTypeId = 1L,
            scheduleDeparture = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0),
            scheduleArrival = LocalDateTime.now().plusDays(1).withHour(11).withMinute(0),
            operationDays = 1
        )
        `when`(airlineFeignClient.getAirlineById(1L)).thenReturn(mock(AirlineResponse::class.java))
        `when`(airlineFeignClient.getAircraftTypeById(1L, 1L)).thenReturn(mock(AircraftTypeResponse::class.java))
        val flight = flightService.createFlight(request)

        mvc.perform(get("/api/flights/{id}", flight.id))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.flightNumber").value("TP123"))
    }

    @Test
    @WithMockUser(roles = ["AIRPORT_ADMIN"])
    fun `get flight by id returns not found when flight does not exist`() {
        mvc.perform(get("/api/flights/{id}", 9999L))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.message").value("Flight ID 9999 not found"))
    }

    @Test
    fun `update flight status as admin returns ok`() {
        val createReq = CreateFlightRequest(
            flightNumber = "TP123",
            route = "LIS-POR",
            origin = "LIS",
            destination = "POR",
            dateOfOperation = LocalDateTime.now().plusDays(1),
            airlineId = 1L,
            aircraftTypeId = 1L,
            scheduleDeparture = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0),
            scheduleArrival = LocalDateTime.now().plusDays(1).withHour(11).withMinute(0),
            operationDays = 1
        )
        `when`(airlineFeignClient.getAirlineById(1L)).thenReturn(mock(AirlineResponse::class.java))
        `when`(airlineFeignClient.getAircraftTypeById(1L, 1L)).thenReturn(mock(AircraftTypeResponse::class.java))
        val flight = flightService.createFlight(createReq)

        val updateReq = UpdateFlightStatusRequest(status = "BOARDING")

        mvc.perform(
            patch("/api/flights/{id}", flight.id)
                .with(mockAuth(airlineId = null, role = "AIRPORT_ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateReq))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.status").value("BOARDING"))
    }

    @Test
    @WithMockUser(roles = ["PASSENGER"])
    fun `update flight status as passenger returns forbidden`() {
        val updateReq = UpdateFlightStatusRequest(status = "IN_FLIGHT")
        mvc.perform(
            patch("/api/flights/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateReq))
        )
            .andExpect(status().isForbidden)
    }

    @Test
    @WithMockUser(roles = ["AIRPORT_ADMIN"])
    fun `update flight status returns not found for non-existent flight`() {
        val updateReq = UpdateFlightStatusRequest(status = "IN_FLIGHT")
        mvc.perform(
            patch("/api/flights/9999")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateReq))
        )
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.message").value("Flight ID 9999 not found"))
    }

    @Test
    fun `update flight status returns bad request for invalid transition`() {
        val createReq = CreateFlightRequest(
            flightNumber = "TP123",
            route = "LIS-POR",
            origin = "LIS",
            destination = "POR",
            dateOfOperation = LocalDateTime.now().plusDays(1),
            airlineId = 1L,
            aircraftTypeId = 1L,
            scheduleDeparture = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0),
            scheduleArrival = LocalDateTime.now().plusDays(1).withHour(11).withMinute(0),
            operationDays = 1
        )
        `when`(airlineFeignClient.getAirlineById(1L)).thenReturn(mock(AirlineResponse::class.java))
        `when`(airlineFeignClient.getAircraftTypeById(1L, 1L)).thenReturn(mock(AircraftTypeResponse::class.java))
        val flight = flightService.createFlight(createReq)

        val updateReq = UpdateFlightStatusRequest(status = "IN_FLIGHT")

        mvc.perform(
            patch("/api/flights/{id}", flight.id)
                .with(mockAuth(airlineId = null, role = "AIRPORT_ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateReq))
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.message").value("Cannot transition from 'SCHEDULED' to 'IN_FLIGHT'"))
    }

    @Test
    fun `update flight status returns service unavailable when booking service fails`() {
        val createReq = CreateFlightRequest(
            flightNumber = "TP123",
            route = "LIS-POR",
            origin = "LIS",
            destination = "POR",
            dateOfOperation = LocalDateTime.now().plusDays(1),
            airlineId = 1L,
            aircraftTypeId = 1L,
            scheduleDeparture = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0),
            scheduleArrival = LocalDateTime.now().plusDays(1).withHour(11).withMinute(0),
            operationDays = 1
        )
        `when`(airlineFeignClient.getAirlineById(1L)).thenReturn(mock(AirlineResponse::class.java))
        `when`(airlineFeignClient.getAircraftTypeById(1L, 1L)).thenReturn(mock(AircraftTypeResponse::class.java))
        val flight = flightService.createFlight(createReq)

        flightService.updateFlightStatus(flight.id, UpdateFlightStatusRequest(status = "BOARDING"))

        val updateReq = UpdateFlightStatusRequest(status = "IN_FLIGHT")

        `when`(bookingFeignClient.updateJourneysByFlight(flight.id, UpdateJourneyRequest(state = "IN_FLIGHT")))
            .thenThrow(mock(FeignException::class.java))

        mvc.perform(
            patch("/api/flights/{id}", flight.id)
                .with(mockAuth(airlineId = null, role = "AIRPORT_ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateReq))
        )
            .andExpect(status().isServiceUnavailable)
            .andExpect(jsonPath("$.error").value("SERVICE_UNAVAILABLE_ERROR"))
    }
}
