package pt.iadi.flight.service

import feign.FeignException
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Service
import pt.iadi.flight.controller.AirlineFeignClient
import pt.iadi.flight.domain.Flight
import pt.iadi.flight.domain.Schedule
import pt.iadi.flight.dto.CreateFlightRequest
import pt.iadi.flight.dto.SearchFlightRequest
import pt.iadi.flight.dto.UpdateFlightStatusRequest
import pt.iadi.flight.dto.FlightResponse
import pt.iadi.flight.repository.FlightRepository
import pt.iadi.flight.repository.ScheduleRepository
import pt.iadi.flight.exception.ResourceAlreadyExistsException
import java.time.LocalDateTime
import java.time.LocalTime
import org.springframework.transaction.annotation.Transactional
import pt.iadi.flight.controller.BookingFeignClient
import pt.iadi.flight.dto.UpdateJourneyRequest
import pt.iadi.flight.exception.ServiceUnavailableException
import pt.iadi.flight.security.UserPrincipal

@Service
class FlightService(
    private val flightRepository: FlightRepository,
    private val scheduleRepository: ScheduleRepository,
    private val airlineFeignClient: AirlineFeignClient,
    private val bookingFeignClient: BookingFeignClient
) {

    @Transactional(readOnly = true)   // necessário para aceder a schedule (FetchType.LAZY) sem LazyInitializationException
    fun listFlights(filter: SearchFlightRequest): List<FlightResponse> {
        val origin = filter.origin?.takeIf { it.isNotBlank() }
        val destination = filter.destination?.takeIf { it.isNotBlank() }
        val date = filter.date

        val flights = if (origin == null && destination == null && date == null) {
            flightRepository.findAll()
        } else {
            val startOfDay = date?.atStartOfDay()
            val endOfDay = date?.atTime(LocalTime.MAX)
            flightRepository.searchFlights(
                origin = origin?.uppercase(),
                destination = destination?.uppercase(),
                startOfDay = startOfDay,
                endOfDay = endOfDay
            )
        }

        return flights.map { it.toResponse() }
    }

    @Transactional
    fun createFlight(flight: CreateFlightRequest): FlightResponse {
        flightRepository.findByFlightNumberAndAirlineId(flight.flightNumber.uppercase(), flight.airlineId).ifPresent {
            throw ResourceAlreadyExistsException("Flight number ${flight.flightNumber} already exists for Airline ID ${flight.airlineId}")
        }

        try {
            airlineFeignClient.getAirlineById(flight.airlineId)
        } catch (ex: FeignException.NotFound) {
            throw NoSuchElementException("Airline ID ${flight.airlineId} not found")
        }

        try {
            airlineFeignClient.getAircraftTypeById(flight.airlineId, flight.aircraftTypeId)
        } catch (ex: FeignException.NotFound) {
            throw NoSuchElementException("Aircraft Type ID ${flight.aircraftTypeId} not found")
        }

        val now = LocalDateTime.now()
        if (flight.scheduleDeparture.isBefore(now)) {
            throw IllegalArgumentException("Schedule departure time must be in the future")
        }
        if (flight.scheduleArrival.isBefore(flight.scheduleDeparture)) {
            throw IllegalArgumentException("Schedule arrival must be after departure")
        }

        val schedule = Schedule(
            departure = flight.scheduleDeparture,
            arrival = flight.scheduleArrival,
            operationDays = flight.operationDays
        )

        val savedSchedule = scheduleRepository.save(schedule)
        val operationDate = (flight.dateOfOperation ?: flight.scheduleDeparture).toLocalDate().atStartOfDay()
        val newFlight = Flight(
            flightNumber = flight.flightNumber.uppercase(),
            route = flight.route.uppercase(),
            origin = flight.origin.uppercase(),
            destination = flight.destination.uppercase(),
            status = "SCHEDULED",
            dateOfOperation = operationDate,
            airlineId = flight.airlineId,
            schedule = savedSchedule,
            aircraftTypeId = flight.aircraftTypeId
        )

        val savedFlight = flightRepository.save(newFlight)
        return savedFlight.toResponse()
    }

    @Transactional(readOnly = true)   // necessário para aceder a schedule (FetchType.LAZY)
    fun getFlightById(id: Long): FlightResponse {
        val flight = flightRepository.findById(id).orElseThrow {
            NoSuchElementException("Flight ID $id not found")
        }
        return flight.toResponse()
    }

    fun isFromAirline(airlineId: Long): Boolean {
        val authentication = SecurityContextHolder.getContext().authentication
        val principal = authentication.principal as? UserPrincipal ?: return false
        return principal.airlineId == airlineId
    }

    @Transactional
    fun updateFlightStatus(id: Long, request: UpdateFlightStatusRequest): FlightResponse {
        val flight = flightRepository.findById(id).orElseThrow {
            NoSuchElementException("Flight ID $id not found")
        }

        val newStatus = request.status.uppercase()

        if (newStatus !in VALID_STATUSES) {
            throw IllegalArgumentException("Invalid status '$newStatus'. Valid: ${VALID_STATUSES.joinToString()}")
        }

        if (!isValidTransition(flight.status, newStatus)) {
            throw IllegalArgumentException("Cannot transition from '${flight.status}' to '$newStatus'")
        }

        flight.status = newStatus
        val savedFlight = flightRepository.save(flight)

        if (newStatus == "IN_FLIGHT" || newStatus == "ARRIVED") {
            try {
                bookingFeignClient.updateJourneysByFlight(flight.id, UpdateJourneyRequest(state = newStatus))
            } catch (ex: FeignException) {
                throw ServiceUnavailableException("Update Flight status failed: Could not update Journeys.")
            }
        }

        return savedFlight.toResponse()
    }

    private fun isValidTransition(currentState: String, newState: String): Boolean {
        if (currentState == newState) return true
        return newState in TRANSITIONS[currentState].orEmpty()
    }

    companion object {
        private val VALID_STATUSES = setOf(
            "SCHEDULED", "BOARDING", "IN_FLIGHT", "ARRIVED", "DELAYED", "CANCELLED"
        )

        private val TRANSITIONS = mapOf(
            "SCHEDULED" to setOf("BOARDING", "DELAYED", "CANCELLED"),
            "BOARDING"  to setOf("IN_FLIGHT", "DELAYED", "CANCELLED"),
            "IN_FLIGHT" to setOf("ARRIVED", "DELAYED"),
            "DELAYED"   to setOf("SCHEDULED", "BOARDING", "IN_FLIGHT", "CANCELLED"),
            "ARRIVED"   to emptySet(),
            "CANCELLED" to emptySet()
        )
    }
}