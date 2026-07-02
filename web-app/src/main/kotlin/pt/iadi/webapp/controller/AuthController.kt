package pt.iadi.webapp.controller

import feign.FeignException
import jakarta.servlet.http.Cookie
import jakarta.servlet.http.HttpServletResponse
import jakarta.validation.Valid
import org.springframework.http.ResponseCookie
import org.springframework.stereotype.Controller
import org.springframework.ui.ModelMap
import org.springframework.validation.BindingResult
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PostMapping
import pt.iadi.webapp.client.AuthClient
import pt.iadi.webapp.dto.LoginForm
import pt.iadi.webapp.dto.StaffLoginRequest
import pt.iadi.webapp.security.jwt.JwtCookieFilter


/**
 * Login flow:
 *
 *   GET  /login   -> mostra o form
 *   POST /login   -> envia credenciais ao auth-service via gateway, recebe JWT, mete no cookie
 *
 * A web-app NAO valida passwords. Isso e responsabilidade do auth-service,
 * que tem o user store e assina o JWT. Aqui apenas reencaminhamos as credenciais.
 */
@Controller
class AuthController(
    private val authClient: AuthClient
) {

    @GetMapping("/login")
    fun showLogin(model: ModelMap): String {
        if (!model.containsKey("loginForm")) {
            model["loginForm"] = LoginForm()
        }

        return "auth/login"
    }

    @PostMapping("/login")
    fun submitLogin(
        @Valid @ModelAttribute("loginForm") form: LoginForm,
        bindingResult: BindingResult,
        response: HttpServletResponse
    ): String {
        if (bindingResult.hasErrors()) {
            return "auth/login"
        }

        val token = try {
            authClient.loginStaff( StaffLoginRequest(username = form.username!!, password = form.password!!)).token
        } catch (ex: FeignException.Unauthorized) {
            bindingResult.reject("login.failed", "Invalid username or password")
            return "auth/login"
        } catch (ex: FeignException) {
            bindingResult.reject("login.error", "Authentication service unavailable")
            return "auth/login"
        }

        val cookie = ResponseCookie.from(JwtCookieFilter.COOKIE_NAME, token)
            .path("/")
            .httpOnly(true)
            .maxAge(3600)
            .sameSite("Strict")
            .build()
        response.addHeader("Set-Cookie", cookie.toString())

        return "redirect:/"
    }
}