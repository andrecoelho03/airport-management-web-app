package pt.iadi.gateway.controller

// Old Oauth process

/*
import org.springframework.cloud.openfeign.FeignClient
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestParam
import pt.iadi.gateway.dto.GithubResponse

@FeignClient(
    name = "github-exchange",
    url = "https://github.com"
)
interface GithubFeignClient {
    // https://docs.github.com/en/apps/oauth-apps/building-oauth-apps/authorizing-oauth-apps
    @PostMapping("/login/oauth/access_token")
    fun getAccessToken(
        @RequestHeader("Accept") accept: String = "application/json",
        @RequestParam("client_id") clientId: String,
        @RequestParam("client_secret") clientSecret: String,
        @RequestParam("code") code: String
    ): GithubResponse
}
*/
