package io.github.hatchlane.domainrouting;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.servlet.mvc.condition.RequestCondition;

final class DomainRequestCondition implements RequestCondition<DomainRequestCondition> {
    private final DomainPattern pattern;

    DomainRequestCondition(DomainPattern pattern) { this.pattern = pattern; }

    @Override public DomainRequestCondition combine(DomainRequestCondition other) { return other; }

    @Override public DomainRequestCondition getMatchingCondition(HttpServletRequest request) {
        return pattern.match(request.getServerName()) == null ? null : this;
    }

    @Override public int compareTo(DomainRequestCondition other, HttpServletRequest request) {
        return pattern.compareSpecificity(other.pattern);
    }

    @Override public boolean equals(Object other) {
        return other instanceof DomainRequestCondition condition && pattern.equals(condition.pattern);
    }

    @Override public int hashCode() { return pattern.hashCode(); }
}
