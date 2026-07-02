package pt.iadi.baggage

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.cloud.openfeign.EnableFeignClients

@SpringBootApplication
@EnableFeignClients
class BaggageServiceApplication

fun main(args: Array<String>) {
    runApplication<BaggageServiceApplication>(*args)
}
