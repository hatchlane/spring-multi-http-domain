package io.hatchlane.http.domainrouting;

import java.util.Map;
import java.util.Optional;

/** Opt-in host lookup for domains managed outside application configuration. */
@FunctionalInterface
public interface DynamicHostResolver {
    /**
     * Resolves a normalized, lowercase ASCII host. An empty result means no match.
     * Map entries are available through {@link HostVariable}.
     */
    Optional<Map<String, String>> resolve(String host);
}
