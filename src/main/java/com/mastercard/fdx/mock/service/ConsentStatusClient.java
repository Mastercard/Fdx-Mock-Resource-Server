package com.mastercard.fdx.mock.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.mastercard.fdx.mock.config.ApplicationProperties;
import com.mastercard.fdx.mock.exception.FdxResourceException;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Duration;
import java.time.Instant;

@Service
@lombok.extern.slf4j.Slf4j
public class ConsentStatusClient {
    private final RestTemplate restTemplate;
    private final ApplicationProperties properties;

    public ConsentStatusClient(RestTemplateBuilder builder, ApplicationProperties properties) {
        this.restTemplate = builder.connectTimeout(Duration.ofSeconds(3))
                .readTimeout(Duration.ofSeconds(3)).build();
        this.properties = properties;
    }

    public JsonNode requireActiveConsent(String consentId, String authorization) {
        var uri = UriComponentsBuilder.fromUriString(properties.getAuthServerBaseUrl())
                .pathSegment("fdx", "v6", "consents", consentId).build().encode().toUri();
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.AUTHORIZATION, authorization);
        headers.set("x-fapi-interaction-id", java.util.UUID.randomUUID().toString());
        JsonNode consent;
        try {
            consent = restTemplate.exchange(uri, HttpMethod.GET, new HttpEntity<>(headers), JsonNode.class).getBody();
        } catch (RestClientException ex) {
            // Never permit data access when the authoritative consent check is unavailable.
            log.warn("Authoritative consent check failed: {}", ex.getClass().getSimpleName());
            throw unauthorized();
        }
        if (consent == null || !consentId.equals(consent.path("id").asText())
                || !"ACTIVE".equals(consent.path("status").asText())) {
            log.warn("Authoritative consent is absent, mismatched or inactive");
            throw unauthorized();
        }
        if (consent.hasNonNull("expirationTime")) {
            try {
                if (!Instant.parse(consent.get("expirationTime").asText()).isAfter(Instant.now())) {
                    throw unauthorized();
                }
            } catch (java.time.format.DateTimeParseException ex) {
                log.warn("Authoritative consent expiration could not be parsed");
                throw unauthorized();
            }
        }
        return consent;
    }

    private static FdxResourceException unauthorized() {
        return new FdxResourceException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED",
                "A valid active consent is required");
    }
}
