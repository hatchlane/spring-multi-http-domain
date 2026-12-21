package io.github.hatchlane.domainrouting;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication.Type;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcRegistrations;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

@AutoConfiguration(before = WebMvcAutoConfiguration.class)
@ConditionalOnWebApplication(type = Type.SERVLET)
@ConditionalOnClass(RequestMappingHandlerMapping.class)
public class DomainRoutingAutoConfiguration {
    @Bean
    WebMvcRegistrations domainRoutingRegistrations(Environment environment) {
        return new WebMvcRegistrations() {
            @Override public RequestMappingHandlerMapping getRequestMappingHandlerMapping() {
                return new DomainRequestMappingHandlerMapping(environment);
            }
        };
    }

    @Bean
    DomainRoutingWebMvcConfigurer domainRoutingWebMvcConfigurer(Environment environment) {
        return new DomainRoutingWebMvcConfigurer(environment);
    }
}
