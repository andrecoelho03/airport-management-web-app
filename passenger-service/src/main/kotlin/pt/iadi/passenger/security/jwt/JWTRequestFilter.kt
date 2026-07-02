package pt.iadi.passenger.security.jwt

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import pt.iadi.passenger.security.UserPrincipal

@Component
class JWTRequestFilter(private val jwtUtils: JWTUtils) : OncePerRequestFilter() {

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        chain: FilterChain
    ) {
        val authHeader = request.getHeader("Authorization")
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            val token = authHeader.substring(7)
            if (jwtUtils.validateToken(token)) {
                val username = jwtUtils.getUsernameFromToken(token)
                val role = jwtUtils.getRoleFromToken(token)
                val airlineId = jwtUtils.getAirlineIdFromToken(token)
                val passengerId = jwtUtils.getPassengerIdFromToken(token)

                val authorities = listOf(SimpleGrantedAuthority("ROLE_$role"))

                val principal = UserPrincipal(
                    username = username,
                    airlineId = airlineId,
                    passengerId = passengerId,
                    authorities = authorities
                )

                val authentication = UsernamePasswordAuthenticationToken(
                    principal, null, authorities
                )
                authentication.details = WebAuthenticationDetailsSource().buildDetails(request)

                SecurityContextHolder.getContext().authentication = authentication
            }
        }

        chain.doFilter(request, response)
    }
}