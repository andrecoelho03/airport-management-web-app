package pt.iadi.webapp.dto

import java.time.LocalDateTime
import java.time.LocalDate

/**
 * DTOs enviados pelos Feign clients para os micros (via gateway).
 * NAO confundir com os Form DTOs (que sao para Thymeleaf binding).
 */

// ===== Flight service =====

data class CreateFlightRequest(
    val flightNumber: String,
    val route: String,
    val origin: String,
    val destination: String,
    val dateOfOperation: LocalDateTime? = null,
    val airlineId: Long,
    val aircraftTypeId: Long,
    val scheduleDeparture: LocalDateTime,
    val scheduleArrival: LocalDateTime,
    val operationDays: Int
)

data class UpdateFlightStatusRequest(
    val status: String
)

// ===== Booking service =====

data class CreateBookingRequest(
    val passengerId: Long?,
    val flightId: Long,
    val travelClass: String,
)

data class CreateTicketRequest(
    val passengerId: Long,
    val travelClass: String
)

data class UpdateTicketRequest(
    val seat: String? = null,
    val travelClass: String? = null,
    val price: Double? = null
)

// ===== Search/filter DTOs (query params) =====

data class SearchFlightFilter(
    val origin: String? = null,
    val destination: String? = null,
    val date: LocalDate? = null
)

data class SearchBookingFilter(
    val passengerId: Long? = null,
    val flightId: Long? = null,
    val status: String? = null,
    val bookingReference: String? = null
)

data class SearchJourneyFilter(
    val state: String? = null,
    val bookingId: Long? = null,
    val flightId: Long? = null,
    val passengerId: Long? = null
)

data class SearchPassengerFilter(
    val email: String? = null,
    val documentNumber: String? = null
)

// ===== Passenger service =====

data class CreatePassengerRequest(
    val email: String? = null,
    val name: String? = null
)

data class CreateTravelDocumentRequest(
    val type: String,
    val issueCountry: String,
    val documentNumber: String
)

// ===== Auth service =====

data class UpdateAppUserRequest(
    val passengerId: Long? = null,
    val airlineId: Long? = null
)

// ===== Baggage service =====

data class CreateBaggageClaimRequest(
    val passengerId: Long,
    val bookingId: Long,
    val flightId: Long
)

data class SearchBaggageClaimFilter(
    val passengerId: Long? = null,
    val flightId: Long? = null,
    val bookingId: Long? = null,
    val receiptIssued: Boolean? = null
)

// ===== Baggage service — Lost & Found =====

data class LostAndFoundRequest(
    val baggageClaimId: Long,
    val passengerId: Long? = null,
    val description: String
)

data class UpdateLostAndFoundStatusRequest(
    val status: String
)

data class MatchLostAndFoundRequest(
    val itemId: Long
)

data class LostAndFoundForm(
    val baggageClaimId: Long? = null,
    val description: String = ""
)

data class UpdateJourneyBaggageRequest(
    val baggageClaimId: Long
)
