package pt.iadi.webapp.controller

import feign.FeignException
import org.springframework.stereotype.Controller
import org.springframework.ui.ModelMap
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import pt.iadi.webapp.client.PassengerClient
import pt.iadi.webapp.dto.SearchPassengerFilter

@Controller
@RequestMapping("/web/passengers")
class PassengerWebController(
    private val passengerClient: PassengerClient
) {

    /**
     * Página de pesquisa/listagem de passageiros.
     *
     * Usada principalmente por CHECKIN_AGENT e AIRPORT_ADMIN.
     *
     * Exemplos:
     *   GET /passengers
     *   GET /passengers?email=ana@email.com
     *   GET /passengers?documentNumber=ABC123
     */
    @GetMapping
    fun listPassengers(
        @ModelAttribute filter: SearchPassengerFilter,
        model: ModelMap
    ): String {
        val passengers = try {
            passengerClient.searchPassengers(filter)
        } catch (ex: FeignException) {
            model["error"] = "Could not load passengers"
            emptyList()
        }

        model["filter"] = filter
        model["passengers"] = passengers

        return "passengers/list"
    }

    /**
     * Página de detalhe de um passageiro.
     *
     * Exemplos: GET /passengers/1
     */
    @GetMapping("/{id}")
    fun showPassenger(
        @PathVariable id: Long,
        model: ModelMap
    ): String {
        val passenger = try {
            passengerClient.getPassengerById(id)
        } catch (ex: FeignException.NotFound) {
            model["error"] = "Passenger not found"
            return "passengers/detail"
        } catch (ex: FeignException) {
            model["error"] = "Could not load passenger"
            return "passengers/detail"
        }

        model["passenger"] = passenger

        return "passengers/detail"
    }
}