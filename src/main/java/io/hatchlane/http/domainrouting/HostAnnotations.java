package io.hatchlane.http.domainrouting;

import java.lang.reflect.AnnotatedElement;
import org.springframework.core.annotation.AnnotatedElementUtils;

final class HostAnnotations {
    private HostAnnotations() {}

    record Rule(String pattern, boolean dynamic) {}

    static Rule rule(AnnotatedElement method, AnnotatedElement type) {
        Rule value = rule(method);
        return value != null ? value : rule(type);
    }

    private static Rule rule(AnnotatedElement element) {
        HttpHostMapping host =
                AnnotatedElementUtils.findMergedAnnotation(element, HttpHostMapping.class);
        DomainMapping domain =
                AnnotatedElementUtils.findMergedAnnotation(element, DomainMapping.class);
        if (host != null && domain != null) {
            throw new IllegalArgumentException(
                    "Use only one of @HttpHostMapping or @DomainMapping on " + element);
        }
        if (host != null) {
            if (host.dynamic()) {
                if (!host.value().isBlank()) {
                    throw new IllegalArgumentException(
                            "@HttpHostMapping cannot set both value and dynamic on " + element);
                }
                return new Rule(null, true);
            }
            if (host.value().isBlank()) {
                throw new IllegalArgumentException(
                        "@HttpHostMapping requires a host pattern or dynamic=true on " + element);
            }
            return new Rule(host.value(), false);
        }
        return domain != null ? new Rule(domain.value(), false) : null;
    }
}
