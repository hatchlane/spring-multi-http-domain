package io.hatchlane.http.domainrouting;

import java.net.IDN;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

final class DomainPattern {
    private static final Pattern LABEL = Pattern.compile("[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?");
    private static final Pattern VARIABLE = Pattern.compile("[A-Za-z][A-Za-z0-9_]*");
    private final String[] labels;
    private final int literalCount;
    private final String value;

    DomainPattern(String value) {
        Objects.requireNonNull(value, "domain pattern");
        if (value.isBlank() || value.contains(":") || value.contains("/") || value.endsWith(".")) {
            throw new IllegalArgumentException("Invalid domain pattern: " + value);
        }
        this.value = value.toLowerCase(java.util.Locale.ROOT);
        this.labels = this.value.split("\\.", -1);
        int literals = 0;
        Set<String> names = new java.util.HashSet<>();
        for (String label : labels) {
            if (label.startsWith("{") && label.endsWith("}")) {
                String name = label.substring(1, label.length() - 1);
                if (!VARIABLE.matcher(name).matches() || !names.add(name)) {
                    throw new IllegalArgumentException(
                            "Invalid or duplicate domain variable: " + label);
                }
            } else {
                if (!LABEL.matcher(toAscii(label)).matches()) {
                    throw new IllegalArgumentException("Invalid domain label: " + label);
                }
                literals++;
            }
        }
        this.literalCount = literals;
    }

    Map<String, String> match(String host) {
        String[] actual = normalizeHost(host).split("\\.", -1);
        if (actual.length != labels.length) return null;
        Map<String, String> variables = new LinkedHashMap<>();
        for (int i = 0; i < labels.length; i++) {
            String expected = labels[i];
            if (expected.startsWith("{")) {
                if (!LABEL.matcher(actual[i]).matches()) return null;
                variables.put(expected.substring(1, expected.length() - 1), actual[i]);
            } else if (!toAscii(expected).equals(actual[i])) {
                return null;
            }
        }
        return variables;
    }

    int compareSpecificity(DomainPattern other) {
        int result = Integer.compare(other.literalCount, literalCount);
        if (result != 0) return result;
        for (int i = labels.length - 1; i >= 0; i--) {
            boolean mine = !labels[i].startsWith("{");
            boolean theirs = !other.labels[i].startsWith("{");
            if (mine != theirs) return mine ? -1 : 1;
        }
        return 0;
    }

    static String normalizeHost(String host) {
        if (host == null
                || host.isBlank()
                || host.contains(":")
                || host.contains("/")
                || host.contains("\\")) return "";
        String normalized = host.endsWith(".") ? host.substring(0, host.length() - 1) : host;
        try {
            return Arrays.stream(normalized.split("\\.", -1))
                    .map(DomainPattern::toAscii)
                    .reduce((a, b) -> a + "." + b)
                    .orElse("");
        } catch (IllegalArgumentException ex) {
            return "";
        }
    }

    private static String toAscii(String label) {
        return IDN.toASCII(label, IDN.USE_STD3_ASCII_RULES).toLowerCase(java.util.Locale.ROOT);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof DomainPattern pattern && value.equals(pattern.value);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }
}
