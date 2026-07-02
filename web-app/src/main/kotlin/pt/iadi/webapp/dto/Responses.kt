package pt.iadi.webapp.dto

import java.time.LocalDateTime

/**
 * DTOs de resposta espelhados dos micros (acedidos via api-gateway).
 * Sao desserializados pelos Feign clients.
 */

// ===== Airline service =====

data class AirlineResponse(
    val id: Long,
    val name: String,
    val iataCode: String
)

data class AircraftTypeResponse(
    val id: Long,
    val model: String,
    val airlineId: Long
)

// ===== Flight service =====

// ===== Flight service =====

data class FlightResponse(
    val id: Long,
    val flightNumber: String,
    val route: String,
    val origin: String,
    val destination: String,
    val status: String,
    val dateOfOperation: LocalDateTime,
    val airlineId: Long,
    val aircraftTypeId: Long,
    val scheduleDeparture: LocalDateTime,   
    val scheduleArrival: LocalDateTime,     
    val operationDays: Int                  
)

// ===== Booking service =====

data class BookingResponse(
    val id: Long,
    val status: String,
    val bookingReference: String,
    val passengerId: Long,
    val flightId: Long,
    val tickets: List<TicketResponse> = emptyList()
)

data class TicketResponse(
    val id: Long,
    val seat: String?,
    val travelClass: String,
    val price: Double,
    val passengerId: Long,
    val bookingId: Long
)

data class JourneyResponse(
    val id: Long,
    val state: String,
    val bookingId: Long,
    val flightId: Long,
    val passengerId: Long,
    val baggageClaimId: Long?
)

// ===== Passenger service =====

data class PassengerResponse(
    val id: Long,
    val email: String? = null,
    val name: String? = null,
    val travelDocuments: List<TravelDocumentResponse> = emptyList()
)

data class TravelDocumentResponse(
    val id: Long,
    val type: String,
    val issueCountry: String,
    val documentNumber: String
)


data class BaggageClaimResponse(
    val id: Long,
    val receiptIssued: Boolean,
    val passengerId: Long,
    val bookingId: Long,
    val flightId: Long
)

data class UpdateJourneyRequest(
    val state: String
)

// ===== Baggage service — Items =====

data class ItemResponse(
    val id: Long,
    val tagNumber: Int,
    val baggageClaimId: Long
)

// ===== Baggage service — Lost & Found =====

data class LostAndFoundResponse(
    val id: Long,
    val description: String,
    val status: String,
    val baggageClaimId: Long,
    val passengerId: Long,
    val itemId: Long?
)