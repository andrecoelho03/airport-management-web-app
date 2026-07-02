package pt.iadi.auth.dto

data class UpdateAppUserRequest(
    val passengerId: Long? = null,
    val airlineId: Long? = null
)
