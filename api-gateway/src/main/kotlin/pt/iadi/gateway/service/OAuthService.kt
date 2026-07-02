package pt.iadi.gateway.service

// Old Oauth process

/*
import feign.FeignException
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import pt.iadi.gateway.controller.AuthFeignClient
import pt.iadi.gateway.controller.GithubAPIFeignClient
import pt.iadi.gateway.controller.GithubFeignClient
import pt.iadi.gateway.controller.PassengerFeignClient
import pt.iadi.gateway.dto.AuthResponse
import pt.iadi.gateway.dto.CreatePassengerRequest
import pt.iadi.gateway.dto.GithubAPIResponse
import pt.iadi.gateway.dto.OauthLoginRequest
import pt.iadi.gateway.dto.UpdateAppUserRequest

@Service
class OAuthService(
    private val githubFeignClient: GithubFeignClient,
    private val githubApiFeignClient: GithubAPIFeignClient,
    private val authFeignClient: AuthFeignClient,
    private val passengerFeignClient: PassengerFeignClient,
    @Value("\${github.client-id}") private val clientId: String,
    @Value("\${github.client-secret}") private val clientSecret: String,
) {
    fun callback(code: String): AuthResponse {
        val accessToken = getGithubAccessToken(code)
        val userInfo = getGithubUser(accessToken)

        val oAuthRequest = OauthLoginRequest(
            oauthId = userInfo.id.toString(),
            username = userInfo.login
        )
        return getOrCreatePassenger(oAuthRequest, userInfo)
    }

    private fun getGithubAccessToken(code: String): String {
        try {
            return githubFeignClient.getAccessToken("application/json", clientId, clientSecret, code).access_token
        } catch (e: FeignException) {
            throw IllegalArgumentException("Failed to get access token from GitHub")
        }
    }

    private fun getGithubUser(accessToken: String): GithubAPIResponse {
        try {
            return githubApiFeignClient.getUser("Bearer $accessToken")
        } catch (e: FeignException) {
            throw IllegalArgumentException("Failed to obtain user info from GitHub API")
        }
    }

    private fun getOrCreatePassenger(oAuthRequest: OauthLoginRequest, userInfo: GithubAPIResponse): AuthResponse {
        val authResponse = try {
            authFeignClient.passengerAuth(oAuthRequest)
        } catch (e: FeignException) {
            throw IllegalArgumentException("Failed to authenticate user with GitHub info")
        }

        if (authResponse.passengerId != null) return authResponse

        val newPassenger = try {
            passengerFeignClient.createPassenger(
                CreatePassengerRequest(email = userInfo.email ?: "", name = userInfo.name),
                "Bearer ${authResponse.token}"
            )
        } catch (e: FeignException) {
            throw IllegalArgumentException("Failed to create passenger profile")
        }

        try {
            authFeignClient.updateAppUser(authResponse.id, UpdateAppUserRequest(passengerId = newPassenger.id, airlineId = authResponse.airlineId))
        } catch (e: FeignException) {
            throw IllegalArgumentException("Failed to link passenger to user")
        }

        return try {
            authFeignClient.passengerAuth(oAuthRequest)
        } catch (e: FeignException) {
            throw IllegalArgumentException("Failed to re-authenticate after passenger creation")
        }
    }
}
*/
