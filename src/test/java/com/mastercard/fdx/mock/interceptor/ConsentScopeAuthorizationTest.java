package com.mastercard.fdx.mock.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mastercard.fdx.mock.config.ApplicationProperties;
import com.mastercard.fdx.mock.exception.FdxResourceException;
import com.mastercard.fdx.mock.service.ConsentStatusClient;
import com.mastercard.fdx.mock.utilities.RemoteJWKSSetHelper;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.Date;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ConsentScopeAuthorizationTest {
    private final AuthorizationInterceptor interceptor = new AuthorizationInterceptor();
    private final ConsentStatusClient consentClient = mock(ConsentStatusClient.class);
    private final com.nimbusds.jose.jwk.RSAKey key;

    ConsentScopeAuthorizationTest() throws Exception {
        key = new RSAKeyGenerator(2048).keyID("test").generate();
    }

    @BeforeEach
    void setup() throws Exception {
        var props = new ApplicationProperties();
        props.setAuthServerBaseUrl("https://issuer");
        props.setAuthServerJwksUriPath("/jwks");
        props.setIssuerUrl("https://issuer");
        var helper = mock(RemoteJWKSSetHelper.class);
        JWKSource<SecurityContext> source = (selector, context) -> selector.select(new com.nimbusds.jose.jwk.JWKSet(key));
        when(helper.getRemoteJWKSource(anyString(), anyString())).thenReturn(source);
        ReflectionTestUtils.setField(interceptor, "appProps", props);
        ReflectionTestUtils.setField(interceptor, "remoteJWKSSetHelper", helper);
        ReflectionTestUtils.setField(interceptor, "consentStatusClient", consentClient);
        ReflectionTestUtils.setField(interceptor, "includedUrls", List.of("/fdx/v6"));
        ReflectionTestUtils.setField(interceptor, "excludedUrls", List.of());
    }

    private MockHttpServletRequest request(String path, String scope, boolean consent) throws Exception {
        var claims = new JWTClaimsSet.Builder().issuer("https://issuer").subject("customer").audience("client")
                .expirationTime(new Date(System.currentTimeMillis() + 60000))
                .claim("scope", scope).claim("account_id", List.of("10001", "20001"));
        if (consent) claims.claim("fdxConsentId", "consent");
        var jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.PS256).type(new JOSEObjectType("at+jwt"))
                .keyID("test").build(), claims.build());
        jwt.sign(new RSASSASigner(key));
        var request = new MockHttpServletRequest("GET", path);
        request.addHeader("Authorization", "Bearer " + jwt.serialize());
        return request;
    }

    private void activeConsent(String cluster) throws Exception {
        when(consentClient.requireActiveConsent(eq("consent"), anyString())).thenReturn(new ObjectMapper().readTree(
                "{\"id\":\"consent\",\"status\":\"ACTIVE\",\"resources\":["
                        + "{\"resourceType\":\"CUSTOMER\",\"resourceId\":\"customer\",\"dataClusters\":[\"CUSTOMER_CONTACT\"]},"
                        + "{\"resourceType\":\"ACCOUNT\",\"resourceId\":\"10001\",\"dataClusters\":[\"" + cluster + "\"]},"
                        + "{\"resourceType\":\"ACCOUNT\",\"resourceId\":\"20001\",\"dataClusters\":[\"" + cluster + "\"]}]}"));
    }

    @Test
    void signedTokenWithoutConsentBindingIsRejected() throws Exception {
        assertThrows(SecurityException.class, () -> interceptor.preHandle(
                request("/fdx/v6/accounts", "fdx:accountbasic:read", false), new MockHttpServletResponse(), new Object()));
        verifyNoInteractions(consentClient);
    }

    @Test
    void clientReadOnlyCustomerTokenIsForbidden() throws Exception {
        assertEquals(403, assertThrows(FdxResourceException.class, () -> interceptor.preHandle(
                request("/fdx/v6/accounts", "client.read", true), new MockHttpServletResponse(), new Object()))
                .getStatus().value());
        verifyNoInteractions(consentClient);
    }

    @Test
    void validBasicScopeAllowsLightweightButNotDetails() throws Exception {
        activeConsent("ACCOUNT_BASIC");
        assertTrue(interceptor.preHandle(request("/fdx/v6/accounts", "fdx:accountbasic:read", true),
                new MockHttpServletResponse(), new Object()));
        var details = request("/fdx/v6/accounts", "fdx:accountbasic:read", true);
        details.addParameter("resultType", "details");
        assertThrows(FdxResourceException.class, () -> interceptor.preHandle(details, new MockHttpServletResponse(), new Object()));
    }

    @Test
    void transactionsRequireTheirOwnScopeAndPersistedGrant() throws Exception {
        assertThrows(FdxResourceException.class, () -> interceptor.preHandle(
                request("/fdx/v6/accounts/10001/transactions", "fdx:accountdetailed:read", true),
                new MockHttpServletResponse(), new Object()));
        activeConsent("ACCOUNT_BASIC");
        assertThrows(FdxResourceException.class, () -> interceptor.preHandle(
                request("/fdx/v6/accounts/10001/transactions", "fdx:transactions:read", true),
                new MockHttpServletResponse(), new Object()));
    }

    @Test
    void supportedRoutesRequireCorrespondingDataCluster() throws Exception {
        for (var entry : java.util.Map.of(
                "/fdx/v6/accounts/10001/payment-networks", "fdx:paymentsupport:read",
                "/fdx/v6/accounts/10001/contact", "fdx:customercontact:read",
                "/fdx/v6/customers", "fdx:customercontact:read",
                "/fdx/v6/customers/current", "fdx:customercontact:read",
                "/fdx/v6/accounts/10001/statements", "fdx:statements:read",
                "/fdx/v6/accounts/10001/statements/statement", "fdx:statements:read").entrySet()) {
            var claimsRequest = request(entry.getKey(), entry.getValue(), true);
            activeConsent(switch (entry.getValue()) {
                case "fdx:paymentsupport:read" -> "PAYMENT_SUPPORT";
                case "fdx:statements:read" -> "STATEMENTS";
                default -> "ACCOUNT_BASIC";
            });
            assertTrue(interceptor.preHandle(claimsRequest, new MockHttpServletResponse(), new Object()));
            assertThrows(FdxResourceException.class, () -> interceptor.preHandle(
                    request(entry.getKey(), "fdx:accountbasic:read", true), new MockHttpServletResponse(), new Object()));
        }
    }

    @Test
    void deprecatedAccountPaymentsScopeRemainsSupported() throws Exception {
        activeConsent("ACCOUNT_PAYMENTS");
        assertTrue(interceptor.preHandle(
                request("/fdx/v6/accounts/10001/payment-networks", "fdx:accountpayments:read", true),
                new MockHttpServletResponse(), new Object()));
    }

    @Test
    void paymentNetworkSubResourcesRequirePaymentSupportScope() throws Exception {
        for (String path : List.of("/fdx/v6/accounts/10001/payment-networks/10001-tok",
                "/fdx/v6/accounts/10001/payment-networks/10001-tok/revocation")) {
            activeConsent("PAYMENT_SUPPORT");
            assertTrue(interceptor.preHandle(request(path, "fdx:paymentsupport:read", true),
                    new MockHttpServletResponse(), new Object()), path);
            activeConsent("ACCOUNT_BASIC");
            assertEquals(403, assertThrows(FdxResourceException.class, () -> interceptor.preHandle(
                    request(path, "fdx:accountbasic:read", true), new MockHttpServletResponse(), new Object()))
                    .getStatus().value(), path);
        }
    }

    @Test
    void asymmetricPerAccountScopesAreAuthorizedPerAccount() throws Exception {
        String consentJson = "{\"id\":\"consent\",\"status\":\"ACTIVE\",\"resources\":["
                + "{\"resourceType\":\"ACCOUNT\",\"resourceId\":\"10001\",\"dataClusters\":[\"TRANSACTIONS\",\"STATEMENTS\"]},"
                + "{\"resourceType\":\"ACCOUNT\",\"resourceId\":\"20001\",\"dataClusters\":[\"TRANSACTIONS\",\"BALANCES\"]}]}";
        when(consentClient.requireActiveConsent(eq("consent"), anyString()))
                .thenReturn(new ObjectMapper().readTree(consentJson));
        // Account 10001 holds STATEMENTS, so its statements endpoint must be allowed even though
        // account 20001 (also bound to the token) does not hold STATEMENTS.
        assertTrue(interceptor.preHandle(
                request("/fdx/v6/accounts/10001/statements", "fdx:statements:read", true),
                new MockHttpServletResponse(), new Object()));
        // Account 20001 does not hold STATEMENTS, so it must still be denied.
        assertThrows(FdxResourceException.class, () -> interceptor.preHandle(
                request("/fdx/v6/accounts/20001/statements", "fdx:statements:read", true),
                new MockHttpServletResponse(), new Object()));
    }

    @Test
    void revokedOrExpiredConsentDeniesAlreadyIssuedJwt() throws Exception {
        when(consentClient.requireActiveConsent(anyString(), anyString()))
                .thenThrow(new FdxResourceException(org.springframework.http.HttpStatus.UNAUTHORIZED,
                        "UNAUTHORIZED", "Active consent required"));
        assertEquals(401, assertThrows(FdxResourceException.class, () -> interceptor.preHandle(
                request("/fdx/v6/accounts", "fdx:accountbasic:read", true), new MockHttpServletResponse(), new Object()))
                .getStatus().value());
    }
}
