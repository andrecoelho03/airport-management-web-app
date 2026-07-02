package pt.iadi.webapp.security.jwt

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import pt.iadi.webapp.security.UserPrincipal

/**
 * Em cada request, le o cookie "AUTH_TOKEN" (JWT emitido pelo gateway),
 * valida-o e desixa no SecurityContext com um UserPrincipal.
 *
 * Sem cookie ou cookie invalido: nao autentica (o request continua, mas
 * sera bloqueado pelo SecurityFilterChain se a rota exigir auth).
 *
 * Quando um utilizador faz login, o servidor gera um JWT, esse token e guardar o JWT numa cookie HttpOnly.
 * Porque uma cookie HttpOnly não pode ser lida por JavaScript no browser.
 * quando e preciso chamar outro serviço através do Gateway usando Feign, não manda o cookie, transforma o JWT num header
 */
@Component
class JwtCookieFilter(private val jwtUtils: JWTUtils) : OncePerRequestFilter() {

    companion object {
        const val COOKIE_NAME = "AUTH_TOKEN"
    }

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        chain: FilterChain
    ) {
        val token = extractTokenFromCookie(request)

        if (token != null && jwtUtils.validateToken(token)) {
            val username = jwtUtils.getUsernameFromToken(token)
            val roles = jwtUtils.getRolesFromToken(token)
            val airlineId = jwtUtils.getAirlineIdFromToken(token)
            val passengerId = jwtUtils.getPassengerIdFromToken(token)

            val authorities = roles.map { SimpleGrantedAuthority("ROLE_$it") }

            val principal = UserPrincipal(
                username = username,
                airlineId = airlineId,
                passengerId = passengerId,
                authorities = authorities
            )

            // O 2.o argumento e o "credentials" — guardamos o JWT cru
            // para que o FeignConfig consiga re-enviar para o gateway.
            val authentication = UsernamePasswordAuthenticationToken(principal, token, authorities)
            authentication.details = WebAuthenticationDetailsSource().buildDetails(request)

            SecurityContextHolder.getContext().authentication = authentication
        }

        chain.doFilter(request, response)
    }

    private fun extractTokenFromCookie(request: HttpServletRequest): String? =
        request.cookies?.firstOrNull { it.name == COOKIE_NAME }?.value
}
