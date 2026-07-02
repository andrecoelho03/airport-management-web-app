package pt.iadi.gateway.config

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.cloud.gateway.server.mvc.filter.LoadBalancerFilterFunctions.lb
import org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions
import org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions.http
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpStatus
import org.springframework.web.servlet.function.RequestPredicates.path
import org.springframework.web.servlet.function.RouterFunction
import org.springframework.web.servlet.function.RouterFunctions
import org.springframework.web.servlet.function.ServerResponse
import pt.iadi.gateway.security.jwt.JWTUtils

@Configuration
class GatewayConfig(
    private val jwtUtils: JWTUtils
) {

    private val log = LoggerFactory.getLogger(GatewayConfig::class.java)

    @Value("\${app.api.key}")
    private lateinit var apiKey: String

    @Bean
    fun gatewayRoute(): RouterFunction<ServerResponse> {

        val routes = RouterFunctions
            .route(path("/api/auth/**"), http()).filter(lb("auth-service"))
            .and(RouterFunctions.route(path("/api/airlines/**"), http()).filter(lb("airline-service")))
            .and(RouterFunctions.route(path("/api/flights/**"), http()).filter(lb("flight-service")))
            .and(RouterFunctions.route(path("/api/bookings/**"), http()).filter(lb("booking-service")))
            .and(RouterFunctions.route(path("/api/journeys/**"), http()).filter(lb("booking-service")))
            .and(RouterFunctions.route(path("/api/passengers/**"), http()).filter(lb("passenger-service")))
            .and(RouterFunctions.route(path("/api/baggage-claims/**"), http()).filter(lb("baggage-service")))
            .and(RouterFunctions.route(path("/api/lost-and-found/**"), http()).filter(lb("baggage-service")))
            .and(RouterFunctions.route(path("/api/items/**"), http()).filter(lb("baggage-service")))

        return routes.filter { request, next ->
                
                log.info("GATEWAY RECEIVED: {} {}", request.method(), request.uri())
                log.info(
                    "GATEWAY HEADERS: X-Api-Key={}, Authorization={}",
                    request.headers().firstHeader("X-Api-Key")?.let { "***present***" } ?: "missing",
                    request.headers().firstHeader("Authorization")?.let { "***present***" } ?: "missing"
                )

                /*
                val apiKeyHeader = request.headers().firstHeader("X-Api-Key")
                if (apiKeyHeader == null || apiKeyHeader != apiKey) {
                    log.warn("GATEWAY BLOCKED: {} {} reason=INVALID_OR_MISSING_API_KEY", request.method(), request.path())
                    return@filter ServerResponse.status(HttpStatus.UNAUTHORIZED)
                        .body(mapOf("error" to "Invalid API Key"))
                }
                log.info("GATEWAY API KEY OK: {} {}", request.method(), request.path())
                */
                if (!request.path().startsWith("/api/auth")) {
                    val authHeader = request.headers().firstHeader("Authorization")
                    if (authHeader == null || !authHeader.startsWith("Bearer ") ||
                        !jwtUtils.validateToken(authHeader.substring(7))) {
                        log.warn("GATEWAY BLOCKED: {} {} reason=INVALID_OR_MISSING_JWT", request.method(), request.path())
                        return@filter ServerResponse.status(HttpStatus.UNAUTHORIZED)
                            .body(mapOf("error" to "Invalid or missing JWT Token"))
                    }
                    log.info("GATEWAY JWT OK: {} {}", request.method(), request.path())
                } else {
                    log.info("GATEWAY JWT IGNORED: {} {} public authentication endpoint", request.method(), request.path())
                }

                val response = next.handle(request)
                log.info("GATEWAY RESPONDED: {} {} status={}", request.method(), request.path(), response.statusCode())
                response
            }
    }
}