package pt.iadi.webapp.advice

import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.ControllerAdvice
import org.springframework.web.bind.annotation.ModelAttribute
import pt.iadi.webapp.security.UserPrincipal

@ControllerAdvice
class GlobalControllerAdvice {
    /**
     * Injects authenticated user on all views.
     *
     * Use on thymeleaf:
     *
     *   ${currentUser}
     *   ${currentUser.username}
     *   ${currentUser.passengerId}
     *   ${currentUser.airlineId}
     */
    @ModelAttribute("currentUser")
    fun currentUser(authentication: Authentication?): UserPrincipal? {
        return authentication?.principal as? UserPrincipal
    }

    /**
     * Injects user roles on all views.
     *
     * Thymeleaf example:
     *
     *   th:if="${#lists.contains(currentRoles, 'ROLE_PASSENGER')}"
     */
    @ModelAttribute("currentRoles")
    fun currentRoles(authentication: Authentication?): List<String> {
        return authentication
            ?.authorities
            ?.map { it.authority }
            ?: emptyList()
    }
}