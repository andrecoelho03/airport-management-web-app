package pt.iadi.passenger.service

import org.springframework.stereotype.Service
import pt.iadi.passenger.domain.Passenger
import pt.iadi.passenger.domain.TravelDocument
import pt.iadi.passenger.dto.CreatePassengerRequest
import pt.iadi.passenger.dto.CreateTravelDocumentRequest
import pt.iadi.passenger.dto.PassengerResponse
import pt.iadi.passenger.dto.SearchPassengerRequest
import pt.iadi.passenger.dto.TravelDocumentResponse
import pt.iadi.passenger.repository.PassengerRepository
import pt.iadi.passenger.repository.TravelDocumentRepository

@Service
class PassengerService(
    private val passengerRepository: PassengerRepository,
    private val travelDocumentRepository: TravelDocumentRepository
) {

    fun getPassengerById(id: Long): PassengerResponse {
        val passenger = passengerRepository.findById(id).orElseThrow {
            NoSuchElementException("Passenger ID $id not found")
        }
        return passenger.toResponse()
    }

    fun searchPassengers(filter: SearchPassengerRequest): List<PassengerResponse> {
        val email = filter.email?.takeIf { it.isNotBlank() }
        val documentNumber = filter.documentNumber?.takeIf { it.isNotBlank() }

        val passengers = if (email == null && documentNumber == null) {
            passengerRepository.findAll()
        } else {
            passengerRepository.searchPassengers(
                email = email,
                documentNumber = documentNumber
            )
        }
        return passengers.map { it.toResponse() }
    }

    fun createPassenger(request: CreatePassengerRequest): PassengerResponse {
        val existing = request.email?.let { passengerRepository.findByEmail(it) }
        if (existing != null && existing.isPresent) {
            val p = existing.get()
            if (request.name != null && p.name == null) {
                p.name = request.name
                passengerRepository.save(p)
            }
            return p.toResponse()
        }
        val passenger = Passenger(email = request.email, name = request.name)
        return passengerRepository.save(passenger).toResponse()
    }

    fun addTravelDocument(passengerId: Long, request: CreateTravelDocumentRequest): TravelDocumentResponse {
        val passenger = passengerRepository.findById(passengerId).orElseThrow {
            NoSuchElementException("Passenger ID $passengerId not found")
        }
        val doc = TravelDocument(
            type = request.type,
            issueCountry = request.issueCountry,
            documentNumber = request.documentNumber,
            passenger = passenger
        )
        val savedDoc = travelDocumentRepository.save(doc)
        return TravelDocumentResponse(
            id = savedDoc.id,
            type = savedDoc.type,
            issueCountry = savedDoc.issueCountry,
            documentNumber = savedDoc.documentNumber
        )
    }
}