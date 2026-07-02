package pt.iadi.webapp.controller

import feign.FeignException
import jakarta.validation.Valid
import org.slf4j.LoggerFactory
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
//import pt.iadi.webapp.client.AirlineClient
import pt.iadi.webapp.client.FlightClient
import pt.iadi.webapp.dto.FlightForm
import pt.iadi.webapp.dto.FlightStatusForm
import pt.iadi.webapp.dto.SearchFlightFilter

@Controller
@RequestMapping("/web/flights")
class FlightWebController(
    private val flightClient: FlightClient
    //private val airlineClient: AirlineClient
) {
    /**
     * Lista/pesquisa de voos.
     *
     * Exemplos:
     *   GET /flights
     *   GET /flights?origin=OPO
     *   GET /flights?destination=LIS
     *   GET /flights?date=2026-05-06
     */
    @GetMapping
    fun listFlights(
        @ModelAttribute filter: SearchFlightFilter,
        model: ModelMap
    ): String {
        val flights = try {
            flightClient.listFlights(filter)
        } catch (ex: FeignException) {
            model["error"] = "Could not load flights"
            emptyList()
        }

        model["filter"] = filter
        model["flights"] = flights

        return "flights/list"
    }

    /**
     * Detalhe de um voo.
     *
     * Exemplo:
     *   GET /flights/1
     */
    @GetMapping("/{id}")
    fun showFlight(
        @PathVariable id: Long,
        model: ModelMap
    ): String {
        val flight = try {
            flightClient.getFlightById(id)
        } catch (ex: FeignException.NotFound) {
            model["error"] = "Flight not found"
            return "flights/detail"
        } catch (ex: FeignException) {
            model["error"] = "Could not load flight"
            return "flights/detail"
        }

        model["flight"] = flight

        return "flights/detail"
    }

    /**
     * Formulário para criar voo.
     *
     * Exemplo:
     *   GET /flights/new
     */
    @GetMapping("/new")
    fun newFlightForm(
        model: ModelMap
    ): String {
        model["flightForm"] = FlightForm()
        //addFlightFormOptions(model)

        return "flights/form"
    }

    /**
     * Submete criação de voo.
     *
     * Exemplo:
     *   POST /flights
     */
    @PostMapping
    fun createFlight(
        @Valid @ModelAttribute("flightForm") form: FlightForm,
        bindingResult: BindingResult,
        model: ModelMap
    ): String {
        if (bindingResult.hasErrors()) {
            //addFlightFormOptions(model)
            return "flights/form"
        }

        val flight = try {
            flightClient.createFlight(form.toRequest())
        } catch (ex: FeignException) {
            bindingResult.reject("flight.create.failed", "Could not create flight")
            //addFlightFormOptions(model)
            return "flights/form"
        }

        return "redirect:/web/flights/${flight.id}"
    }

    /**
     * Formulário para atualizar o estado do voo.
     *
     * Exemplo:
     *   GET /flights/1/edit
     */
    @GetMapping("/{id}/edit")
    fun editFlightStatusForm(
        @PathVariable id: Long,
        model: ModelMap
    ): String {
        val flight = try {
            flightClient.getFlightById(id)
        } catch (ex: FeignException.NotFound) {
            model["error"] = "Flight not found"
            return "flights/detail"
        } catch (ex: FeignException) {
            model["error"] = "Could not load flight"
            return "flights/detail"
        }

        model["flight"] = flight
        model["flightStatusForm"] = FlightStatusForm(status = flight.status)

        return "flights/status-form"
    }

    /**
     * Submete atualização de estado.
     *
     * Em HTML, usar method overriding:
     *
     * <input type="hidden" name="_method" value="patch">
     *
     * Exemplo:
     *   PATCH /flights/1
     */
    @PatchMapping("/{id}")
    fun updateFlightStatus(
        @PathVariable id: Long,
        @Valid @ModelAttribute("flightStatusForm") form: FlightStatusForm,
        bindingResult: BindingResult,
        model: ModelMap
    ): String {
        if (bindingResult.hasErrors()) {
            val flight = try {
                flightClient.getFlightById(id)
            } catch (ex: FeignException) {
                null
            }

            model["flight"] = flight
            return "flights/status-form"
        }

        val flight = try {
            flightClient.updateFlightStatus(id, form.toRequest())
        } catch (ex: FeignException) {
            bindingResult.reject("flight.update.failed", "Could not update flight status")

            val existingFlight = try {
                flightClient.getFlightById(id)
            } catch (inner: FeignException) {
                null
            }

            model["flight"] = existingFlight
            return "flights/status-form"
        }

        return "redirect:/web/flights/${flight.id}"
    }

    /*private fun addFlightFormOptions(model: ModelMap) {
        val airlines = try {
            airlineClient.listAirlines()
        } catch (ex: FeignException) {
            emptyList()
        }

        val aircraftTypes = try {
            airlineClient.listAircraftTypes()
        } catch (ex: FeignException) {
            emptyList()
        }

        model["airlines"] = airlines
        model["aircraftTypes"] = aircraftTypes
    }*/
}