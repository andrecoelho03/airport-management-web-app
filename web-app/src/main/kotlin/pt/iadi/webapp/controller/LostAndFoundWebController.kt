package pt.iadi.webapp.controller

import feign.FeignException
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.*
import org.springframework.web.servlet.mvc.support.RedirectAttributes
import pt.iadi.webapp.client.BaggageClient
import pt.iadi.webapp.dto.*
import pt.iadi.webapp.security.UserPrincipal

@Controller
@RequestMapping("/web/lost-and-found")
class LostAndFoundWebController(
    private val baggageClient: BaggageClient
) {

    @GetMapping
    fun list(
        @RequestParam(required = false) status: String?,
        @AuthenticationPrincipal principal: UserPrincipal?,
        model: Model
    ): String {
        val isPassenger = principal?.authorities?.any { it.authority == "ROLE_PASSENGER" } == true
        val passengerId = if (isPassenger) principal?.passengerId else null

        return try {
            model.addAttribute("reports", baggageClient.listReports(status, passengerId))
            model.addAttribute("selectedStatus", status)
            model.addAttribute("isAdmin", principal?.authorities?.any { it.authority == "ROLE_AIRPORT_ADMIN" } == true)
            model.addAttribute("isBaggageHandler", principal?.authorities?.any { it.authority == "ROLE_BAGGAGE_HANDLER" } == true)
            model.addAttribute("isPassenger", isPassenger)
            "lost-and-found/list"
        } catch (e: Exception) {
            model.addAttribute("error", "Could not load reports.")
            model.addAttribute("reports", emptyList<LostAndFoundResponse>())
            "lost-and-found/list"
        }
    }

    @GetMapping("/{id}")
    fun detail(
        @PathVariable id: Long,
        @AuthenticationPrincipal principal: UserPrincipal?,
        model: Model
    ): String {
        return try {
            model.addAttribute("report", baggageClient.getReport(id))
            model.addAttribute("isAdmin", principal?.authorities?.any { it.authority == "ROLE_AIRPORT_ADMIN" } == true)
            model.addAttribute("isBaggageHandler", principal?.authorities?.any { it.authority == "ROLE_BAGGAGE_HANDLER" } == true)
            "lost-and-found/detail"
        } catch (e: FeignException.NotFound) {
            "redirect:/web/lost-and-found?error=Report+not+found"
        } catch (e: Exception) {
            "redirect:/web/lost-and-found?error=Could+not+load+report"
        }
    }

    @GetMapping("/new")
    fun reportForm(
        @AuthenticationPrincipal principal: UserPrincipal?,
        model: Model
    ): String {
        val pid = principal?.passengerId ?: return "redirect:/web/lost-and-found"

        val claims = try {
            baggageClient.listBaggageClaims(SearchBaggageClaimFilter(passengerId = pid))
        } catch (e: Exception) {
            emptyList()
        }
        model.addAttribute("form", LostAndFoundForm())
        model.addAttribute("claims", claims)
        return "lost-and-found/report-form"
    }

    @PostMapping
    fun submitReport(
        @ModelAttribute form: LostAndFoundForm,
        redirectAttributes: RedirectAttributes
    ): String {
        val claimId = form.baggageClaimId
        if (claimId == null) {
            redirectAttributes.addFlashAttribute("error", "Please select a baggage claim.")
            return "redirect:/web/lost-and-found/new"
        }
        return try {
            val created = baggageClient.createReport(LostAndFoundRequest(claimId, null, form.description))
            redirectAttributes.addFlashAttribute("success", "Report submitted successfully.")
            "redirect:/web/lost-and-found/${created.id}"
        } catch (e: Exception) {
            redirectAttributes.addFlashAttribute("error", "Failed to submit report.")
            "redirect:/web/lost-and-found/new"
        }
    }

    @PostMapping("/{id}/status")
    fun updateStatus(
        @PathVariable id: Long,
        @RequestParam status: String,
        redirectAttributes: RedirectAttributes
    ): String {
        return try {
            baggageClient.updateStatus(id, UpdateLostAndFoundStatusRequest(status))
            redirectAttributes.addFlashAttribute("success", "Status updated to $status.")
            "redirect:/web/lost-and-found/$id"
        } catch (e: FeignException) {
            redirectAttributes.addFlashAttribute("error", "Failed to update status.")
            "redirect:/web/lost-and-found/$id"
        }
    }

    @PostMapping("/{id}/match")
    fun matchItem(
        @PathVariable id: Long,
        @RequestParam itemId: Long,
        redirectAttributes: RedirectAttributes
    ): String {
        return try {
            baggageClient.matchItem(id, MatchLostAndFoundRequest(itemId))
            redirectAttributes.addFlashAttribute("success", "Report matched to item $itemId.")
            "redirect:/web/lost-and-found/$id"
        } catch (e: FeignException) {
            redirectAttributes.addFlashAttribute("error", "Failed to match item.")
            "redirect:/web/lost-and-found/$id"
        }
    }
}
