package pt.iadi.booking.config

import feign.RequestInterceptor
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.context.request.RequestContextHolder
import org.springframework.web.context.request.ServletRequestAttributes

@Configuration
class FeignConfig {

    @Bean
    fun requestInterceptor(): RequestInterceptor {
        return RequestInterceptor {
            val attributes = RequestContextHolder.getRequestAttributes() as? ServletRequestAttributes

            val authorizationHeader = attributes?.request?.getHeader("Authorization")

            if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
                it.header("Authorization", authorizationHeader)
            }
        }
    }
}