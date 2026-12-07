package fr.isep.simrecrut.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/** A frontend on another domain may call the API only when its origin is configured. */
@SpringBootTest(classes = ApiDocumentationTest.DocumentationApplication.class, properties = {
        "spring.profiles.active=api-documentation-test", "management.endpoint.health.validate-group-membership=false",
        "simrecrut.cors.allowed-origins=https://simrecrut.petitlang.fyi, https://preview.example.test"})
@AutoConfigureMockMvc
class CorsConfigTest {
    @Autowired MockMvc mvc;

    @Test void preflightFromConfiguredOriginIsAllowedWithoutAToken() throws Exception {
        mvc.perform(options("/api/v1/auth/me")
                .header("Origin", "https://simrecrut.petitlang.fyi")
                .header("Access-Control-Request-Method", "GET")
                .header("Access-Control-Request-Headers", "authorization,accept-language"))
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Origin", "https://simrecrut.petitlang.fyi"))
            .andExpect(header().doesNotExist("Access-Control-Allow-Credentials"));
    }

    @Test void secondConfiguredOriginIsAlsoAllowed() throws Exception {
        mvc.perform(options("/api/v1/auth/login")
                .header("Origin", "https://preview.example.test")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "content-type"))
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Origin", "https://preview.example.test"));
    }

    @Test void unknownOriginIsRejectedAndAuthorizationStillApplies() throws Exception {
        mvc.perform(options("/api/v1/auth/me")
                .header("Origin", "https://evil.example")
                .header("Access-Control-Request-Method", "GET"))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/auth/me").header("Origin", "https://simrecrut.petitlang.fyi"))
            .andExpect(status().isUnauthorized())
            .andExpect(header().string("Access-Control-Allow-Origin", "https://simrecrut.petitlang.fyi"));
    }
}

@SpringBootTest(classes = ApiDocumentationTest.DocumentationApplication.class, properties = {
        "spring.profiles.active=api-documentation-test", "management.endpoint.health.validate-group-membership=false"})
@AutoConfigureMockMvc
class CorsDisabledByDefaultTest {
    @Autowired MockMvc mvc;

    @Test void withoutConfiguredOriginsNoCorsHeadersAreSent() throws Exception {
        mvc.perform(get("/api/v1/auth/me").header("Origin", "https://simrecrut.petitlang.fyi"))
            .andExpect(status().isUnauthorized())
            .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
