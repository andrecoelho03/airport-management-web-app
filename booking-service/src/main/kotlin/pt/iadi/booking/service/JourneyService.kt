package pt.iadi.booking.service

import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Service
import pt.iadi.booking.dto.JourneyResponse
import pt.iadi.booking.dto.SearchJourneyRequest
import pt.iadi.booking.repository.JourneyRepository
import pt.iadi.booking.security.UserPrincipal
import feign.FeignException
import pt.iadi.booking.controller.FlightFeignClient
import pt.iadi.booking.dto.UpdateJourneyRequest
import pt.iadi.booking.exception.UnauthorizedException

@Service
class JourneyService(
    private val journeyRepository: JourneyRepository,
    private val flightFeignClient: FlightFeignClient
) {

    fun listJourneys (filter: SearchJourneyRequest): List<JourneyResponse> {
        val trueFilter = applyPassengerScope(filter)

        val journey = 
            if (trueFilter.passengerId == null && trueFilter.flightId == null && trueFilter.state == null && trueFilter.bookingId == null) {
                journeyRepository.findAll()
            } else {
                journeyRepository.searchJourneys(
                    state = trueFilter.state?.takeIf { it.isNotBlank() },
                    bookingId = trueFilter.bookingId,
                    flightId = trueFilter.flightId,
                    passengerId = trueFilter.passengerId
                )
            }

        return journey.map { it.toResponse() }
    }
        fun getJourney(id: Long): JourneyResponse {
        val journey = journeyRepository.findById(id).orElseThrow {
            NoSuchElementException("Journey ID $id not found")
        }
        return journey.toResponse()
    }

    fun getCurrentJourney(): JourneyResponse {
        val principal = SecurityContextHolder.getContext().authentication?.principal as? UserPrincipal
            ?: throw UnauthorizedException("Not authenticated")
        val passengerId = principal.passengerId
            ?: throw SecurityException("User is not a passenger")

        // Gets active journeys
        val active = journeyRepository.findActiveByPassengerId(passengerId)
        if (active.isEmpty()) {
            throw NoSuchElementException("No active journey found")
        }

        // For each gets flight date via Feign
        val withDate = active.mapNotNull { journey ->
            try {
                val flight = flightFeignClient.getFlightById(journey.flightId)
                journey to flight.dateOfOperation
            } catch (ex: FeignException.NotFound) {
                null   // ignores not found journeys
            }
        }

        if (withDate.isEmpty()) {
            throw NoSuchElementException("No active journey found")
        }

    // Orders through date and returns the most recent
    val sorted = withDate.sortedBy { it.second }
    val current = sorted.first().first
        return current.toResponse()
    }

    fun isJourneyOwner(id: Long): Boolean {
        val authentication = SecurityContextHolder.getContext().authentication
        val principal = authentication.principal as? UserPrincipal ?: return false
        val passengerId = principal.passengerId ?: return false

        val journey = journeyRepository.findById(id).orElse(null) ?: return false
        return journey.passengerId == passengerId
    }
    
    private fun applyPassengerScope(filter: SearchJourneyRequest): SearchJourneyRequest {
        val authentication = SecurityContextHolder.getContext().authentication
        val principal = authentication.principal as? UserPrincipal ?: return filter

        val isStaff = principal.authorities.any {
            it.authority == "ROLE_AIRPORT_ADMIN" || it.authority == "ROLE_CHECKIN_AGENT"
        }

        // Staff see all
        if (isStaff) return filter

        // Passenger sees his own
        return principal.passengerId?.let { filter.copy(passengerId = it) } ?: filter
    }

    fun updateJourneysByFlight(flightId: Long, request: UpdateJourneyRequest) {
        val journeys = journeyRepository.findByFlightId(flightId)
        if (journeys.isEmpty()) return

        val state = request.state?.uppercase() ?: return
        if (state == "IN_FLIGHT" || state == "ARRIVED") {
            journeys.forEach { journey ->
                if (isStateProgressing(journey.state, state)) {
                    journey.state = state
                }
            }
            journeyRepository.saveAll(journeys)
        }
    }

    fun updateJourney(id: Long, request: UpdateJourneyRequest): JourneyResponse {
        val journey = journeyRepository.findById(id).orElseThrow {
            NoSuchElementException("Journey ID $id not found")
        }

        request.baggageClaimId?.let { journey.baggageClaimId = it }
        request.state?.uppercase()?.let { journey.state = it }

        return journeyRepository.save(journey).toResponse()
    }

    private fun isStateProgressing(current: String, next: String): Boolean {
        val order = listOf("BOOKED", "CHECKED_IN", "BAGGAGE_DROPPED", "IN_FLIGHT", "ARRIVED", "COMPLETED")

        val currentIndex = order.indexOf(current)
        val nextIndex = order.indexOf(next)

        return nextIndex > currentIndex
    }

}
