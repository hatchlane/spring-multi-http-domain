package io.hatchlane.http.domainrouting;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

final class DynamicHostSupport {
    private static final String RESOLUTION = DynamicHostSupport.class.getName() + ".resolution";

    private DynamicHostSupport() { }

    static Optional<Map<String, String>> resolve(HttpServletRequest request, DynamicHostResolver resolver) {
        Object cached = request.getAttribute(RESOLUTION);
        if (cached != null) {
            @SuppressWarnings("unchecked")
            Optional<Map<String, String>> result = (Optional<Map<String, String>>) cached;
            return result;
        }
        String host = DomainPattern.normalizeHost(request.getServerName());
        Optional<Map<String, String>> result = host.isEmpty() ? Optional.empty()
                : Objects.requireNonNull(resolver.resolve(host), "DynamicHostResolver returned null")
                        .map(Map::copyOf);
        request.setAttribute(RESOLUTION, result);
        return result;
    }
}
