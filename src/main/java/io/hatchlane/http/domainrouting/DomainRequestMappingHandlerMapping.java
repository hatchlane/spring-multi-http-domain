package io.hatchlane.http.domainrouting;

import java.lang.reflect.Method;
import org.springframework.core.env.Environment;
import org.springframework.web.servlet.mvc.condition.RequestCondition;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

final class DomainRequestMappingHandlerMapping extends RequestMappingHandlerMapping {
    private final Environment environment;

    DomainRequestMappingHandlerMapping(Environment environment) { this.environment = environment; }

    @Override protected RequestCondition<?> getCustomMethodCondition(Method method) {
        return condition(HostAnnotations.pattern(method, method.getDeclaringClass()));
    }

    private RequestCondition<?> condition(String value) {
        if (value == null) return null;
        String pattern = environment.resolveRequiredPlaceholders(value);
        return new DomainRequestCondition(new DomainPattern(pattern));
    }
}
