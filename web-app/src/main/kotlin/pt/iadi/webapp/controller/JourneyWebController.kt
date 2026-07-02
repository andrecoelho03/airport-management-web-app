package pt.iadi.webapp.controller

import feign.FeignException
import org.springframework.stereotype.Controller
import org.springframework.ui.ModelMap
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import pt.iadi.webapp.client.JourneyClient
import pt.iadi.webapp.dto.JourneyResponse
import pt.iadi.webapp.dto.SearchJourneyFilter

@Controller
@RequestMapping("/web/journeys")
class JourneyWebController(
    private val journeyClient: JourneyClient
) {

    @GetMapping
    fun listJourneys(
        @ModelAttribute filter: SearchJourneyFilter,
        model: ModelMap
    ): String {
        val journeys = try { journeyClient.listJourneys(filter) }
                       catch (ex: FeignException) { emptyList() }

        val currentJourney = try { journeyClient.getCurrentJourney() }
                        catch (ex: FeignException) { null }

        model["filter"] = filter
        model["currentJourney"] = currentJourney
        model["journeys"] = moveCurrentJourneyToTop(journeys, currentJourney)
        return "journeys/list"
    }

    @GetMapping("/{id}")
    fun showJourney(@PathVariable id: Long, model: ModelMap): String {
        val journey = try { journeyClient.getJourneyById(id) }
                      catch (ex: FeignException.NotFound) { return "journeys/detail".also { model["error"] = "Journey not found" } }
                      catch (ex: FeignException) { return "journeys/detail".also { model["error"] = "Could not load journey" } }
        model["journey"] = journey
        return "journeys/detail"
    }

    private fun moveCurrentJourneyToTop(
        journeys: List<JourneyResponse>,
        currentJourney: JourneyResponse?
    ): List<JourneyResponse> {
        if (currentJourney == null) return journeys
        return listOf(currentJourney) + journeys.filter { it.id != currentJourney.id }
    }
}