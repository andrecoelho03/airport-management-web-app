package pt.iadi.webapp.exception

import org.springframework.security.access.AccessDeniedException
import org.springframework.web.bind.annotation.ControllerAdvice
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.servlet.ModelAndView

@ControllerAdvice
class GlobalExceptionHandler {
    @ExceptionHandler(NoSuchElementException::class)
    fun handleNotFound(ex: NoSuchElementException): ModelAndView {
        val modelAndView = ModelAndView("error/404")
        modelAndView.addObject("message", ex.message ?: "Resource not found")
        return modelAndView
    }

    @ExceptionHandler(AccessDeniedException::class)
    fun handleAccessDenied(ex: AccessDeniedException): ModelAndView {
        val modelAndView = ModelAndView("error/403")
        modelAndView.addObject("message", "You do not have permission to access this page")
        return modelAndView
    }

    @ExceptionHandler(feign.FeignException::class)
    fun handleFeign(ex: feign.FeignException): ModelAndView {
        val modelAndView = ModelAndView("error/500")
        val msg = if (ex.status() == 503) "Service is temporarily unavailable. Please try again later."
                  else "Communication error between microservices."
        modelAndView.addObject("message", msg)
        return modelAndView
    }

    @ExceptionHandler(Exception::class)
    fun handleGeneral(ex: Exception): ModelAndView {
        val modelAndView = ModelAndView("error/500")
        modelAndView.addObject("message", "An unexpected error occurred.")
        return modelAndView
    }
}