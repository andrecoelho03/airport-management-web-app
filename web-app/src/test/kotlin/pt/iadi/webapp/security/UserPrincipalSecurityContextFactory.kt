package pt.iadi.webapp.security

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContext
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.test.context.support.WithSecurityContextFactory

/**
 * Constrói um SecurityContext com um [UserPrincipal] real
 * a partir da anotação [WithMockUserPrincipal].
 *
 * Ao contrário de @WithMockUser (que cria um UserDetails genérico),
 * este factory cria o tipo exacto que os controladores esperam
 * (authentication.principal as? UserPrincipal).
 */
class UserPrincipalSecurityContextFactory : WithSecurityContextFactory<WithMockUserPrincipal> {

    override fun createSecurityContext(annotation: WithMockUserPrincipal): SecurityContext {
        val authority = SimpleGrantedAuthority("ROLE_${annotation.role}")

        val principal = UserPrincipal(
            username    = annotation.username,
            authorities = listOf(authority),
            passengerId = if (annotation.passengerId >= 0) annotation.passengerId else null,
            airlineId   = if (annotation.airlineId   >= 0) annotation.airlineId   else null
        )

        val auth = UsernamePasswordAuthenticationToken(principal, null, listOf(authority))

        val context = SecurityContextHolder.createEmptyContext()
        context.authentication = auth
        return context
    }
}
