package io.github.hatchlane.domainrouting;

import java.lang.reflect.Method;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.env.Environment;
import org.springframework.web.servlet.mvc.condition.RequestCondition;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

final class DomainRequestMappingHandlerMapping extends RequestMappingHandlerMapping {
    private final Environment environment;

    DomainRequestMappingHandlerMapping(Environment environment) { this.environment = environment; }

    @Override protected RequestCondition<?> getCustomMethodCondition(Method method) {
        DomainMapping annotation = AnnotatedElementUtils.findMergedAnnotation(method, DomainMapping.class);
        if (annotation == null) annotation = AnnotatedElementUtils.findMergedAnnotation(method.getDeclaringClass(), DomainMapping.class);
        return condition(annotation);
    }

    private RequestCondition<?> condition(DomainMapping annotation) {
        if (annotation == null) return null;
        String pattern = environment.resolveRequiredPlaceholders(annotation.value());
        return new DomainRequestCondition(new DomainPattern(pattern));
    }
}
