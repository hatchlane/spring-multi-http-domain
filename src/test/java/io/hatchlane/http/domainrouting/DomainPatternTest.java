package io.hatchlane.http.domainrouting;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.Test;

class DomainPatternTest {
    @Test
    void matchesTenantAndNormalizesHost() {
        assertThat(new DomainPattern("{tenant}.example.com").match("SHOP.Example.COM."))
                .containsEntry("tenant", "shop");
        assertThat(new DomainPattern("{tenant}.example.com").match("example.com")).isNull();
    }

    @Test
    void rejectsInvalidPatterns() {
        assertThatThrownBy(() -> new DomainPattern("{tenant}.example.com:8080"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DomainPattern("{tenant}.{tenant}.com"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
