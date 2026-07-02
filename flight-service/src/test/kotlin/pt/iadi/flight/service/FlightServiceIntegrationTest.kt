package pt.iadi.flight.service

import feign.FeignException
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.Mockito.`when`
import org.mockito.Mockito.mock
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.transaction.annotation.Transactional
import pt.iadi.flight.controller.AirlineFeignClient
import pt.iadi.flight.controller.BookingFeignClient
import pt.iadi.flight.dto.*
import pt.iadi.flight.exception.ResourceAlreadyExistsException
import pt.iadi.flight.exception.ServiceUnavailableException
import pt.iadi.flight.repository.FlightRepository
import java.time.LocalDateTime

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class FlightServiceIntegrationTest {

    @Autowired
    lateinit var flightService: FlightService

    @Autowired
    lateinit var flightRepository: FlightRepository

    @MockitoBean
    lateinit var airlineFeignClient: AirlineFeignClient

    @MockitoBean
    lateinit var bookingFeignClient: BookingFeignClient

    @Test
    fun `create flight successfully`() {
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

        val response = flightService.createFlight(request)

        assertNotNull(response.id)
        assertEquals("TP123", response.flightNumber)
        assertEquals("SCHEDULED", response.status)
        assertTrue(flightRepository.existsById(response.id))
    }

    @Test
    fun `create flight throws exception when flight number already exists for same airline`() {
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

        assertThrows<ResourceAlreadyExistsException> {
            flightService.createFlight(request)
        }
    }

    @Test
    fun `create flight throws exception when airline not found`() {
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

        assertThrows<NoSuchElementException> {
            flightService.createFlight(request)
        }
    }

    @Test
    fun `create flight throws exception when aircraft type not found`() {
        val request = CreateFlightRequest(
            flightNumber = "TP-AIRCRAFT",
            route = "LIS-POR",
            origin = "LIS",
            destination = "POR",
            dateOfOperation = LocalDateTime.now().plusDays(1),
            airlineId = 1L,
            aircraftTypeId = 999L,
            scheduleDeparture = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0),
            scheduleArrival = LocalDateTime.now().plusDays(1).withHour(11).withMinute(0),
            operationDays = 1
        )

        `when`(airlineFeignClient.getAirlineById(1L)).thenReturn(mock(AirlineResponse::class.java))
        `when`(airlineFeignClient.getAircraftTypeById(1L, 999L)).thenThrow(mock(FeignException.NotFound::class.java))

        assertThrows<NoSuchElementException> {
            flightService.createFlight(request)
        }
    }

    @Test
    fun `create flight throws exception when departure is before now`() {
        val request = CreateFlightRequest(
            flightNumber = "TP-PAST",
            route = "LIS-POR",
            origin = "LIS",
            destination = "POR",
            dateOfOperation = LocalDateTime.now().plusDays(1),
            airlineId = 1L,
            aircraftTypeId = 1L,
            scheduleDeparture = LocalDateTime.now().minusHours(1),
            scheduleArrival = LocalDateTime.now().plusDays(1).withHour(11).withMinute(0),
            operationDays = 1
        )

        val exception = assertThrows<IllegalArgumentException> {
            flightService.createFlight(request)
        }
        assertEquals("Schedule departure time must be in the future", exception.message)
    }

    @Test
    fun `create flight throws exception when arrival is before departure`() {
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

        `when`(airlineFeignClient.getAirlineById(1L)).thenReturn(mock(AirlineResponse::class.java))
        `when`(airlineFeignClient.getAircraftTypeById(1L, 1L)).thenReturn(mock(AircraftTypeResponse::class.java))

        val exception = assertThrows<IllegalArgumentException> {
            flightService.createFlight(request)
        }
        assertEquals("Schedule arrival must be after departure", exception.message)
    }

    @Test
    fun `list flights with filters returns correct results`() {
        val req1 = CreateFlightRequest("TP123", "LIS-POR", "LIS", "POR", LocalDateTime.now().plusDays(1), 1L, 1L,
            LocalDateTime.now().plusDays(1).withHour(10).withMinute(0), LocalDateTime.now().plusDays(1).withHour(11).withMinute(0), 1)
        val req2 = CreateFlightRequest("TP456", "LIS-MAD", "LIS", "MAD", LocalDateTime.now().plusDays(1), 1L, 1L,
            LocalDateTime.now().plusDays(1).withHour(12).withMinute(0), LocalDateTime.now().plusDays(1).withHour(13).withMinute(0), 1)
        
        `when`(airlineFeignClient.getAirlineById(1L)).thenReturn(mock(AirlineResponse::class.java))
        `when`(airlineFeignClient.getAircraftTypeById(1L, 1L)).thenReturn(mock(AircraftTypeResponse::class.java))
        
        flightService.createFlight(req1)
        flightService.createFlight(req2)

        val results = flightService.listFlights(SearchFlightRequest(origin = "LIS", destination = "MAD"))
        
        assertEquals(1, results.size)
        assertEquals("TP456", results[0].flightNumber)
    }

    @Test
    fun `get flight by id successfully`() {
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
        val created = flightService.createFlight(request)

        val found = flightService.getFlightById(created.id)

        assertEquals(created.id, found.id)
        assertEquals("TP123", found.flightNumber)
    }

    @Test
    fun `get flight by id throws exception when not found`() {
        assertThrows<NoSuchElementException> {
            flightService.getFlightById(9999L)
        }
    }

    @Test
    fun `update flight status successfully`() {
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

        val response = flightService.updateFlightStatus(flight.id, UpdateFlightStatusRequest(status = "BOARDING"))

        assertEquals("BOARDING", response.status)
        val updatedFlight = flightRepository.findById(flight.id).get()
        assertEquals("BOARDING", updatedFlight.status)
    }

    @Test
    fun `update flight status throws exception when flight not found`() {
        assertThrows<NoSuchElementException> {
            flightService.updateFlightStatus(9999L, UpdateFlightStatusRequest(status = "BOARDING"))
        }
    }

    @Test
    fun `update flight status throws exception for invalid status name`() {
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

        val exception = assertThrows<IllegalArgumentException> {
            flightService.updateFlightStatus(flight.id, UpdateFlightStatusRequest(status = "INVALID_STATUS"))
        }
        assertTrue(exception.message!!.contains("Invalid status 'INVALID_STATUS'"))
    }

    @Test
    fun `update flight status throws exception for invalid transition`() {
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

        assertThrows<IllegalArgumentException> {
            flightService.updateFlightStatus(flight.id, UpdateFlightStatusRequest(status = "IN_FLIGHT"))
        }
    }

    @Test
    fun `update flight status throws service unavailable when booking service fails`() {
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

        flightService.updateFlightStatus(flight.id, UpdateFlightStatusRequest(status = "BOARDING"))

        `when`(bookingFeignClient.updateJourneysByFlight(flight.id, UpdateJourneyRequest(state = "IN_FLIGHT")))
            .thenThrow(mock(FeignException::class.java))

        assertThrows<ServiceUnavailableException> {
            flightService.updateFlightStatus(flight.id, UpdateFlightStatusRequest(status = "IN_FLIGHT"))
        }
    }
}
