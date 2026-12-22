package io.hatchlane.http.domainrouting;

import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletRequestWrapper;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

final class DynamicHostSupport {
    private static final String RESOLUTION = DynamicHostSupport.class.getName() + ".resolution";

    private record Cached(String host, Optional<Map<String, String>> variables) {}

    private DynamicHostSupport() {}

    static Optional<Map<String, String>> resolve(
            HttpServletRequest request, DynamicHostResolver resolver) {
        ServletRequest root = request;
        while (root instanceof ServletRequestWrapper wrapper) root = wrapper.getRequest();
        String host = DomainPattern.normalizeHost(request.getServerName());
        Object cached = root.getAttribute(RESOLUTION);
        if (cached instanceof Cached value && value.host().equals(host)) return value.variables();
        Optional<Map<String, String>> result =
                host.isEmpty()
                        ? Optional.empty()
                        : Objects.requireNonNull(
                                        resolver.resolve(host), "DynamicHostResolver returned null")
                                .map(Map::copyOf);
        root.setAttribute(RESOLUTION, new Cached(host, result));
        return result;
    }
}
