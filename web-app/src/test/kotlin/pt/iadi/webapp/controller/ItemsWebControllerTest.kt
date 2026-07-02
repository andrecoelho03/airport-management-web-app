package pt.iadi.webapp.controller

import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.eq
import org.mockito.BDDMockito.given
import org.mockito.Mockito.verify
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*
import pt.iadi.webapp.client.*
import pt.iadi.webapp.dto.ItemResponse
import pt.iadi.webapp.security.WithMockUserPrincipal

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ItemsWebControllerTest {

    @Autowired
    lateinit var mockMvc: MockMvc

    @MockitoBean lateinit var authClient: AuthClient
    @MockitoBean lateinit var flightClient: FlightClient
    @MockitoBean lateinit var bookingClient: BookingClient
    @MockitoBean lateinit var passengerClient: PassengerClient
    @MockitoBean lateinit var journeyClient: JourneyClient
    @MockitoBean lateinit var airlineClient: AirlineClient
    @MockitoBean lateinit var baggageClient: BaggageClient

    private val sampleItem = ItemResponse(
        id = 1L,
        tagNumber = 12345,
        baggageClaimId = 10L
    )

    @Test
    @WithMockUserPrincipal(username = "admin1", role = "AIRPORT_ADMIN")
    fun `GET items mostra pagina de items`() {
        given(baggageClient.listItems(null)).willReturn(listOf(sampleItem))

        mockMvc.perform(get("/web/items"))
            .andExpect(status().isOk)
            .andExpect(view().name("items/list"))
            .andExpect(model().attributeExists("items"))
            .andExpect(model().attribute("baggageClaimId", null))

        verify(baggageClient).listItems(null)
    }

    @Test
    @WithMockUserPrincipal(username = "admin1", role = "AIRPORT_ADMIN")
    fun `GET items com baggageClaimId filtra items`() {
        given(baggageClient.listItems(10L)).willReturn(listOf(sampleItem))

        mockMvc.perform(
            get("/web/items")
                .param("baggageClaimId", "10")
        )
            .andExpect(status().isOk)
            .andExpect(view().name("items/list"))
            .andExpect(model().attributeExists("items"))
            .andExpect(model().attribute("baggageClaimId", 10L))

        verify(baggageClient).listItems(eq(10L))
    }

    @Test
    @WithMockUserPrincipal(username = "admin1", role = "AIRPORT_ADMIN")
    fun `GET items quando baggage service falha mostra erro`() {
        given(baggageClient.listItems(null))
            .willThrow(RuntimeException("Baggage service unavailable"))

        mockMvc.perform(get("/web/items"))
            .andExpect(status().isOk)
            .andExpect(view().name("items/list"))
            .andExpect(model().attributeExists("items"))
            .andExpect(model().attributeExists("error"))

        verify(baggageClient).listItems(null)
    }
}