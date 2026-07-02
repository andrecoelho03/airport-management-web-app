package pt.iadi.auth.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import pt.iadi.auth.domain.AppUser
import java.util.Optional

@Repository
interface AuthRepository : JpaRepository<AppUser, Long> {

    fun findByUsername(username: String): Optional<AppUser>

    fun findByOauthId(authId: String): Optional<AppUser>
}