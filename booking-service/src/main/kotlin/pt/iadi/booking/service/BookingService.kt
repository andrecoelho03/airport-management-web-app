package pt.iadi.booking.service

import feign.FeignException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import pt.iadi.booking.controller.FlightFeignClient
import pt.iadi.booking.controller.PassengerFeignClient
import pt.iadi.booking.domain.Booking
import pt.iadi.booking.domain.Journey
import pt.iadi.booking.domain.Ticket
import pt.iadi.booking.dto.BookingResponse
import pt.iadi.booking.dto.CreateBookingRequest
import pt.iadi.booking.dto.CreateTicketRequest
import pt.iadi.booking.dto.SearchBookingRequest
import pt.iadi.booking.dto.TicketResponse
import pt.iadi.booking.exception.ResourceAlreadyExistsException
import pt.iadi.booking.exception.UnauthorizedException
import pt.iadi.booking.repository.BookingRepository
import pt.iadi.booking.repository.JourneyRepository
import org.springframework.security.core.context.SecurityContextHolder
import pt.iadi.booking.controller.BaggageFeignClient
import pt.iadi.booking.dto.BaggageClaimResponse
import pt.iadi.booking.dto.CreateBaggageClaimRequest
import pt.iadi.booking.dto.UpdateTicketRequest
import pt.iadi.booking.exception.ServiceUnavailableException
import pt.iadi.booking.security.UserPrincipal

@Service
class BookingService(
    private val bookingRepository: BookingRepository,
    private val journeyRepository: JourneyRepository,
    private val passengerFeignClient: PassengerFeignClient,
    private val flightFeignClient: FlightFeignClient,
    private val baggageFeignClient: BaggageFeignClient
) {

    @Transactional
    fun createBooking(booking: CreateBookingRequest): BookingResponse {
        val reference = generateBookingReference()

        // Extract passengerId from authenticated user or request
        val authentication = SecurityContextHolder.getContext().authentication
        val principal = authentication.principal as? UserPrincipal
            ?: throw UnauthorizedException("User not authenticated")

        val passengerId = when {
            // AIRPORT_ADMIN can create bookings for any passenger (must provide passengerId)
            principal.authorities.any { it.authority == "ROLE_AIRPORT_ADMIN" } -> {
                booking.passengerId ?: throw IllegalArgumentException("AIRPORT_ADMIN must provide passengerId when creating bookings")
            }
            // PASSENGER uses their own ID from JWT token
            else -> {
                principal.passengerId ?: throw UnauthorizedException("User not authenticated")
            }
        }

        validatePassengerExists(passengerId)
        validateFlightExists(booking.flightId)

        val newBooking = Booking(
            status = "BOOKED",
            bookingReference = reference,
            passengerId = passengerId,
            flightId = booking.flightId
        )

        val savedBooking = bookingRepository.save(newBooking)

        val initialTicket = CreateTicketRequest(
            passengerId = passengerId,
            travelClass = booking.travelClass
        )

        addTicketsAndJourneys(savedBooking, listOf(initialTicket))

        return savedBooking.toBookingResponse()
    }

    
    @Transactional
    fun cancelBooking(id: Long): BookingResponse{
        val booking = bookingRepository.findById(id)
            .orElseThrow { NoSuchElementException("Booking ID $id not found") }

        if ("CANCELLED" == booking.status){
            throw IllegalArgumentException("Booking ID $id is already cancelled")
        }

        booking.status = "CANCELLED"
        val journeys = journeyRepository.findByBookingId(id)

        journeys.forEach{ journey ->
            journey.state ="CANCELLED"
        }
        journeyRepository.saveAll(journeys)
        val savedBooking = bookingRepository.save(booking)

        return savedBooking.toBookingResponse()
    }

    @Transactional
    fun addTicketsToBooking(bookingId: Long, tickets: List<CreateTicketRequest>): BookingResponse {
        if (tickets.isEmpty()) {
            throw IllegalArgumentException("At least one ticket must be provided")
        }

        val booking = bookingRepository.findById(bookingId)
            .orElseThrow { NoSuchElementException("Booking ID $bookingId not found") }

        validateTickets(tickets)

        addTicketsAndJourneys(booking, tickets)

        val savedBooking = bookingRepository.save(booking)
        return savedBooking.toBookingResponse()
    }

    fun getBookings(filter: SearchBookingRequest): List<BookingResponse> {
        val trueFilter = applyPassengerScope(filter)

        val passengerId = trueFilter.passengerId
        val flightId = trueFilter.flightId
        val status = trueFilter.status?.takeIf { it.isNotBlank() }
        val bookingReference = trueFilter.bookingReference?.takeIf { it.isNotBlank() }

        val bookings = 
            if (passengerId == null && flightId == null && status == null && bookingReference == null) {
                bookingRepository.findAll()
            } else {
                bookingRepository.searchBookings(
                    passengerId = passengerId,
                    flightId = flightId,
                    status = status,
                    bookingReference = bookingReference
                )
            }

        return bookings.map { it.toBookingResponse() }
    }

    private fun applyPassengerScope(filter: SearchBookingRequest): SearchBookingRequest {
        val authentication = SecurityContextHolder.getContext().authentication
        val principal = authentication.principal as? UserPrincipal ?: return filter

        val isStaff = principal.authorities.any {
            it.authority == "ROLE_AIRPORT_ADMIN" || it.authority == "ROLE_CHECKIN_AGENT"
        }

        // Staff sees all
        if (isStaff) return filter

        // Passenger sees his own
        return principal.passengerId?.let { filter.copy(passengerId = it) } ?: filter
    }

    private fun addTicketsAndJourneys(booking: Booking, tickets: List<CreateTicketRequest>) {
        tickets.forEach { ticketReq ->
            val price = when(ticketReq.travelClass){
                "ECONOMY" -> 50.0
                "BUSINESS" -> 100.0
                "FIRST" -> 150.0
                else -> throw IllegalArgumentException("Invalid travel class")
            }

            booking.tickets.add(
                Ticket(
                    seat = null,
                    travelClass = ticketReq.travelClass,
                    price = price,
                    passengerId = ticketReq.passengerId,
                    booking = booking
                )
            )
            journeyRepository.save(
                Journey(
                    state = "BOOKED",
                    booking = booking,
                    baggageClaimId = null,
                    flightId = booking.flightId,
                    passengerId = ticketReq.passengerId
                )
            )
        }
    }

    fun isBookingCreator(bookingId: Long): Boolean {
        val authentication = SecurityContextHolder.getContext().authentication
        val principal = authentication.principal as? UserPrincipal ?: return false
        val passengerId = principal.passengerId ?: return false

        val booking = bookingRepository.findById(bookingId).orElse(null) ?: return false
        return booking.passengerId == passengerId
    }

    fun hasAccessToBooking(bookingId: Long): Boolean {
        val authentication = SecurityContextHolder.getContext().authentication
        val principal = authentication.principal as? UserPrincipal ?: return false
        
        // Staff has access to everything
        if (principal.authorities.any { it.authority == "ROLE_AIRPORT_ADMIN" || it.authority == "ROLE_CHECKIN_AGENT" }) {
            return true
        }

        val passengerId = principal.passengerId ?: return false
        val booking = bookingRepository.findById(bookingId).orElse(null) ?: return false

        // Check if creator OR if has a ticket in this booking
        return booking.passengerId == passengerId || booking.tickets.any { it.passengerId == passengerId }
    }

    private fun validatePassengerExists(passengerId: Long) {
        try {
            passengerFeignClient.getPassengerById(passengerId)
        } catch (ex: FeignException.NotFound) {
            throw NoSuchElementException("Passenger ID $passengerId not found")
        }
    }

    private fun validateFlightExists(flightId: Long) {
        try {
            flightFeignClient.getFlightById(flightId)
        } catch (ex: FeignException.NotFound) {
            throw NoSuchElementException("Flight ID $flightId not found")
        }
    }

    private fun validateTickets(tickets: List<CreateTicketRequest>) {
        tickets.forEach { ticket ->
            validatePassengerExists(ticket.passengerId)
        }
    }

    @Transactional
    fun updateTicket(id: Long, ticketId: Long, updateTicket: UpdateTicketRequest): TicketResponse {
        val booking = bookingRepository.findById(id).orElseThrow {
            NoSuchElementException("Booking ID $id not found")
        }

        val ticket = booking.tickets.find { it.id == ticketId }
            ?: throw NoSuchElementException("Ticket ID $ticketId not found in Booking ID $id")

        updateTicket.seat?.let { newSeat ->
            if (newSeat != ticket.seat) {
                val isSeatTaken = booking.tickets.any { it.seat == newSeat }
                if (isSeatTaken) {
                    throw ResourceAlreadyExistsException("Seat $newSeat is already taken")
                }
                ticket.seat = newSeat

                val journeys = journeyRepository.findByBookingId(id)
                if (journeys.isEmpty()) {
                    throw NoSuchElementException("Journey for Booking ID $id not found")
                }

                val passengerJourney = journeys.find { it.passengerId == ticket.passengerId }
                    ?: throw NoSuchElementException("Journey for Passenger ID ${ticket.passengerId} not found in Booking ID $id")

                if (passengerJourney.baggageClaimId == null) {
                    try {
                        val baggageClaim = CreateBaggageClaimRequest(
                            passengerId = ticket.passengerId,
                            bookingId = booking.id,
                            flightId = booking.flightId
                        )
                        val baggageResponse: BaggageClaimResponse = baggageFeignClient.createBaggageClaim(baggageClaim)

                        passengerJourney.baggageClaimId = baggageResponse.id
                    } catch (ex: FeignException) {
                        throw ServiceUnavailableException("Check-in failed: Could not create baggage claim.")
                    }
                }
                passengerJourney.state = "CHECKED_IN"
                booking.status = "CHECKED_IN"

                journeyRepository.save(passengerJourney)
                bookingRepository.save(booking)
            }
        }

        updateTicket.travelClass?.let { ticket.travelClass = it }
        updateTicket.price?.let { ticket.price = it }

        return TicketResponse(
            id = ticket.id,
            seat = ticket.seat,
            travelClass = ticket.travelClass,
            price = ticket.price,
            passengerId = ticket.passengerId,
            bookingId = booking.id,
        )
    }

    fun getBookingById(id: Long): BookingResponse {
        val booking = bookingRepository.findById(id).orElseThrow {
            NoSuchElementException("Booking ID $id not found")
        }
        return booking.toBookingResponse()
    }

    private fun generateBookingReference(): String {
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        var ref: String
        do {
            ref = (1..6)
                .map { chars.random() }
                .joinToString("")
        } while (bookingRepository.findByBookingReference(ref).isPresent)
        return ref
    }
}
