package io.hatchlane.http.domainrouting;

import java.lang.reflect.Method;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;
import org.springframework.web.servlet.mvc.condition.RequestCondition;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

final class DomainRequestMappingHandlerMapping extends RequestMappingHandlerMapping {
    private final Environment environment;
    private final ObjectProvider<DynamicHostResolver> resolver;

    DomainRequestMappingHandlerMapping(
            Environment environment, ObjectProvider<DynamicHostResolver> resolver) {
        this.environment = environment;
        this.resolver = resolver;
    }

    @Override
    protected RequestCondition<?> getCustomMethodCondition(Method method) {
        return condition(HostAnnotations.rule(method, method.getDeclaringClass()));
    }

    private RequestCondition<?> condition(HostAnnotations.Rule rule) {
        if (rule == null) return null;
        if (rule.dynamic()) {
            DynamicHostResolver configured = resolver.getIfAvailable();
            if (configured == null) {
                throw new IllegalStateException(
                        "@HttpHostMapping(dynamic=true) requires a DynamicHostResolver bean");
            }
            return new DomainRequestCondition(configured);
        }
        String pattern = environment.resolveRequiredPlaceholders(rule.pattern());
        return new DomainRequestCondition(new DomainPattern(pattern));
    }
}
