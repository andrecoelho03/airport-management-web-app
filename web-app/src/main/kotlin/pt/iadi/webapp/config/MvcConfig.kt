package pt.iadi.webapp.config

import org.springframework.context.annotation.Configuration
import org.springframework.core.io.ClassPathResource
import org.springframework.core.io.Resource
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer
import org.springframework.web.servlet.resource.PathResourceResolver

@Configuration
class MvcConfig : WebMvcConfigurer {

    // so both /app redirects to /app/, not showing a blank page
    override fun addViewControllers(registry: ViewControllerRegistry) {
        registry.addRedirectViewController("/app", "/app/")
    }

    override fun addResourceHandlers(registry: ResourceHandlerRegistry) {
        registry.addResourceHandler("/app/", "/app/**")
            .addResourceLocations("classpath:/static/app/")
            .resourceChain(true)
            .addResolver(object : PathResourceResolver() {
                override fun getResource(resourcePath: String, location: Resource): Resource {
                    val requested = location.createRelative(resourcePath)

                    return if (requested.exists() && requested.isReadable) {
                        requested
                    } else {
                        ClassPathResource("static/app/index.html")
                    }
                }
            })
    }
}
