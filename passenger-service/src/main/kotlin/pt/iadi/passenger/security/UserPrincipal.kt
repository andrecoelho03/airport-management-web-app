package pt.iadi.passenger.security

import org.springframework.security.core.GrantedAuthority
import java.security.Principal

data class UserPrincipal(
    val username: String,
    val airlineId: Long? = null,
    val passengerId: Long? = null,
    val authorities: Collection<GrantedAuthority>
): Principal {
    override fun getName(): String = username
}