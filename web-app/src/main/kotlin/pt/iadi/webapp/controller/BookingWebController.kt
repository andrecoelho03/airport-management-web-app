package pt.iadi.webapp.controller

import feign.FeignException
import jakarta.validation.Valid
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Controller
import org.springframework.ui.ModelMap
import org.springframework.validation.BindingResult
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.servlet.mvc.support.RedirectAttributes
import pt.iadi.webapp.client.BookingClient
import pt.iadi.webapp.dto.AddTicketsForm
import pt.iadi.webapp.dto.BookingForm
import pt.iadi.webapp.dto.CheckinForm
import pt.iadi.webapp.dto.CreateTicketRequest
import pt.iadi.webapp.dto.SearchBookingFilter
import pt.iadi.webapp.dto.TicketFormItem
import pt.iadi.webapp.security.UserPrincipal

@Controller
@RequestMapping("/web/bookings")
class BookingWebController(
    private val bookingClient: BookingClient
) {

    /**
     * Lista/pesquisa de bookings.
     *
     * MBAC: PASSENGER só vê as suas próprias bookings ,o filtro passengerId é
     * forçado a partir do JWT, ignorando qualquer valor vindo da query string.
     * CHECKIN_AGENT e AIRPORT_ADMIN podem ver tudo.
     */
    @GetMapping
    fun listBookings(
        @ModelAttribute filter: SearchBookingFilter,
        model: ModelMap,
        authentication: Authentication
    ): String {
        val principal = authentication.principal as? UserPrincipal
        val isStaff = authentication.authorities.any {
            it.authority == "ROLE_AIRPORT_ADMIN" || it.authority == "ROLE_CHECKIN_AGENT"
        }

        // MBAC: para PASSENGER, força o passengerId do JWT no filtro
        val effectiveFilter = if (!isStaff && principal?.passengerId != null) {
            filter.copy(passengerId = principal.passengerId)
        } else {
            filter
        }

        val bookings = try {
            bookingClient.listBookings(effectiveFilter)
        } catch (ex: FeignException) {
            model["error"] = "Could not load bookings"
            emptyList()
        }

        model["filter"] = effectiveFilter
        model["bookings"] = bookings

        return "bookings/list"
    }

    /**
     * Detalhe de uma booking.
     *
     * MBAC: PASSENGER só pode ver bookings onde é o passageiro principal
     * ou onde tem um ticket associado.
     */
    @GetMapping("/{id}")
    fun showBooking(
        @PathVariable id: Long,
        model: ModelMap,
        authentication: Authentication
    ): String {
        val booking = try {
            bookingClient.getBooking(id)
        } catch (ex: FeignException.NotFound) {
            model["error"] = "Booking not found"
            return "bookings/detail"
        } catch (ex: FeignException) {
            model["error"] = "Could not load booking"
            return "bookings/detail"
        }

        val principal = authentication.principal as? UserPrincipal
        val isStaff = authentication.authorities.any {
            it.authority == "ROLE_AIRPORT_ADMIN" || it.authority == "ROLE_CHECKIN_AGENT"
        }

        // MBAC: PASSENGER só acede se for o dono ou tiver um ticket na booking
        if (!isStaff && principal?.passengerId != null) {
            val isOwner = booking.passengerId == principal.passengerId
            val hasTicket = booking.tickets.any { it.passengerId == principal.passengerId }
            if (!isOwner && !hasTicket) {
                model["error"] = "You do not have access to this booking"
                return "error/403"
            }
        }

        model["booking"] = booking
        model["currentRoles"] = authentication.authorities.map { it.authority }

        return "bookings/detail"
    }

    /**
     * Formulário para criar booking.
     *
     * Pré-preenche o passengerId a partir do JWT para o PASSENGER
     * não ter de o introduzir manualmente.
     */
    @GetMapping("/new")
    fun newBookingForm(
        model: ModelMap,
        authentication: Authentication
    ): String {
        val principal = authentication.principal as? UserPrincipal

        // Pré-preenche passengerId do JWT
        model["bookingForm"] = BookingForm(
            passengerId = principal?.passengerId,
        )
        return "bookings/form"
    }

    /**
     * Submete criação de booking.
     *
     * MBAC: o passengerId é sempre retirado do JWT, nunca do form.
     * Evita que um passageiro crie reservas em nome de outro.
     */
    @PostMapping
    fun createBooking(
        @Valid @ModelAttribute("bookingForm") form: BookingForm,
        bindingResult: BindingResult,
        model: ModelMap,
        authentication: Authentication
    ): String {
        if (bindingResult.hasErrors()) {
            return "bookings/form"
        }

        val principal = authentication.principal as? UserPrincipal
        val isAdmin = authentication.authorities.any { it.authority == "ROLE_AIRPORT_ADMIN" }

        // MBAC: PASSENGER não pode escolher o passengerId ,é forçado pelo JWT
        val effectivePassengerId = if (!isAdmin && principal?.passengerId != null) {
            principal.passengerId
        } else {
            form.passengerId
        }

        if (effectivePassengerId == null) {
            bindingResult.rejectValue("passengerId", "passenger.required", "Passenger ID is required")
            return "bookings/form"
        }

        val booking = try {
            // Garante que o ID do passageiro está no form e nos tickets se for o principal
            form.passengerId = effectivePassengerId
            bookingClient.createBooking(form.toRequest())
        } catch (ex: FeignException) {
            bindingResult.reject("booking.create.failed", "Could not create booking")
            return "bookings/form"
        }

        return "redirect:/web/bookings/${booking.id}"
    }

    /**
     * Formulário para adicionar tickets a uma booking.
     */
    @GetMapping("/{id}/tickets/new")
    fun newTicketsForm(
        @PathVariable id: Long,
        model: ModelMap
    ): String {
        val booking = try {
            bookingClient.getBooking(id)
        } catch (ex: FeignException.NotFound) {
            model["error"] = "Booking not found"
            return "bookings/detail"
        } catch (ex: FeignException) {
            model["error"] = "Could not load booking"
            return "bookings/detail"
        }

        model["booking"] = booking
        model["addTicketsForm"] = AddTicketsForm(
            tickets = mutableListOf(TicketFormItem(passengerId = booking.passengerId))
        )

        return "bookings/ticket-form"
    }

    /**
     * Submete criação de ticket associado a uma booking.
     */
    @PostMapping("/{id}/tickets")
    fun addTicketsToBooking(
        @PathVariable id: Long,
        @Valid @ModelAttribute("addTicketsForm") form: AddTicketsForm,
        bindingResult: BindingResult,
        model: ModelMap
    ): String {
        if (bindingResult.hasErrors()) {
            val booking = try { bookingClient.getBooking(id) } catch (ex: FeignException) { null }
            model["booking"] = booking
            return "bookings/ticket-form"
        }

        val updatedBooking = try {
            bookingClient.addTicketsToBooking(
                id,
                form.tickets.map { it.toRequest() }
            )
        } catch (ex: FeignException) {
            bindingResult.reject("ticket.create.failed", "Could not add tickets")
            val booking = try { bookingClient.getBooking(id) } catch (inner: FeignException) { null }
            model["booking"] = booking
            return "bookings/ticket-form"
        }

        return "redirect:/web/bookings/${updatedBooking.id}"
    }

    /**
     * Cancela uma booking.
     *
     * MBAC: PASSENGER só pode cancelar as suas próprias bookings.
     */
    @PostMapping("/{id}/cancel")
    fun cancelBooking(
        @PathVariable id: Long,
        model: ModelMap,
        authentication: Authentication
    ): String {
        val principal = authentication.principal as? UserPrincipal
        val isAdmin = authentication.authorities.any { it.authority == "ROLE_AIRPORT_ADMIN" }

        // MBAC: verificar posse antes de cancelar
        if (!isAdmin && principal?.passengerId != null) {
            val booking = try {
                bookingClient.getBooking(id)
            } catch (ex: FeignException.NotFound) {
                model["error"] = "Booking not found"
                return "bookings/detail"
            } catch (ex: FeignException) {
                model["error"] = "Could not load booking"
                return "bookings/detail"
            }

            if (booking.passengerId != principal.passengerId) {
                model["error"] = "You can only cancel your own bookings"
                model["booking"] = booking
                return "error/403"
            }
        }

        return try {
            val booking = bookingClient.cancelBooking(id)
            "redirect:/web/bookings/${booking.id}"
        } catch (ex: FeignException) {
            model["error"] = "Could not cancel booking"
            "bookings/detail"
        }
    }

    /**
     * Formulário de check-in / atualização de ticket.
     */
    @GetMapping("/{id}/tickets/{ticketId}/edit")
    fun editTicketForm(
        @PathVariable id: Long,
        @PathVariable ticketId: Long,
        model: ModelMap
    ): String {
        val booking = try {
            bookingClient.getBooking(id)
        } catch (ex: FeignException.NotFound) {
            model["error"] = "Booking not found"
            return "bookings/detail"
        } catch (ex: FeignException) {
            model["error"] = "Could not load booking"
            return "bookings/detail"
        }

        val ticket = booking.tickets.firstOrNull { it.id == ticketId }

        if (ticket == null) {
            model["error"] = "Ticket not found"
            model["booking"] = booking
            return "bookings/detail"
        }

        model["booking"] = booking
        model["ticket"] = ticket
        model["checkinForm"] = CheckinForm(
            seat = ticket.seat,
            travelClass = ticket.travelClass
        )

        return "bookings/checkin-form"
    }

    /**
     * Submete check-in / atualização de ticket.
     */
    @PatchMapping("/{id}/tickets/{ticketId}")
    fun updateTicket(
        @PathVariable id: Long,
        @PathVariable ticketId: Long,
        @Valid @ModelAttribute("checkinForm") form: CheckinForm,
        bindingResult: BindingResult,
        model: ModelMap
    ): String {
        if (bindingResult.hasErrors()) {
            val booking = try { bookingClient.getBooking(id) } catch (ex: FeignException) { null }
            model["booking"] = booking
            model["ticketId"] = ticketId
            return "bookings/checkin-form"
        }

        return try {
            bookingClient.updateTicket(id, ticketId, form.toRequest())
            "redirect:/web/bookings/$id"
        } catch (ex: FeignException) {
            bindingResult.reject("ticket.update.failed", "Could not update ticket")
            val booking = try { bookingClient.getBooking(id) } catch (inner: FeignException) { null }
            model["booking"] = booking
            model["ticketId"] = ticketId
            "bookings/checkin-form"
        }
    }

}