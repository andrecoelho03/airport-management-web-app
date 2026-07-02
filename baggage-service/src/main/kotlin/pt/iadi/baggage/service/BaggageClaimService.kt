package pt.iadi.baggage.service

import feign.FeignException
import jakarta.transaction.Transactional
import org.springframework.stereotype.Service
import pt.iadi.baggage.controller.BookingFeignClient
import pt.iadi.baggage.controller.FlightFeignClient
import pt.iadi.baggage.controller.PassengerFeignClient
import pt.iadi.baggage.domain.BaggageClaim
import pt.iadi.baggage.dto.BaggageClaimResponse
import pt.iadi.baggage.dto.CreateBaggageClaimRequest
import pt.iadi.baggage.exception.ResourceAlreadyExistsException
import pt.iadi.baggage.repository.BaggageClaimRepository
import org.springframework.security.core.context.SecurityContextHolder
import pt.iadi.baggage.dto.SearchBaggageClaimRequest
import pt.iadi.baggage.security.UserPrincipal
import pt.iadi.baggage.exception.UnauthorizedException

@Service
class BaggageClaimService(
    private val baggageClaimRepository: BaggageClaimRepository,
    private val passengerFeignClient: PassengerFeignClient,
    private val flightFeignClient: FlightFeignClient,
    private val bookingFeignClient: BookingFeignClient
) {

    @Transactional
    fun createBaggageClaim(baggageClaim: CreateBaggageClaimRequest): BaggageClaimResponse {
        val authentication = SecurityContextHolder.getContext().authentication
        val principal = authentication.principal as UserPrincipal
        val isPassenger = authentication.authorities.any { it.authority == "ROLE_PASSENGER" }

        // MBAC: passenger can only create a claim for themselves
        val effectivePassengerId = if (isPassenger) {
            principal.passengerId ?: throw UnauthorizedException("User is not linked to a passenger profile")
        } else {
            baggageClaim.passengerId
        }

        val request = baggageClaim.copy(passengerId = effectivePassengerId)

        validatePassenger(request.passengerId)
        validateFlight(request.flightId)
        validateBooking(request.bookingId)

        if(baggageClaimRepository.existsByPassengerIdAndBookingId(request.passengerId, request.bookingId)) {
            throw ResourceAlreadyExistsException("Baggage claim already exists for Passenger ID ${baggageClaim.passengerId} and Booking ID ${baggageClaim.bookingId}")
        }

        val newBaggageClaim = BaggageClaim(
            receiptIssued = false,
            passengerId = request.passengerId,
            bookingId = request.bookingId,
            flightId = request.flightId,
        )

        val savedBaggageClaim = baggageClaimRepository.save(newBaggageClaim)
        return mapToResponse(savedBaggageClaim)
    }

    fun findBaggageClaims(filter: SearchBaggageClaimRequest): List<BaggageClaimResponse> {
        val authentication = SecurityContextHolder.getContext().authentication
        val principal = authentication.principal as UserPrincipal
        val isStaff = authentication.authorities.any {
            it.authority == "ROLE_AIRPORT_ADMIN" || it.authority == "ROLE_CHECKIN_AGENT"
        }

        val effectivePassengerId = if (!isStaff) {
            principal.passengerId ?: throw UnauthorizedException("User is not a passenger")
        } else {
            filter.passengerId
        }

        var results = if (effectivePassengerId != null) {
            baggageClaimRepository.findByPassengerId(effectivePassengerId)
        } else {
            baggageClaimRepository.findAll()
        }

        if (filter.flightId != null) results = results.filter { it.flightId == filter.flightId }
        if (filter.bookingId != null) results = results.filter { it.bookingId == filter.bookingId }
        if (filter.receiptIssued != null) results = results.filter { it.receiptIssued == filter.receiptIssued }

        return results.map { mapToResponse(it) }
    }

    fun getBaggageClaimById(id: Long): BaggageClaimResponse {
        val authentication = SecurityContextHolder.getContext().authentication
        val principal = authentication.principal as UserPrincipal
        val isStaff = authentication.authorities.any {
            it.authority == "ROLE_AIRPORT_ADMIN" || it.authority == "ROLE_CHECKIN_AGENT"
        }

        val claim = baggageClaimRepository.findById(id)
            .orElseThrow { NoSuchElementException("Baggage Claim $id not found") }

        if (!isStaff && claim.passengerId != principal.passengerId) {
            throw UnauthorizedException("You do not have access to this baggage claim")
        }

        return mapToResponse(claim)
    }

    private fun validatePassenger(id: Long) {
        try {
            passengerFeignClient.getPassengerById(id)
        } catch (ex: FeignException.NotFound) {
            throw NoSuchElementException("Passenger ID $id not found")
        }
    }

    private fun validateFlight(id: Long) {
        try {
            flightFeignClient.getFlightById(id)
        } catch (ex: FeignException.NotFound) {
            throw NoSuchElementException("Flight ID $id not found")
        }
    }

    private fun validateBooking(id: Long) {
        try {
            bookingFeignClient.getBookingById(id)
        } catch (ex: FeignException.NotFound) {
            throw NoSuchElementException("Booking ID $id not found")
        }
    }

    private fun mapToResponse(claim: BaggageClaim) = BaggageClaimResponse(
        id = claim.id,
        receiptIssued = claim.receiptIssued,
        passengerId = claim.passengerId,
        bookingId = claim.bookingId,
        flightId = claim.flightId
    )
}