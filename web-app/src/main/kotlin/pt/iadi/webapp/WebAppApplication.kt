package pt.iadi.webapp

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.cloud.openfeign.EnableFeignClients

/**
 * Web-app SSR. Toda a comunicacao com micros vai pelo api-gateway, via Feign clients
 * em pt.iadi.webapp.client. O FeignConfig adiciona automaticamente os headers
 * X-Api-Key e Authorization: Bearer <jwt do utilizador autenticado>.
 */
@SpringBootApplication
@EnableFeignClients
class WebAppApplication

fun main(args: Array<String>) {
    runApplication<WebAppApplication>(*args)
}
