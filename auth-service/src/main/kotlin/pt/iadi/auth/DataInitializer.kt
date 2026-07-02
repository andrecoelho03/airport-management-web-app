package pt.iadi.auth

import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.Profile
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component
import pt.iadi.auth.domain.AppUser
import pt.iadi.auth.repository.AuthRepository

@Component
@Profile("!test")
class DataInitializer(
    private val authRepository: AuthRepository,
    private val passwordEncoder: PasswordEncoder
) : ApplicationRunner {

    override fun run(args: ApplicationArguments) {
        val users = listOf(
            // Airport Admins
            AppUser(
                username = "admin1",
                password = passwordEncoder.encode("admin123"),
                oauthId = null,
                role = "AIRPORT_ADMIN",
                passengerId = null,
                airlineId = null
            ),
            AppUser(
                username = "admin2",
                password = passwordEncoder.encode("admin123"),
                oauthId = null,
                role = "AIRPORT_ADMIN",
                passengerId = null,
                airlineId = null
            ),
            // Check-in Agents
            AppUser(
                username = "checkin1",
                password = passwordEncoder.encode("checkin123"),
                oauthId = null,
                role = "CHECKIN_AGENT",
                passengerId = null,
                airlineId = null
            ),
            AppUser(
                username = "checkin2",
                password = passwordEncoder.encode("checkin123"),
                oauthId = null,
                role = "CHECKIN_AGENT",
                passengerId = null,
                airlineId = null
            ),
            // Airline Representatives
            AppUser(
                username = "airline1",
                password = passwordEncoder.encode("airline123"),
                oauthId = null,
                role = "AIRLINE_REP",
                passengerId = null,
                airlineId = 1L  // TAP Air Portugal
            ),
            AppUser(
                username = "airline2",
                password = passwordEncoder.encode("airline123"),
                oauthId = null,
                role = "AIRLINE_REP",
                passengerId = null,
                airlineId = 2L  // Ryanair
            ),
            // Baggage Handlers
            AppUser(
                username = "baggage1",
                password = passwordEncoder.encode("baggage123"),
                oauthId = null,
                role = "BAGGAGE_HANDLER",
                passengerId = null,
                airlineId = null
            ),
            AppUser(
                username = "baggage2",
                password = passwordEncoder.encode("baggage123"),
                oauthId = null,
                role = "BAGGAGE_HANDLER",
                passengerId = null,
                airlineId = null
            ),
        )

        users.forEach { user ->
            if (authRepository.findByUsername(user.username).isEmpty) {
                authRepository.save(user)
                println("[DataInitializer] Created user: ${user.username} (${user.role})")
            }
        }
    }
}
