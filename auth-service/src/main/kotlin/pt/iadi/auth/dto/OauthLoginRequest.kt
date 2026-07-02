package pt.iadi.auth.dto

data class OauthLoginRequest(
    val oauthId: String,
    val username: String
)
