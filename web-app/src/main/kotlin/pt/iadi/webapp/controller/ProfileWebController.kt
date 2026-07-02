package pt.iadi.webapp.controller

import feign.FeignException
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Controller
import org.springframework.ui.ModelMap
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import pt.iadi.webapp.client.PassengerClient
import pt.iadi.webapp.dto.CreateTravelDocumentRequest
import pt.iadi.webapp.security.UserPrincipal

@Controller
@RequestMapping("/web/profile")
class ProfileWebController(
    private val passengerClient: PassengerClient
) {

    /**
     * Página de perfil do passageiro autenticado.
     * Mostra os seus dados e documentos de viagem.
     *
     * GET /profile
     */
    @GetMapping
    @PreAuthorize("hasRole('PASSENGER')")
    fun showProfile(authentication: Authentication, model: ModelMap): String {
        val user = authentication.principal as UserPrincipal
        val passengerId = user.passengerId
            ?: run {
                model["error"] = "No passenger profile linked to your account."
                return "profile/detail"
            }

        val passenger = try {
            passengerClient.getPassengerById(passengerId)
        } catch (ex: FeignException.NotFound) {
            model["error"] = "Passenger profile not found."
            return "profile/detail"
        } catch (ex: FeignException) {
            model["error"] = "Could not load your profile. Please try again later."
            return "profile/detail"
        }

        model["passenger"] = passenger
        return "profile/detail"
    }

    /**
     * Formulário para adicionar um documento de viagem.
     *
     * GET /profile/travel-documents/new
     */
    @GetMapping("/travel-documents/new")
    @PreAuthorize("hasRole('PASSENGER')")
    fun newTravelDocumentForm(authentication: Authentication, model: ModelMap): String {
        val user = authentication.principal as UserPrincipal
        if (user.passengerId == null) {
            model["error"] = "No passenger profile linked to your account."
            return "profile/detail"
        }
        return "profile/travel-document-form"
    }

    /**
     * Submissão do formulário de documento de viagem.
     *
     * POST /profile/travel-documents
     */
    @PostMapping("/travel-documents")
    @PreAuthorize("hasRole('PASSENGER')")
    fun addTravelDocument(
        authentication: Authentication,
        @RequestParam type: String,
        @RequestParam issueCountry: String,
        @RequestParam documentNumber: String,
        model: ModelMap
    ): String {
        val user = authentication.principal as UserPrincipal
        val passengerId = user.passengerId
            ?: run {
                model["error"] = "No passenger profile linked to your account."
                return "profile/detail"
            }

        return try {
            passengerClient.addTravelDocument(
                passengerId,
                CreateTravelDocumentRequest(
                    type = type.uppercase(),
                    issueCountry = issueCountry.uppercase(),
                    documentNumber = documentNumber.uppercase()
                )
            )
            "redirect:/web/profile?success=Document+added+successfully"
        } catch (ex: FeignException) {
            model["error"] = "Could not add travel document: ${ex.message}"
            "profile/travel-document-form"
        }
    }
}
