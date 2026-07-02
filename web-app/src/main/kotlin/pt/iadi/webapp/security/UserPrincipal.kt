package pt.iadi.webapp.security

import org.springframework.security.core.GrantedAuthority
import java.security.Principal

/**
 * Representa o utilizador autenticado dentro da web-app.
 * Quem e o utilizador atual e que permissoes tem.
 * E construido pelo JwtCookieFilter a partir das claims do JWT.
 */
data class UserPrincipal(
    val username: String,
    val airlineId: Long? = null,
    val passengerId: Long? = null,
    val authorities: Collection<GrantedAuthority>
) : Principal {
    override fun getName(): String = username
}
