package pt.iadi.webapp.client

import feign.RequestInterceptor
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.core.context.SecurityContextHolder

@Configuration
class FeignConfig(
    @Value("\${app.api.key}") private val apiKey: String
) {

    @Bean
    fun requestInterceptor(): RequestInterceptor {
        return RequestInterceptor { template ->
            template.header("X-Api-Key", apiKey)

            val authentication = SecurityContextHolder.getContext().authentication
            val token = authentication?.credentials as? String

            if (!token.isNullOrBlank()) {
                template.header("Authorization", "Bearer $token")
            }
        }
    }
}


/**
 * Configuracao partilhada por todos os Feign clients que apontam ao api-gateway.
 *
 * Acrescenta a cada chamada outgoing:
 *   - X-Api-Key         (lido de \${app.api.key}, validado pelo gateway)
 *   - Authorization: Bearer <jwt>
 *     -> retira o JWT do SecurityContext (foi guardado pelo JwtCookieFilter
 *        no campo "credentials" do Authentication).
 *     -> se o user nao estiver autenticado, nao adiciona o header e o gateway
 *        respondera 401.
 */