package pt.iadi.airline

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class AirlineServiceApplication

fun main(args: Array<String>) {
    runApplication<AirlineServiceApplication>(*args)
}
