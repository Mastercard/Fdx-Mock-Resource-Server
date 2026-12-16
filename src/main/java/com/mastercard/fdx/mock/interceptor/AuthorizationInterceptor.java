package com.mastercard.fdx.mock.interceptor;

import java.net.MalformedURLException;
import java.text.ParseException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Arrays;
import com.fasterxml.jackson.databind.JsonNode;
import com.mastercard.fdx.mock.service.ConsentStatusClient;
import com.mastercard.fdx.mock.exception.FdxResourceException;
import org.springframework.http.HttpStatus;

import com.mastercard.fdx.mock.utilities.RemoteJWKSSetHelper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import com.mastercard.fdx.mock.config.ApplicationProperties;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.BadJOSEException;
import com.nimbusds.jose.proc.DefaultJOSEObjectTypeVerifier;
import com.nimbusds.jose.proc.JWSVerificationKeySelector;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.proc.DefaultJWTClaimsVerifier;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;
import com.nimbusds.jwt.proc.JWTClaimsSetVerifier;
import com.nimbusds.oauth2.sdk.token.BearerAccessToken;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
public class AuthorizationInterceptor implements HandlerInterceptor{

	  @Autowired
	  ApplicationProperties appProps;

	    @Autowired
	    private RemoteJWKSSetHelper remoteJWKSSetHelper;

        @Autowired
        private ConsentStatusClient consentStatusClient;
	    

	    @Value("#{'${intercept.res.server.included.urls}'.split(',')}")
	    private List<String> includedUrls;

	    @Value("#{'${intercept.res.server.excluded.urls}'.split(',')}")
	    private List<String> excludedUrls;

		/**
		 * Below method will intercept the request and validate whether for this API call,
		 * validation needs to be performed based on OAuth token received.
		 * @param req
		 * @param response
		 * @param handler
		 * @return
		 */
		@Override
	    public boolean preHandle(HttpServletRequest req, HttpServletResponse response, Object handler) {
	        if (!ignoreRequest(req.getRequestURI())) {
	            validateAuthorization(req);
	        }
	        log.debug("Request allowed for Processing:- {} {} ", req.getMethod(), req.getRequestURI());
	        return true;
	    }

	    private void validateAuthorization(HttpServletRequest req) {
	            try {
	                String authorisation = req.getHeader(HttpHeaders.AUTHORIZATION);
	                BearerAccessToken authToken = BearerAccessToken.parse(authorisation);

	                JWTClaimsSetVerifier<SecurityContext> claimsVerifier = new DefaultJWTClaimsVerifier<>(
	                        new JWTClaimsSet.Builder()
	                                .issuer(appProps.getIssuerUrl())
	                                .build(),
	                        // names of required claims
	                        new HashSet<>(List.of("exp", "sub", "aud", "fdxConsentId"))
	                );
					String jwksUrl = appProps.getAuthServerBaseUrl() + appProps.getAuthServerJwksUriPath();
	                JWKSource<SecurityContext> keySource = remoteJWKSSetHelper.getRemoteJWKSource(jwksUrl, "");
	                JWSVerificationKeySelector<SecurityContext> keySelector = new JWSVerificationKeySelector<>(JWSAlgorithm.PS256, keySource);

	                DefaultJWTProcessor<SecurityContext> jwtProcessor = new DefaultJWTProcessor<>();
	                jwtProcessor.setJWSTypeVerifier(new DefaultJOSEObjectTypeVerifier<>(JOSEObjectType.JWT, new JOSEObjectType("at+jwt")));
	                jwtProcessor.setJWTClaimsSetVerifier(claimsVerifier);
	                jwtProcessor.setJWSKeySelector(keySelector);
	                JWTClaimsSet claims = jwtProcessor.process(authToken.getValue(), null);
                    String consentId = claims.getStringClaim("fdxConsentId");
                    if (!StringUtils.hasText(consentId)) {
                        throw new SecurityException("Consent binding is required");
                    }
                    Object scopeClaim = claims.getClaim("scope");
                    Set<String> scopes = new HashSet<>();
                    if (scopeClaim instanceof String scope) {
                        scopes.addAll(Arrays.asList(scope.split("\\s+")));
                    } else if (scopeClaim instanceof List<?>) {
                        scopes.addAll(claims.getStringListClaim("scope"));
                    } else if (scopeClaim != null) {
                        throw new SecurityException("Invalid scope claim");
                    }
                    requireScopes(req, scopes);
                    JsonNode consent = consentStatusClient.requireActiveConsent(consentId, authorisation);
                    Set<String> consentScopes = new HashSet<>();
                    List<String> accountIds = claims.getStringListClaim("account_id");
                    if (accountIds == null || accountIds.isEmpty()) {
                        throw new SecurityException("Account binding is required");
                    }
                    Set<String> authorizedAccounts = new HashSet<>();
                    Map<String, Set<String>> accountClusterScopes = new HashMap<>();
                    Set<String> accountScopes = null;
                    String requestedAccountId = extractAccountId(req.getRequestURI());
                    for (JsonNode entry : consent.path("resources")) {
                        Set<String> resourceScopes = new HashSet<>();
                        for (JsonNode cluster : entry.path("dataClusters")) {
                            String mapped = scopeForCluster(cluster.asText());
                            if (mapped != null) resourceScopes.add(mapped);
                        }
                        String resourceType = entry.path("resourceType").asText();
                        String resourceId = entry.path("resourceId").asText();
                        if ("ACCOUNT".equals(resourceType) && accountIds.contains(resourceId)) {
                            authorizedAccounts.add(resourceId);
                            accountClusterScopes.put(resourceId, resourceScopes);
                            // Per-account (per-resource) authorization: when a specific account is
                            // addressed (/accounts/{id}/...), authorize against that account's own
                            // clusters only. For the account-list endpoint take the union across all
                            // consented accounts. Never intersect across accounts - that would strip
                            // a scope one account legitimately holds (e.g. STATEMENTS on account A but
                            // not account B), wrongly returning 403 for A's statements.
                            if (requestedAccountId == null || requestedAccountId.equals(resourceId)) {
                                if (accountScopes == null) accountScopes = new HashSet<>(resourceScopes);
                                else accountScopes.addAll(resourceScopes);
                            }
                        } else if ("CUSTOMER".equals(resourceType)
                                && claims.getSubject().equals(resourceId)) {
                            consentScopes.addAll(resourceScopes);
                        }
                    }
                    if (!authorizedAccounts.containsAll(accountIds)) {
                        throw new SecurityException("Account binding no longer matches consent");
                    }
                    // Per-account effective scopes = token scopes ∩ (that account's own consented
                    // clusters ∪ customer-level clusters). Exposed so ScopedAccountResponseAdvice can
                    // redact each account in a list projection by its own grant rather than by the
                    // union across all consented accounts (which would over-expose fields an account
                    // did not consent to).
                    Set<String> tokenScopes = new HashSet<>(scopes);
                    Set<String> customerScopes = new HashSet<>(consentScopes);
                    Map<String, Set<String>> perAccountScopes = new HashMap<>();
                    for (Map.Entry<String, Set<String>> accountEntry : accountClusterScopes.entrySet()) {
                        Set<String> effective = new HashSet<>(accountEntry.getValue());
                        effective.addAll(customerScopes);
                        effective.retainAll(tokenScopes);
                        perAccountScopes.put(accountEntry.getKey(), Set.copyOf(effective));
                    }
                    req.setAttribute("fdx.authorizedAccountScopes", Map.copyOf(perAccountScopes));
                    if (accountScopes != null) consentScopes.addAll(accountScopes);
                    // Both the token and the current persisted grant must authorize the route.
                    scopes.retainAll(consentScopes);
                    requireScopes(req, scopes);
                    req.setAttribute("fdx.authorizedScopes", Set.copyOf(scopes));
	                
	            } catch (com.nimbusds.oauth2.sdk.ParseException | MalformedURLException | BadJOSEException | ParseException
	                     | JOSEException ex) {
	                log.error("FI-Tracker-id/x-fapi-interaction-id: {} , Request failed while validating authorization",
							req.getHeader(FdxApiInteractionIdInterceptor.INTERACTION_ID_HEADER));
	                throwSecurityException(
	                        "Request validation failed. Either authorization code is blank or invalid.", ex);
	            }
        }

        private static String extractAccountId(String uri) {
            int idx = uri.indexOf("/accounts/");
            if (idx < 0) {
                return null;
            }
            String rest = uri.substring(idx + "/accounts/".length());
            int slash = rest.indexOf('/');
            String accountId = slash >= 0 ? rest.substring(0, slash) : rest;
            return accountId.isEmpty() ? null : accountId;
        }

        private static String scopeForCluster(String cluster) {
            // Mirrors the auth server's FdxDataCluster enum. Keep in sync: every
            // v6.5 data cluster must map to its scope so consent-derived scopes are
            // correctly resolved for the account being accessed.
            return switch (cluster) {
                case "ACCOUNT_BASIC" -> "fdx:accountbasic:read";
                case "ACCOUNT_DETAILED" -> "fdx:accountdetailed:read";
                case "ACCOUNT_PAYMENTS" -> "fdx:accountpayments:read";
                case "BALANCES" -> "fdx:balances:read";
                case "BILLS" -> "fdx:bills:read";
                case "CUSTOMER_CONTACT" -> "fdx:customercontact:read";
                case "CUSTOMER_PERSONAL" -> "fdx:customerpersonal:read";
                case "IMAGES" -> "fdx:images:read";
                case "INVESTMENTS" -> "fdx:investments:read";
                case "NOTIFICATIONS" -> "fdx:notifications:subscribe";
                case "PAYMENT_SUPPORT" -> "fdx:paymentsupport:read";
                case "REWARDS" -> "fdx:rewards:read";
                case "SCHEDULED_PAYMENTS" -> "fdx:scheduledpayments:read";
                case "SOCIAL_SECURITY_NUMBER" -> "fdx:socialsecurity:read";
                case "STATEMENTS" -> "fdx:statements:read";
                case "TAX" -> "fdx:tax:read";
                case "TERMS_AND_CONDITIONS" -> "fdx:termsconditions:read";
                case "TRANSACTIONS" -> "fdx:transactions:read";
                case "TRANSFERS" -> "fdx:transfers:read";
                default -> null;
            };
        }

        private static void requireScopes(HttpServletRequest request, Set<String> scopes) {
            String path = request.getRequestURI();
            boolean allowed;
            if (path.endsWith("/contact") || path.contains("/fdx/v6/customers")) {
                allowed = scopes.contains("fdx:customercontact:read") || scopes.contains("fdx:customerpersonal:read");
            } else if (path.contains("/payment-networks")) {
                allowed = scopes.contains("fdx:paymentsupport:read") || scopes.contains("fdx:accountpayments:read");
            } else if (path.contains("/statements")) {
                allowed = scopes.contains("fdx:statements:read");
            } else if (path.endsWith("/transactions")) {
                allowed = scopes.contains("fdx:transactions:read");
            } else if (path.endsWith("/accounts") && "details".equals(request.getParameter("resultType"))) {
                allowed = scopes.contains("fdx:accountdetailed:read");
            } else {
                allowed = scopes.contains("fdx:accountbasic:read") || scopes.contains("fdx:accountdetailed:read");
            }
            if (!allowed) {
                throw new FdxResourceException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Insufficient scope for requested data");
            }
        }
	    private boolean ignoreRequest(String url) {
	        if (!isIncluded(url))
	            return true;

	        for (String excludeUrl : excludedUrls) {//NOSONAR
	            if (StringUtils.hasText(excludeUrl) && url.startsWith(excludeUrl))
	                return true;
	        }
	        return false;
	    }

	    private boolean isIncluded(String url) {
	        for (String includeUrl : includedUrls) {//NOSONAR
	            if (StringUtils.hasText(includeUrl) && url.startsWith(includeUrl))
	                return true;
	        }
	        return false;
	    }

	    public static void throwSecurityException(String errMsg, Throwable ex) {
	        log.error(errMsg, ex);
	        throw new SecurityException(errMsg);
	    }

}
