package pt.iadi.webapp.controller

import feign.FeignException
import feign.Request
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.eq
import org.mockito.BDDMockito.given
import org.mockito.Mockito.verify
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*
import pt.iadi.webapp.client.*
import pt.iadi.webapp.dto.*
import pt.iadi.webapp.security.WithMockUserPrincipal

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LostAndFoundWebControllerTest {

    @Autowired
    lateinit var mockMvc: MockMvc

    @MockitoBean lateinit var authClient: AuthClient
    @MockitoBean lateinit var flightClient: FlightClient
    @MockitoBean lateinit var bookingClient: BookingClient
    @MockitoBean lateinit var passengerClient: PassengerClient
    @MockitoBean lateinit var journeyClient: JourneyClient
    @MockitoBean lateinit var airlineClient: AirlineClient
    @MockitoBean lateinit var baggageClient: BaggageClient

    private val baggageClaim = BaggageClaimResponse(
        id = 10L,
        receiptIssued = true,
        passengerId = 1L,
        bookingId = 100L,
        flightId = 200L
    )

    private val reportOpen = LostAndFoundResponse(
        id = 1L,
        description = "Lost black backpack",
        status = "OPEN",
        baggageClaimId = 10L,
        passengerId = 1L,
        itemId = null
    )

    private val reportMatched = LostAndFoundResponse(
        id = 1L,
        description = "Lost black backpack",
        status = "MATCHED",
        baggageClaimId = 10L,
        passengerId = 1L,
        itemId = 5L
    )

    // Método auxiliar para evitar NullPointerException com Mockito + Kotlin
    @Suppress("UNCHECKED_CAST")
    private fun <T> anyNonNull(): T = any() ?: null as T

    private fun dummyRequest() =
        Request.create(
            Request.HttpMethod.GET,
            "http://localhost",
            mapOf(),
            null,
            Charsets.UTF_8,
            null
        )

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER", passengerId = 1L)
    fun `GET lost and found como passenger mostra apenas reports do passenger`() {
        given(baggageClient.listReports(null, 1L)).willReturn(listOf(reportOpen))

        mockMvc.perform(get("/web/lost-and-found"))
            .andExpect(status().isOk)
            .andExpect(view().name("lost-and-found/list"))
            .andExpect(model().attributeExists("reports"))
            .andExpect(model().attribute("isPassenger", true))
            .andExpect(model().attribute("isAdmin", false))
            .andExpect(model().attribute("isBaggageHandler", false))

        verify(baggageClient).listReports(null, 1L)
    }

    @Test
    @WithMockUserPrincipal(username = "admin1", role = "AIRPORT_ADMIN")
    fun `GET lost and found como admin mostra reports sem passengerId`() {
        given(baggageClient.listReports(null, null)).willReturn(listOf(reportOpen))

        mockMvc.perform(get("/web/lost-and-found"))
            .andExpect(status().isOk)
            .andExpect(view().name("lost-and-found/list"))
            .andExpect(model().attributeExists("reports"))
            .andExpect(model().attribute("isAdmin", true))
            .andExpect(model().attribute("isPassenger", false))

        verify(baggageClient).listReports(null, null)
    }

    @Test
    @WithMockUserPrincipal(username = "admin1", role = "AIRPORT_ADMIN")
    fun `GET lost and found com filtro status chama client com status`() {
        given(baggageClient.listReports("OPEN", null)).willReturn(listOf(reportOpen))

        mockMvc.perform(
            get("/web/lost-and-found")
                .param("status", "OPEN")
        )
            .andExpect(status().isOk)
            .andExpect(view().name("lost-and-found/list"))
            .andExpect(model().attribute("selectedStatus", "OPEN"))
            .andExpect(model().attributeExists("reports"))

        verify(baggageClient).listReports("OPEN", null)
    }

    @Test
    @WithMockUserPrincipal(username = "admin1", role = "AIRPORT_ADMIN")
    fun `GET lost and found quando service falha mostra erro`() {
        given(baggageClient.listReports(null, null))
            .willThrow(
                FeignException.InternalServerError(
                    "error",
                    dummyRequest(),
                    null,
                    mapOf()
                )
            )

        mockMvc.perform(get("/web/lost-and-found"))
            .andExpect(status().isOk)
            .andExpect(view().name("lost-and-found/list"))
            .andExpect(model().attributeExists("error"))
            .andExpect(model().attributeExists("reports"))
    }

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER", passengerId = 1L)
    fun `GET lost and found new mostra formulario com baggage claims do passenger`() {
        given(baggageClient.listBaggageClaims(anyNonNull()))
            .willReturn(listOf(baggageClaim))

        mockMvc.perform(get("/web/lost-and-found/new"))
            .andExpect(status().isOk)
            .andExpect(view().name("lost-and-found/report-form"))
            .andExpect(model().attributeExists("form"))
            .andExpect(model().attributeExists("claims"))

        verify(baggageClient).listBaggageClaims(anyNonNull())
    }

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER")
    fun `GET lost and found new sem passengerId redireciona para lista`() {
        mockMvc.perform(get("/web/lost-and-found/new"))
            .andExpect(status().is3xxRedirection)
            .andExpect(redirectedUrl("/web/lost-and-found"))
    }

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER", passengerId = 1L)
    fun `GET lost and found detail mostra detalhe do report`() {
        given(baggageClient.getReport(1L)).willReturn(reportOpen)

        mockMvc.perform(get("/web/lost-and-found/1"))
            .andExpect(status().isOk)
            .andExpect(view().name("lost-and-found/detail"))
            .andExpect(model().attributeExists("report"))

        verify(baggageClient).getReport(1L)
    }

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER", passengerId = 1L)
    fun `GET lost and found detail quando nao existe redireciona com erro`() {
        given(baggageClient.getReport(99L))
            .willThrow(
                FeignException.NotFound(
                    "not found",
                    dummyRequest(),
                    null,
                    mapOf()
                )
            )

        mockMvc.perform(get("/web/lost-and-found/99"))
            .andExpect(status().is3xxRedirection)
            .andExpect(redirectedUrl("/web/lost-and-found?error=Report+not+found"))
    }

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER", passengerId = 1L)
    fun `POST lost and found cria report e redireciona para detalhe`() {
        given(baggageClient.createReport(anyNonNull()))
            .willReturn(reportOpen)

        mockMvc.perform(
            post("/web/lost-and-found")
                .with(csrf())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("baggageClaimId", "10")
                .param("description", "Lost black backpack")
        )
            .andExpect(status().is3xxRedirection)
            .andExpect(redirectedUrl("/web/lost-and-found/1"))
            .andExpect(flash().attributeExists("success"))

        verify(baggageClient).createReport(anyNonNull())
    }

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER", passengerId = 1L)
    fun `POST lost and found sem baggageClaimId redireciona para formulario com erro`() {
        mockMvc.perform(
            post("/web/lost-and-found")
                .with(csrf())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("description", "Lost black backpack")
        )
            .andExpect(status().is3xxRedirection)
            .andExpect(redirectedUrl("/web/lost-and-found/new"))
            .andExpect(flash().attributeExists("error"))
    }

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER", passengerId = 1L)
    fun `POST lost and found quando create falha redireciona para formulario com erro`() {
        given(baggageClient.createReport(anyNonNull()))
            .willThrow(
                FeignException.InternalServerError(
                    "error",
                    dummyRequest(),
                    null,
                    mapOf()
                )
            )

        mockMvc.perform(
            post("/web/lost-and-found")
                .with(csrf())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("baggageClaimId", "10")
                .param("description", "Lost black backpack")
        )
            .andExpect(status().is3xxRedirection)
            .andExpect(redirectedUrl("/web/lost-and-found/new"))
            .andExpect(flash().attributeExists("error"))
    }

    @Test
    @WithMockUserPrincipal(username = "admin1", role = "AIRPORT_ADMIN")
    fun `POST lost and found status atualiza estado e redireciona`() {
        given(
            baggageClient.updateStatus(
                eq(1L),
                anyNonNull()
            )
        ).willReturn(reportMatched)

        mockMvc.perform(
            post("/web/lost-and-found/1/status")
                .with(csrf())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("status", "MATCHED")
        )
            .andExpect(status().is3xxRedirection)
            .andExpect(redirectedUrl("/web/lost-and-found/1"))
            .andExpect(flash().attributeExists("success"))

        verify(baggageClient).updateStatus(
            eq(1L),
            anyNonNull()
        )
    }

    @Test
    @WithMockUserPrincipal(username = "handler1", role = "BAGGAGE_HANDLER")
    fun `POST lost and found match associa report a item e redireciona`() {
        given(
            baggageClient.matchItem(
                eq(1L),
                anyNonNull()
            )
        ).willReturn(reportMatched)

        mockMvc.perform(
            post("/web/lost-and-found/1/match")
                .with(csrf())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("itemId", "5")
        )
            .andExpect(status().is3xxRedirection)
            .andExpect(redirectedUrl("/web/lost-and-found/1"))
            .andExpect(flash().attributeExists("success"))

        verify(baggageClient).matchItem(
            eq(1L),
            anyNonNull()
        )
    }
}