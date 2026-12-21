package io.github.hatchlane.domainrouting;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.context.annotation.Bean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest(classes = DomainRoutingIntegrationTest.App.class,
        properties = "app.domains.tenant={tenant}.example.com")
@AutoConfigureMockMvc
class DomainRoutingIntegrationTest {
    @Autowired MockMvc mvc;

    @Test void selectsHostSpecificControllerAndBindsVariable() throws Exception {
        mvc.perform(get("/resource").with(request -> { request.setServerName("shop.example.com"); return request; }))
                .andExpect(status().isOk()).andExpect(content().string("tenant:shop"));
        mvc.perform(get("/resource").with(request -> { request.setServerName("other.test"); return request; }))
                .andExpect(status().isOk()).andExpect(content().string("default"));
        mvc.perform(get("/resource").with(request -> { request.setServerName("admin.example.com"); return request; }))
                .andExpect(status().isOk()).andExpect(content().string("admin"));
    }

    @Test void securityStillProtectsRoutes() throws Exception {
        mvc.perform(get("/private").with(request -> { request.setServerName("shop.example.com"); return request; }))
                .andExpect(status().isUnauthorized());
    }

    @Test @WithMockUser void authenticatedRequestReachesDomainRoute() throws Exception {
        mvc.perform(get("/private").with(request -> { request.setServerName("shop.example.com"); return request; }))
                .andExpect(status().isOk()).andExpect(content().string("private"));
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @Import({TenantController.class, AdminController.class, DefaultController.class})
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
    @DomainMapping("admin.example.com")
    static class AdminController {
        @GetMapping("/resource") String resource() { return "admin"; }
    }

    @RestController
    static class DefaultController {
        @GetMapping("/resource") String resource() { return "default"; }
    }
}
