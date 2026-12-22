package io.hatchlane.http.domainrouting;

import java.lang.reflect.AnnotatedElement;
import org.springframework.core.annotation.AnnotatedElementUtils;

final class HostAnnotations {
    private HostAnnotations() { }

    static String pattern(AnnotatedElement method, AnnotatedElement type) {
        String value = pattern(method);
        return value != null ? value : pattern(type);
    }

    private static String pattern(AnnotatedElement element) {
        HttpHostMapping host = AnnotatedElementUtils.findMergedAnnotation(element, HttpHostMapping.class);
        DomainMapping domain = AnnotatedElementUtils.findMergedAnnotation(element, DomainMapping.class);
        if (host != null && domain != null) {
            throw new IllegalArgumentException("Use only one of @HttpHostMapping or @DomainMapping on " + element);
        }
        return host != null ? host.value() : domain != null ? domain.value() : null;
    }
}
