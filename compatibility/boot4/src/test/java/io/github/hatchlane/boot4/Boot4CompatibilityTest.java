package io.github.hatchlane.boot4;

import io.github.hatchlane.domainrouting.DomainMapping;
import io.github.hatchlane.domainrouting.DomainVariable;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

@SpringBootTest(classes = Boot4CompatibilityTest.App.class,
        properties = "app.domains.tenant={tenant}.example.com")
@AutoConfigureMockMvc
class Boot4CompatibilityTest {
    @Autowired MockMvc mvc;

    @Test void routesByHostAndBindsDomainVariable() throws Exception {
        mvc.perform(get("/resource").with(request -> { request.setServerName("shop.example.com"); return request; }))
                .andExpect(status().isOk()).andExpect(content().string("tenant:shop"));
        mvc.perform(get("/resource").with(request -> { request.setServerName("elsewhere.test"); return request; }))
                .andExpect(status().isOk()).andExpect(content().string("default"));
    }

    @Test void securityStillProtectsRoute() throws Exception {
        mvc.perform(get("/private").with(request -> { request.setServerName("shop.example.com"); return request; }))
                .andExpect(status().isUnauthorized());
    }

    @Test void authenticatedRequestReachesRoute() throws Exception {
        mvc.perform(get("/private").with(user("alice"))
                        .with(request -> { request.setServerName("shop.example.com"); return request; }))
                .andExpect(status().isOk()).andExpect(content().string("private"));
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @Import({TenantController.class, DefaultController.class})
    static class App {
        @Bean SecurityFilterChain security(HttpSecurity http) throws Exception {
            return http.authorizeHttpRequests(auth -> auth.requestMatchers("/private").authenticated()
                    .anyRequest().permitAll()).httpBasic(org.springframework.security.config.Customizer.withDefaults()).build();
        }
    }

    @RestController
    @DomainMapping("${app.domains.tenant}")
    static class TenantController {
        @GetMapping("/resource") String resource(@DomainVariable("tenant") String tenant) { return "tenant:" + tenant; }
        @GetMapping("/private") String privateResource() { return "private"; }
    }

    @RestController
    static class DefaultController {
        @GetMapping("/resource") String resource() { return "default"; }
    }
}
