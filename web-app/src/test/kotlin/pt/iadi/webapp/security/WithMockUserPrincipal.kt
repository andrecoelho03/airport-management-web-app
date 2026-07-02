package pt.iadi.webapp.security

import org.springframework.security.test.context.support.WithSecurityContext

/**
 * Anotação de teste que injeta um [UserPrincipal] real no SecurityContext,
 * contornando o JwtCookieFilter (equivalente a @WithMockUser mas com o
 * tipo de principal correcto para os controladores desta aplicação).
 *
 */
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@WithSecurityContext(factory = UserPrincipalSecurityContextFactory::class)
annotation class WithMockUserPrincipal(
    val username: String = "testuser",
    val role: String = "PASSENGER",
    /** Passa -1 para que passengerId fique null no principal. */
    val passengerId: Long = -1L,
    /** Passa -1 para que airlineId fique null no principal. */
    val airlineId: Long = -1L
)
