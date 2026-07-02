package pt.iadi.webapp.controller

import org.springframework.security.core.Authentication
import org.springframework.stereotype.Controller
import org.springframework.ui.ModelMap
import org.springframework.web.bind.annotation.GetMapping
import pt.iadi.webapp.security.UserPrincipal

@Controller
class HomeController {

    /**
     * Página inicial da web-app.
     *
     * Mostra uma landing page SSR com links principais para:
     * - passageiros/frontoffice
     * - staff/backoffice
     *
     * Exemplo:
     *   GET /        (raiz)
     *   GET /web     (entrada do SSR, requisito da Parte 3)
     */
    @GetMapping("/", "/web", "/web/")
    fun home(
        authentication: Authentication?,
        model: ModelMap
    ): String {
        val principal = authentication?.principal as? UserPrincipal

        model["username"] = principal?.username
        model["passengerId"] = principal?.passengerId
        model["airlineId"] = principal?.airlineId
        model["authorities"] = principal?.authorities?.map { it.authority } ?: emptyList<String>()

        return "index"
    }
}