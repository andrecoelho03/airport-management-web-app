package pt.iadi.auth.service

import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import pt.iadi.auth.domain.AppUser
import pt.iadi.auth.dto.AuthResponse
import pt.iadi.auth.dto.OauthLoginRequest
import pt.iadi.auth.dto.StaffLoginRequest
import pt.iadi.auth.dto.UpdateAppUserRequest
import pt.iadi.auth.exception.WrongPasswordException
import pt.iadi.auth.repository.AuthRepository
import pt.iadi.auth.security.jwt.JwtUtils

@Service
class AuthService(
    private val authRepository: AuthRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtUtils: JwtUtils
) {
    fun staffLogin(request: StaffLoginRequest): AuthResponse {
        val user = authRepository.findByUsername(request.username).orElseThrow {
            NoSuchElementException("Username ${request.username} not found")
        }

        if (!passwordEncoder.matches(request.password, user.password)) {
            throw WrongPasswordException("Invalid username or password")
        }

        val jwt = jwtUtils.generateToken(user)

        return AuthResponse(
            id = user.id,
            username = user.username,
            role = user.role,
            passengerId = user.passengerId,
            airlineId = user.airlineId,
            token = jwt
        )
    }

    fun passengerAuth(request: OauthLoginRequest): AuthResponse {
        val user = authRepository.findByOauthId(request.oauthId).orElseGet {
            val newUser = AppUser(
                username = request.username,
                password = null,
                oauthId = request.oauthId,
                role = "PASSENGER",
                passengerId = null,
                airlineId = null
            )
            authRepository.save(newUser)
        }

        val jwt = jwtUtils.generateToken(user)

        return AuthResponse(
            id = user.id,
            username = user.username,
            role = user.role,
            passengerId = user.passengerId,
            airlineId = user.airlineId,
            token = jwt
        )
    }

    fun updateAppUser(userId: Long, request: UpdateAppUserRequest) {
        val user = authRepository.findById(userId).orElseThrow {
            NoSuchElementException("User $userId not found")
        }

        request.passengerId?.let { user.passengerId = it }
        request.airlineId?.let { user.airlineId = it }

        authRepository.save(user)
    }
}