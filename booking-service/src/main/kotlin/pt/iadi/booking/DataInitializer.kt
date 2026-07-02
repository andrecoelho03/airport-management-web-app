package pt.iadi.booking

import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Component
import pt.iadi.booking.domain.Booking
import pt.iadi.booking.domain.Journey
import pt.iadi.booking.domain.Ticket
import pt.iadi.booking.repository.BookingRepository
import pt.iadi.booking.repository.JourneyRepository

@Component
@Profile("!test")
class DataInitializer(
    private val bookingRepository: BookingRepository,
    private val journeyRepository: JourneyRepository
) : ApplicationRunner {

    override fun run(args: ApplicationArguments) {
        if (bookingRepository.count() > 0) return

        // Booking 1: passengerId=1 (ana.silva) on flightId=1 (TP101 LIS->LHR), already checked in
        val booking1 = Booking(
            status = "CONFIRMED",
            bookingReference = "BREF001",
            passengerId = 1L,
            flightId = 1L
        )
        booking1.tickets.add(
            Ticket(
                seat = "12A",
                travelClass = "ECONOMY",
                price = 149.99,
                passengerId = 1L,
                booking = booking1
            )
        )
        val saved1 = bookingRepository.save(booking1)
        journeyRepository.save(
            Journey(state = "CHECKED_IN", booking = saved1, flightId = 1L, passengerId = 1L, baggageClaimId = 1L)
        )

        // Booking 2: passengerId=2 (joao.costa) on flightId=2 (FR202 OPO->BCN), group of 2
        val booking2 = Booking(
            status = "CONFIRMED",
            bookingReference = "BREF002",
            passengerId = 2L,
            flightId = 2L
        )
        booking2.tickets.add(
            Ticket(seat = null, travelClass = "ECONOMY", price = 89.99, passengerId = 2L, booking = booking2)
        )
        booking2.tickets.add(
            Ticket(seat = null, travelClass = "ECONOMY", price = 89.99, passengerId = 3L, booking = booking2)
        )
        val saved2 = bookingRepository.save(booking2)
        journeyRepository.save(
            Journey(state = "BOOKED", booking = saved2, flightId = 2L, passengerId = 2L, baggageClaimId = 2L)
        )
        journeyRepository.save(
            Journey(state = "BOOKED", booking = saved2, flightId = 2L, passengerId = 3L, baggageClaimId = 2L)
        )

        // Booking 3: passengerId=3 (maria.santos) on flightId=3 (U2303 LIS->CDG)
        val booking3 = Booking(
            status = "CONFIRMED",
            bookingReference = "BREF003",
            passengerId = 3L,
            flightId = 3L
        )
        booking3.tickets.add(
            Ticket(seat = null, travelClass = "BUSINESS", price = 299.99, passengerId = 3L, booking = booking3)
        )
        val saved3 = bookingRepository.save(booking3)
        journeyRepository.save(
            Journey(state = "BOOKED", booking = saved3, flightId = 3L, passengerId = 3L, baggageClaimId = 3L)
        )

        // Booking 4: passengerId=4  on flightId=4 (TP205 LIS->MAD)
        val booking4 = Booking(
            status = "CONFIRMED",
            bookingReference = "BREF004",
            passengerId = 4L,
            flightId = 4L
        )
        booking4.tickets.add(
            Ticket(seat = "14C", travelClass = "ECONOMY", price = 119.99, passengerId = 4L, booking = booking4)
        )
        val saved4 = bookingRepository.save(booking4)
        journeyRepository.save(
            Journey(state = "BOOKED", booking = saved4, flightId = 4L, passengerId = 4L, baggageClaimId = 4L)
        )

        // Booking 5: passengerId=4 on flightId=5 (TP410 LIS->JFK)
        val booking5 = Booking(
            status = "CONFIRMED",
            bookingReference = "BREF005",
            passengerId = 4L,
            flightId = 5L
        )
        booking5.tickets.add(
            Ticket(seat = "22F", travelClass = "BUSINESS", price = 899.99, passengerId = 4L, booking = booking5)
        )
        val saved5 = bookingRepository.save(booking5)
        journeyRepository.save(
            Journey(state = "CHECKED_IN", booking = saved5, flightId = 5L, passengerId = 4L, baggageClaimId = 5L)
        )

        println("[DataInitializer] Seeded ${bookingRepository.count()} bookings with tickets and journeys")
    }
}
