package io.hatchlane.http.domainrouting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest(classes = DynamicHostIntegrationTest.App.class)
@AutoConfigureMockMvc
class DynamicHostIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired Lookup lookup;

    @Test
    void reflectsHostChangesWithoutRestartAndFallsBack() throws Exception {
        lookup.hosts.put("bb.com", Map.of("tenantId", "b"));
        int before = lookup.calls.get();
        mvc.perform(
                        get("/resource")
                                .with(
                                        request -> {
                                            request.setServerName("bb.com");
                                            return request;
                                        }))
                .andExpect(status().isOk())
                .andExpect(content().string("tenant:b"));
        assertEquals(before + 1, lookup.calls.get());
        lookup.hosts.remove("bb.com");
        mvc.perform(
                        get("/resource")
                                .with(
                                        request -> {
                                            request.setServerName("bb.com");
                                            return request;
                                        }))
                .andExpect(status().isOk())
                .andExpect(content().string("fallback"));
    }

    @Test
    void fixedHostWinsOverDynamicMatch() throws Exception {
        mvc.perform(
                        get("/resource")
                                .with(
                                        request -> {
                                            request.setServerName("aa.com");
                                            return request;
                                        }))
                .andExpect(status().isOk())
                .andExpect(content().string("fixed"));
    }

    @Test
    void dynamicMappingRequiresResolverBean() throws Exception {
        var provider = new StaticListableBeanFactory().getBeanProvider(DynamicHostResolver.class);
        var mapping = new DomainRequestMappingHandlerMapping(new StandardEnvironment(), provider);
        Method method = DynamicController.class.getDeclaredMethod("resource", String.class);
        assertThrows(IllegalStateException.class, () -> mapping.getCustomMethodCondition(method));
    }

    @Test
    void securityStillProtectsDynamicRoute() throws Exception {
        mvc.perform(
                        get("/private")
                                .with(
                                        request -> {
                                            request.setServerName("aa.com");
                                            return request;
                                        }))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser
    void authenticatedRequestReachesDynamicRoute() throws Exception {
        mvc.perform(
                        get("/private")
                                .with(
                                        request -> {
                                            request.setServerName("aa.com");
                                            return request;
                                        }))
                .andExpect(status().isOk())
                .andExpect(content().string("private:a"));
    }

    static class Lookup implements DynamicHostResolver {
        final Map<String, Map<String, String>> hosts =
                new ConcurrentHashMap<>(Map.of("aa.com", Map.of("tenantId", "a")));
        final AtomicInteger calls = new AtomicInteger();

        @Override
        public Optional<Map<String, String>> resolve(String host) {
            calls.incrementAndGet();
            return Optional.ofNullable(hosts.get(host));
        }
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @Import({DynamicController.class, FixedController.class, FallbackController.class})
    static class App {
        @Bean
        Lookup dynamicHostResolver() {
            return new Lookup();
        }

        @Bean
        SecurityFilterChain security(HttpSecurity http) throws Exception {
            return http.authorizeHttpRequests(
                            auth ->
                                    auth.requestMatchers("/private")
                                            .authenticated()
                                            .anyRequest()
                                            .permitAll())
                    .httpBasic(org.springframework.security.config.Customizer.withDefaults())
                    .build();
        }
    }

    @RestController
    @HttpHostMapping(dynamic = true)
    static class DynamicController {
        @GetMapping("/resource")
        String resource(@HostVariable("tenantId") String tenantId) {
            return "tenant:" + tenantId;
        }

        @GetMapping("/private")
        String privateResource(@HostVariable("tenantId") String tenantId) {
            return "private:" + tenantId;
        }
    }

    @RestController
    @HttpHostMapping("aa.com")
    static class FixedController {
        @GetMapping("/resource")
        String resource() {
            return "fixed";
        }
    }

    @RestController
    static class FallbackController {
        @GetMapping("/resource")
        String resource() {
            return "fallback";
        }
    }
}
