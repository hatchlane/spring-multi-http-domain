package io.hatchlane.boot4;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.hatchlane.http.domainrouting.DynamicHostResolver;
import io.hatchlane.http.domainrouting.HostVariable;
import io.hatchlane.http.domainrouting.HttpHostMapping;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest(
        classes = Boot4CompatibilityTest.App.class,
        properties = "app.domains.tenant={tenant}.example.com")
@AutoConfigureMockMvc
class Boot4CompatibilityTest {
    @Autowired MockMvc mvc;
    @Autowired Lookup lookup;

    @Test
    void routesByHostAndBindsDomainVariable() throws Exception {
        mvc.perform(
                        get("/resource")
                                .with(
                                        request -> {
                                            request.setServerName("shop.example.com");
                                            return request;
                                        }))
                .andExpect(status().isOk())
                .andExpect(content().string("tenant:shop"));
        mvc.perform(
                        get("/resource")
                                .with(
                                        request -> {
                                            request.setServerName("elsewhere.test");
                                            return request;
                                        }))
                .andExpect(status().isOk())
                .andExpect(content().string("default"));
    }

    @Test
    void securityStillProtectsRoute() throws Exception {
        mvc.perform(
                        get("/private")
                                .with(
                                        request -> {
                                            request.setServerName("shop.example.com");
                                            return request;
                                        }))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedRequestReachesRoute() throws Exception {
        mvc.perform(
                        get("/private")
                                .with(user("alice"))
                                .with(
                                        request -> {
                                            request.setServerName("shop.example.com");
                                            return request;
                                        }))
                .andExpect(status().isOk())
                .andExpect(content().string("private"));
    }

    @Test
    void dynamicDomainsChangeWithoutRestart() throws Exception {
        lookup.hosts.put("bb.com", Map.of("tenantId", "b"));
        mvc.perform(
                        get("/dynamic")
                                .with(
                                        request -> {
                                            request.setServerName("bb.com");
                                            return request;
                                        }))
                .andExpect(status().isOk())
                .andExpect(content().string("tenant:b"));
        lookup.hosts.remove("bb.com");
        mvc.perform(
                        get("/dynamic")
                                .with(
                                        request -> {
                                            request.setServerName("bb.com");
                                            return request;
                                        }))
                .andExpect(status().isOk())
                .andExpect(content().string("default"));
    }

    static class Lookup implements DynamicHostResolver {
        final Map<String, Map<String, String>> hosts = new ConcurrentHashMap<>();

        @Override
        public Optional<Map<String, String>> resolve(String host) {
            return Optional.ofNullable(hosts.get(host));
        }
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @Import({TenantController.class, DynamicController.class, DefaultController.class})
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
        @GetMapping("/dynamic")
        String dynamic(@HostVariable("tenantId") String tenantId) {
            return "tenant:" + tenantId;
        }
    }

    @RestController
    @HttpHostMapping("${app.domains.tenant}")
    static class TenantController {
        @GetMapping("/resource")
        String resource(@HostVariable("tenant") String tenant) {
            return "tenant:" + tenant;
        }

        @GetMapping("/private")
        String privateResource() {
            return "private";
        }
    }

    @RestController
    static class DefaultController {
        @GetMapping("/resource")
        String resource() {
            return "default";
        }

        @GetMapping("/dynamic")
        String dynamic() {
            return "default";
        }
    }
}
