package io.hatchlane.http.domainrouting;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.servlet.mvc.condition.RequestCondition;

final class DomainRequestCondition implements RequestCondition<DomainRequestCondition> {
    private final DomainPattern pattern;
    private final DynamicHostResolver resolver;

    DomainRequestCondition(DomainPattern pattern) {
        this.pattern = pattern;
        this.resolver = null;
    }

    DomainRequestCondition(DynamicHostResolver resolver) {
        this.pattern = null;
        this.resolver = resolver;
    }

    @Override
    public DomainRequestCondition combine(DomainRequestCondition other) {
        return other;
    }

    @Override
    public DomainRequestCondition getMatchingCondition(HttpServletRequest request) {
        if (resolver != null)
            return DynamicHostSupport.resolve(request, resolver).isPresent() ? this : null;
        return pattern.match(request.getServerName()) == null ? null : this;
    }

    @Override
    public int compareTo(DomainRequestCondition other, HttpServletRequest request) {
        if (resolver != null) return other.resolver != null ? 0 : 1;
        if (other.resolver != null) return -1;
        return pattern.compareSpecificity(other.pattern);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof DomainRequestCondition condition
                && (resolver != null
                        ? resolver == condition.resolver
                        : condition.resolver == null && pattern.equals(condition.pattern));
    }

    @Override
    public int hashCode() {
        return resolver != null ? System.identityHashCode(resolver) : pattern.hashCode();
    }
}
