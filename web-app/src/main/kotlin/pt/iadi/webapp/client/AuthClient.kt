package pt.iadi.webapp.client

import org.springframework.cloud.openfeign.FeignClient
import org.springframework.web.bind.annotation.*
import pt.iadi.webapp.dto.GithubLoginRequest
import pt.iadi.webapp.dto.LoginResponse
import pt.iadi.webapp.dto.StaffLoginRequest
import pt.iadi.webapp.dto.UpdateAppUserRequest

@FeignClient(
    name = "auth-client",
    url = "\${api.gateway.url}",
    configuration = [FeignConfig::class]
)
interface AuthClient {

    @PostMapping("/api/auth/login")
    fun loginStaff(@RequestBody body: StaffLoginRequest): LoginResponse

    @PostMapping("/api/auth/login/oauth2")
    fun loginGithub(@RequestBody body: GithubLoginRequest): LoginResponse

    @PatchMapping("/api/auth/users/{id}")
    fun updateAppUser(
        @PathVariable id: Long,
        @RequestBody body: UpdateAppUserRequest
    )
}