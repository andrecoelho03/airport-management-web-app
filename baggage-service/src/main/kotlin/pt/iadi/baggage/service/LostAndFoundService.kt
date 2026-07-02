package pt.iadi.baggage.service

import feign.FeignException
import jakarta.transaction.Transactional
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Service
import pt.iadi.baggage.controller.PassengerFeignClient
import pt.iadi.baggage.domain.LostAndFound
import pt.iadi.baggage.dto.LostAndFoundRequest
import pt.iadi.baggage.dto.LostAndFoundResponse
import pt.iadi.baggage.exception.UnauthorizedException
import pt.iadi.baggage.repository.BaggageClaimRepository
import pt.iadi.baggage.repository.ItemRepository
import pt.iadi.baggage.repository.LostAndFoundRepository
import pt.iadi.baggage.security.UserPrincipal

@Service
class LostAndFoundService(
    private val lostAndFoundRepository: LostAndFoundRepository,
    private val baggageClaimRepository: BaggageClaimRepository,
    private val itemRepository: ItemRepository,
    private val passengerFeignClient: PassengerFeignClient
) {

    @Transactional
    fun createReport(request: LostAndFoundRequest): LostAndFoundResponse {
        val authentication = SecurityContextHolder.getContext().authentication
        val principal = authentication.principal as UserPrincipal
        val isAdmin = authentication.authorities.any { it.authority == "ROLE_AIRPORT_ADMIN" }

        val effectivePassengerId = if (isAdmin) {
            request.passengerId ?: throw IllegalStateException("Admin must provide passenger ID")
        } else {
            principal.passengerId ?: throw UnauthorizedException("User is not a passenger")
        }

        validatePassenger(effectivePassengerId)

        val claim = baggageClaimRepository.findById(request.baggageClaimId).orElseThrow {
            NoSuchElementException("Baggage Claim ${request.baggageClaimId} not found")
        }

        if (claim.passengerId != effectivePassengerId) {
            throw AccessDeniedException(
                "Passenger $effectivePassengerId does not own Baggage Claim ${request.baggageClaimId}"
            )
        }

        val report = LostAndFound(
            description = request.description,
            status = "REPORTED",
            baggageClaimId = request.baggageClaimId,
            passengerId = effectivePassengerId
        )

        return lostAndFoundRepository.save(report).toResponse()
    }

    fun listReports(status: String?): List<LostAndFoundResponse> {
        val authentication = SecurityContextHolder.getContext().authentication
        val principal = authentication.principal as UserPrincipal
        val isPassenger = authentication.authorities.any { it.authority == "ROLE_PASSENGER" }

        return if (isPassenger) {
            val pid = principal.passengerId ?: return emptyList()

            if (status != null) {
                lostAndFoundRepository.findByPassengerIdAndStatus(pid, status)
            } else {
                lostAndFoundRepository.findByPassengerId(pid)
            }
        } else {
            if (status != null) {
                lostAndFoundRepository.findByStatus(status)
            } else {
                lostAndFoundRepository.findAll()
            }
        }.map { it.toResponse() }
    }

    fun getReportById(id: Long): LostAndFoundResponse {
        val authentication = SecurityContextHolder.getContext().authentication
        val principal = authentication.principal as UserPrincipal
        val isPassenger = authentication.authorities.any { it.authority == "ROLE_PASSENGER" }

        val report = lostAndFoundRepository.findById(id).orElseThrow {
            NoSuchElementException("Lost & Found report $id not found")
        }

        if (isPassenger && report.passengerId != principal.passengerId) {
            throw AccessDeniedException("Access denied to report $id")
        }

        return report.toResponse()
    }

    @Transactional
    fun updateStatus(id: Long, status: String): LostAndFoundResponse {
        val valid = setOf("REPORTED", "INVESTIGATING", "MATCHED", "RESOLVED", "CLOSED")
        require(status in valid) { "Invalid status '$status'. Must be one of: $valid" }

        val report = lostAndFoundRepository.findById(id).orElseThrow {
            NoSuchElementException("Lost & Found report $id not found")
        }

        report.status = status
        return lostAndFoundRepository.save(report).toResponse()
    }

    @Transactional
    fun matchItem(reportId: Long, itemId: Long): LostAndFoundResponse {
        val report = lostAndFoundRepository.findById(reportId).orElseThrow {
            NoSuchElementException("Lost & Found report $reportId not found")
        }

        itemRepository.findById(itemId).orElseThrow {
            NoSuchElementException("Item $itemId not found")
        }

        report.itemId = itemId
        report.status = "MATCHED"
        return lostAndFoundRepository.save(report).toResponse()
    }

    private fun validatePassenger(id: Long) {
        try {
            passengerFeignClient.getPassengerById(id)
        } catch (ex: FeignException.NotFound) {
            throw NoSuchElementException("Passenger $id not found")
        }
    }
}