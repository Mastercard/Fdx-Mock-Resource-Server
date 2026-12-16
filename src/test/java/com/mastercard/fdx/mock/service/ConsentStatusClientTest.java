package com.mastercard.fdx.mock.service;

import com.mastercard.fdx.mock.config.ApplicationProperties;
import com.mastercard.fdx.mock.exception.FdxResourceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class ConsentStatusClientTest {
    private ConsentStatusClient client;
    private MockRestServiceServer server;

    @BeforeEach
    void setup() {
        var props = new ApplicationProperties();
        props.setAuthServerBaseUrl("https://auth");
        client = new ConsentStatusClient(new RestTemplateBuilder(), props);
        server = MockRestServiceServer.bindTo((RestTemplate) ReflectionTestUtils.getField(client, "restTemplate")).build();
    }

    @Test
    void activeConsentUsesOriginalBearerAndTrustedEndpoint() {
        server.expect(requestTo("https://auth/fdx/v6/consents/consent"))
                .andExpect(header("Authorization", "Bearer token"))
                .andRespond(withSuccess("{\"id\":\"consent\",\"status\":\"ACTIVE\",\"expirationTime\":\"2099-01-01T00:00:00Z\"}",
                        MediaType.APPLICATION_JSON));
        assertNotNull(client.requireActiveConsent("consent", "Bearer token"));
        server.verify();
    }

    @Test
    void revokedExpiredMalformedOrWrongConsentFailClosed() {
        for (String body : java.util.List.of(
                "{\"id\":\"consent\",\"status\":\"REVOKED\"}",
                "{\"id\":\"consent\",\"status\":\"EXPIRED\"}",
                "{\"id\":\"other\",\"status\":\"ACTIVE\"}",
                "{\"id\":\"consent\",\"status\":\"ACTIVE\",\"expirationTime\":\"2000-01-01T00:00:00Z\"}",
                "{\"id\":\"consent\",\"status\":\"ACTIVE\",\"expirationTime\":\"invalid\"}")) {
            server.reset();
            server.expect(anything()).andRespond(withSuccess(body, MediaType.APPLICATION_JSON));
            assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(FdxResourceException.class,
                    () -> client.requireActiveConsent("consent", "Bearer token")).getStatus());
            server.verify();
        }
    }

    @Test
    void authUnavailableOrRejectingTokenNeverAllowsResourceAccess() {
        for (HttpStatus status : java.util.List.of(HttpStatus.UNAUTHORIZED, HttpStatus.NOT_FOUND, HttpStatus.SERVICE_UNAVAILABLE)) {
            server.reset();
            server.expect(anything()).andRespond(withStatus(status));
            assertThrows(FdxResourceException.class, () -> client.requireActiveConsent("consent", "Bearer token"));
        }
    }
}
