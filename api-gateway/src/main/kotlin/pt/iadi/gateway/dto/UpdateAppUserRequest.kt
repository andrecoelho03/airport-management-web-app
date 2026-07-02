package pt.iadi.gateway.dto

data class UpdateAppUserRequest(
    val passengerId: Long? = null,
    val airlineId: Long? = null
)
