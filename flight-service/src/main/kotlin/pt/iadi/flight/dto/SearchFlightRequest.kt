package pt.iadi.flight.dto

import org.springframework.format.annotation.DateTimeFormat
import java.time.LocalDate

data class SearchFlightRequest(
    val origin: String? = null,
    val destination: String? = null,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    val date: LocalDate? = null
)