package com.mastercard.fdx.mock.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Base64;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import com.mastercard.fdx.mock.entity.AccountContact;
import com.mastercard.fdx.mock.repository.AccountsRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Exercise the real controllers, service, seeded database and Jackson serialization.
// Signature verification is separately covered by AuthorizationInterceptorTest and the live OAuth flow.
@SpringBootTest(properties = {"intercept.res.server.included.urls=/signature-tested-separately",
        "spring.jpa.show-sql=false", "spring.jpa.properties.hibernate.format_sql=false"})
@AutoConfigureMockMvc
class AccountResourceContractTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired AccountsRepository accountsRepository;

    private static final String AUTHORIZATION = "Bearer header." + Base64.getUrlEncoder().withoutPadding()
            .encodeToString("{\"account_id\":[\"10001\",\"20001\",\"3746272\",\"5326884\"]}"
                    .getBytes(StandardCharsets.UTF_8)) + ".signature";

    // The interceptor is disabled in this slice (scopes are signature-tested separately), so the
    // scope attribute is supplied directly to exercise the full, un-redacted serialization. The
    // ScopedAccountResponseAdvice fail-closes when this attribute is absent on an /fdx/v6 response.
    private static final Set<String> ALL_FDX_SCOPES = Set.of(
            "fdx:accountbasic:read", "fdx:accountdetailed:read", "fdx:investments:read",
            "fdx:customercontact:read", "fdx:customerpersonal:read", "fdx:socialsecurity:read",
            "fdx:transactions:read", "fdx:paymentsupport:read", "fdx:statements:read");

    private MockHttpServletRequestBuilder request(String path) {
        return get(path).header("Authorization", AUTHORIZATION)
                .header("x-fapi-interaction-id", UUID.randomUUID().toString())
                .requestAttr("fdx.authorizedScopes", ALL_FDX_SCOPES);
    }

    private JsonNode json(MvcResult result) throws Exception {
        return mapper.readTree(result.getResponse().getContentAsString());
    }

    @Test
    void allSeededProfilesRemainAvailable() {
        assertEquals(11, accountsRepository.count());
        for (var account : accountsRepository.findListOfAccounts()) {
            assertTrue(Set.of("CHECKING", "SAVINGS", "LOAN", "BROKERAGEPRODUCT", "HOMELINEOFCREDIT")
                    .contains(account.getAccountType()), account.getAccountType());
        }
    }

    @Test
    void contactsRetainRegionAndExcludeInternalAndLegacyFields() throws Exception {
        mvc.perform(request("/fdx/v6/accounts/10001/contact")).andExpect(status().isOk())
                .andExpect(jsonPath("$.addresses[0].region").value("IL"))
                .andExpect(jsonPath("$.addresses[0].postalCode").value("60614"))
                .andExpect(jsonPath("$.addresses[0].state").doesNotExist())
                .andExpect(jsonPath("$.addresses[0].zip").doesNotExist())
                .andExpect(jsonPath("$.accountId").doesNotExist())
                .andExpect(jsonPath("$.errorCode").doesNotExist());
    }

    @Test
    void contactUsesV65TelephoneNetworkPrimaryFlagsAndHolderType() throws Exception {
        JsonNode body = json(mvc.perform(request("/fdx/v6/accounts/10001/contact"))
                .andExpect(status().isOk()).andReturn());
        Set<String> purposes = Set.of("BOTH", "BUSINESS", "FAX", "HOME", "PERSONAL");
        Set<String> networks = Set.of("CELLULAR", "LANDLINE", "PAGER", "SATELLITE", "VOIP");
        for (JsonNode phone : body.path("telephones")) {
            assertTrue(purposes.contains(phone.path("type").asText()), "deprecated/unknown type " + phone);
            assertTrue(!phone.has("network") || networks.contains(phone.path("network").asText()), phone.toString());
            assertFalse(phone.has("primary") && !phone.path("primary").isBoolean(), phone.toString());
        }
        assertEquals("CELLULAR", body.path("telephones").get(1).path("network").asText());
        assertEquals("PERSONAL", body.path("telephones").get(1).path("type").asText());
        assertTrue(body.path("telephones").get(0).path("primary").asBoolean());
        assertFalse(body.path("telephones").get(1).has("primary"));
        assertTrue(body.path("addresses").get(0).path("primary").asBoolean());
        assertFalse(body.path("addresses").get(1).has("primary"));
        Set<String> addressTypes = Set.of("BUSINESS", "DELIVERY", "HOME", "MAILING");
        for (JsonNode address : body.path("addresses")) {
            assertTrue(addressTypes.contains(address.path("type").asText()), address.toString());
        }
        for (JsonNode holder : body.path("holders")) {
            assertEquals("CONSUMER", holder.path("type").asText());
            assertFalse(holder.path("relationship").asText().isEmpty());
        }
    }

    @Test
    void contactSeedRejectsValuesOutsideTheV65Enums() {
        String nonSpecAddressType = "{\"addresses\":[{\"type\":\"MAIN\"}]}";
        String unknownRelationship = "{\"holders\":[{\"relationship\":\"COUSIN\"}]}";
        String unknownNetwork = "{\"telephones\":[{\"network\":\"PIGEON\"}]}";
        for (String json : new String[]{nonSpecAddressType, unknownRelationship, unknownNetwork}) {
            assertThrows(Exception.class,
                    () -> mapper.readValue(json, AccountContact.class), json);
        }
    }

    @Test
    void lightweightContainsOnlyDescriptorFieldsAndFilteringIsWithinConsent() throws Exception {
        JsonNode body = json(mvc.perform(request("/fdx/v6/accounts")
                .param("accountIds", "10001,20001,unknown")).andExpect(status().isOk()).andReturn());
        assertEquals(2, body.path("page").path("totalElements").asInt());
        assertFalse(body.has("links"));
        assertFalse(body.path("page").has("total"));
        Set<String> allowed = Set.of("accountCategory", "accountId", "parentAccountId", "accountType",
                "accountNumber", "accountNumberDisplay", "productName", "nickname", "status", "description",
                "accountOpenDate", "accountCloseDate", "currency");
        for (JsonNode account : body.path("accounts")) {
            account.fieldNames().forEachRemaining(name -> assertTrue(allowed.contains(name), name));
            assertTrue(Set.of("10001", "20001").contains(account.path("accountId").asText()));
            assertEquals("USD", account.path("currency").path("currencyCode").asText());
        }
    }

    @Test
    void contactFailsClosedWhenAuthorizedScopesAbsent() throws Exception {
        // No fdx.authorizedScopes attribute (e.g. /fdx/v6 not covered by the interceptor config in
        // some environment) -> the advice must fail closed and strip scope-gated contact fields
        // rather than silently returning them.
        JsonNode body = json(mvc.perform(get("/fdx/v6/accounts/10001/contact")
                .header("Authorization", AUTHORIZATION)
                .header("x-fapi-interaction-id", UUID.randomUUID().toString()))
                .andExpect(status().isOk()).andReturn());
        assertTrue(body.path("emails").isMissingNode(), "emails must be redacted when scopes are unresolved");
        assertTrue(body.path("addresses").isMissingNode(), "addresses must be redacted when scopes are unresolved");
        assertTrue(body.path("telephones").isMissingNode(), "telephones must be redacted when scopes are unresolved");
    }

    @Test
    void listProjectionRedactsEachAccountByItsOwnScopes() throws Exception {
        // The union grant authorizes detailed data, but account 10001's own per-account grant does
        // not. The list projection must redact 10001 to the lightweight descriptor (no balance),
        // proving redaction is per-account rather than by the union scope set.
        JsonNode body = json(mvc.perform(get("/fdx/v6/accounts").param("resultType", "details")
                .header("Authorization", AUTHORIZATION)
                .header("x-fapi-interaction-id", UUID.randomUUID().toString())
                .requestAttr("fdx.authorizedScopes", Set.of("fdx:accountbasic:read", "fdx:accountdetailed:read"))
                .requestAttr("fdx.authorizedAccountScopes", Map.of(
                        "10001", Set.of("fdx:accountbasic:read"),
                        "20001", Set.of("fdx:accountbasic:read", "fdx:accountdetailed:read"))))
                .andExpect(status().isOk()).andReturn());
        JsonNode basicOnly = null;
        for (JsonNode account : body.path("accounts")) {
            if ("10001".equals(account.path("accountId").asText())) basicOnly = account;
        }
        assertNotNull(basicOnly, "account 10001 must be present in the list");
        assertTrue(basicOnly.path("currentBalance").isMissingNode(),
                "10001 holds only accountbasic per-account, so detailed fields must be redacted despite the detailed union");
    }

    @Test
    void detailsIncludeFullPersistedSubtypesAndMatchSingleAccount() throws Exception {
        JsonNode accounts = json(mvc.perform(request("/fdx/v6/accounts").param("resultType", "details"))
                .andExpect(status().isOk()).andReturn()).path("accounts");
        assertEquals(4, accounts.size());
        for (JsonNode account : accounts) {
            JsonNode single = json(mvc.perform(request("/fdx/v6/accounts/" + account.path("accountId").asText()))
                    .andExpect(status().isOk()).andReturn());
            assertEquals(single, account);
            assertTrue(account.path("balanceAsOf").isTextual());
            assertFalse(account.has("errorCode"));
            assertFalse(account.has("errorMessage"));
            switch (account.path("accountCategory").asText()) {
                case "DEPOSIT_ACCOUNT" -> {
                    assertEquals(4984.46, account.path("availableBalance").asDouble());
                    assertEquals("2020-11-09", account.path("maturityDate").asText());
                    assertEquals("2020-11-09", account.path("lastActivityDate").asText());
                }
                case "LOAN_ACCOUNT" -> {
                    assertEquals(30, account.path("loanTerm").asInt());
                    assertEquals("2017-12-01", account.path("nextPaymentDate").asText());
                    assertTrue(account.has("totalNumberOfPayments"));
                    assertFalse(account.has("totalDoubleOfPayments"));
                }
                case "LOC_ACCOUNT" -> {
                    assertEquals(200000, account.path("creditLine").asInt());
                    assertEquals("2018-08-01", account.path("nextPaymentDate").asText());
                }
                case "INVESTMENT_ACCOUNT" -> {
                    assertEquals("BROKERAGEPRODUCT", account.path("accountType").asText());
                    assertEquals(3, account.path("holdings").size());
                    for (JsonNode holding : account.path("holdings")) {
                        assertTrue(holding.path("holdingId").isTextual());
                        assertEquals("46625H100", holding.path("securityIds").get(0).path("id").asText());
                        assertEquals("2019-07-09", holding.path("currentUnitPriceDate").asText());
                        assertFalse(holding.has("holding_id"));
                        assertFalse(holding.has("investmentAccountId"));
                    }
                }
                default -> fail("Unexpected mock subtype");
            }
        }
    }

    @Test
    void accountsAndTransactionsTraverseWithoutDuplicatesAndRetainFilters() throws Exception {
        for (String collection : new String[]{"accounts", "transactions"}) {
            String path = collection.equals("accounts") ? "/fdx/v6/accounts?resultType=details&limit=1"
                    : "/fdx/v6/accounts/10001/transactions?startDate=2019-01-01&endDate=2019-12-31&limit=1";
            Set<String> ids = new HashSet<>();
            int total = 0;
            while (path != null) {
                JsonNode body = json(mvc.perform(request(path)).andExpect(status().isOk()).andReturn());
                total = body.path("page").path("totalElements").asInt();
                for (JsonNode item : body.path(collection)) {
                    assertTrue(ids.add(item.path(collection.equals("accounts") ? "accountId" : "transactionId").asText()));
                }
                path = body.path("links").path("next").path("href").isTextual()
                        ? body.path("links").path("next").path("href").asText() : null;
                if (path != null) {
                    assertTrue(path.contains("pageKey="));
                    assertTrue(path.contains(collection.equals("accounts") ? "resultType=details" : "startDate=2019-01-01"));
                }
                assertTrue(ids.size() <= total);
            }
            assertEquals(4, total);
            assertEquals(total, ids.size());
        }
    }

    @Test
    void datesAreInclusiveUtcAndTimeParametersAreDateOnlyAliases() throws Exception {
        JsonNode dates = json(mvc.perform(request("/fdx/v6/accounts/10001/transactions")
                .param("startDate", "2019-02-26").param("endDate", "2019-02-26"))
                .andExpect(status().isOk()).andReturn());
        assertEquals(2, dates.path("transactions").size());
        JsonNode times = json(mvc.perform(request("/fdx/v6/accounts/10001/transactions")
                .param("startTime", "2019-02-26").param("endTime", "2019-02-26"))
                .andExpect(status().isOk()).andReturn());
        assertEquals(dates, times);
        for (JsonNode item : times.path("transactions")) {
            assertTrue(item.path("postedTimestamp").asText().startsWith("2019-02-26T"));
            assertTrue(item.path("postedTimestamp").asText().endsWith("Z"));
        }
    }

    @Test
    void deprecatedAccountDateParametersAreValidatedButDoNotFilterAccounts() throws Exception {
        JsonNode baseline = json(mvc.perform(request("/fdx/v6/accounts")).andExpect(status().isOk()).andReturn());
        assertEquals(baseline, json(mvc.perform(request("/fdx/v6/accounts")
                .param("startDate", "2025-01-01").param("endDate", "2025-01-01"))
                .andExpect(status().isOk()).andReturn()));
        assertEquals(baseline, json(mvc.perform(request("/fdx/v6/accounts")
                .param("startTime", "2025-01-01", "2025-02-01").param("endTime", "2025-03-01"))
                .andExpect(status().isOk()).andReturn()));
        mvc.perform(request("/fdx/v6/accounts").param("startDate", "2025-01-01"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("703"));
        mvc.perform(request("/fdx/v6/accounts").param("startDate", "2025-02-01").param("endDate", "2025-01-01"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("703"));
        mvc.perform(request("/fdx/v6/accounts").param("startTime", "2025-01-01").param("endDate", "2025-01-02"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("703"));
        mvc.perform(request("/fdx/v6/accounts").param("startTime", "2025-01-01T00:00:00Z")
                .param("endTime", "2025-01-02"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("702"))
                .andExpect(jsonPath("$.errorCode").doesNotExist());
        mvc.perform(request("/fdx/v6/accounts").param("startDate", "2025-02-30").param("endDate", "2025-03-01"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("702"));
    }

    @Test
    void invalidQueriesUseFdxCodesAndStatuses() throws Exception {
        mvc.perform(request("/fdx/v6/accounts/10001/transactions")
                .param("startTime", "2019-01-01T00:00:00Z").param("endTime", "2019-01-02"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("702"));
        mvc.perform(request("/fdx/v6/accounts/10001/transactions")
                .param("startDate", "2019-02-30").param("endDate", "2019-03-01"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("702"));
        mvc.perform(request("/fdx/v6/accounts/10001/transactions").param("startDate", "2019-01-01"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("703"));
        mvc.perform(request("/fdx/v6/accounts/10001/statements")
                .param("startDate", "2025-01-01").param("endDate", "2024-01-01"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("703"));
        mvc.perform(request("/fdx/v6/accounts/10001/transactions")
                .param("startDate", "2019-01-01").param("endDate", "2019-02-01")
                .param("startTime", "2019-01-01").param("endTime", "2019-02-01"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("703"));
        mvc.perform(request("/fdx/v6/accounts").param("limit", "not-an-integer"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("400"));
        mvc.perform(request("/fdx/v6/accounts").param("pageKey", "invalid"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("400"));
        mvc.perform(request("/fdx/v6/accounts").param("resultType", "DETAILS"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("400"));
    }

    @Test
    void statementsHavePdfLinksAndRespectDatesAndAccountOwnership() throws Exception {
        JsonNode statements = json(mvc.perform(request("/fdx/v6/accounts/10001/statements"))
                .andExpect(status().isOk()).andReturn()).path("statements");
        assertEquals(1, statements.size());
        JsonNode statement = statements.get(0);
        LocalDate.parse(statement.path("statementDate").asText());
        String href = statement.path("links").get(0).path("href").asText();
        assertEquals("/fdx/v6/accounts/10001/statements/40004", href);
        assertEquals("application/pdf", statement.path("links").get(0).path("types").get(0).asText());
        assertFalse(statement.has("file"));
        mvc.perform(request(href).accept(MediaType.APPLICATION_PDF)).andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(result -> assertTrue(new String(result.getResponse().getContentAsByteArray(),
                        StandardCharsets.ISO_8859_1).startsWith("%PDF")));
        mvc.perform(request("/fdx/v6/accounts/20001/statements/40004").accept(MediaType.APPLICATION_PDF))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("1104"))
                .andExpect(jsonPath("$.errorMessage").doesNotExist());
        mvc.perform(request("/fdx/v6/accounts/10001/statements").param("startTime", "2000-01-01")
                .param("endTime", "2000-01-01")).andExpect(status().isOk())
                .andExpect(jsonPath("$.statements").isEmpty()).andExpect(jsonPath("$.page.totalElements").value(0));
    }

    @ParameterizedTest
    @ValueSource(strings = {"application/json", "image/png", "application/pdf;q=0", "application/pdf;q=0,*/*;q=1",
            "application/*;q=0", "*/*;q=0"})
    void pdfNegotiationReturnsStandard406(String accept) throws Exception {
        mvc.perform(request("/fdx/v6/accounts/10001/statements/40004").header("Accept", accept))
                .andExpect(status().isNotAcceptable()).andExpect(jsonPath("$.code").value("1203"))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));
    }

    @Test
    void pdfAcceptDoesNotTurnAuthenticationOrQueryErrorsInto406() throws Exception {
        mvc.perform(get("/fdx/v6/accounts/10001/statements/40004")
                .header("x-fapi-interaction-id", UUID.randomUUID().toString()).accept(MediaType.APPLICATION_PDF))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));
        mvc.perform(request("/fdx/v6/accounts").param("limit", "not-an-integer").accept(MediaType.APPLICATION_PDF))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("400"))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));
    }

    @Test
    void paymentNetworksUseSchemaFieldsAndV65Filters() throws Exception {
        mvc.perform(request("/fdx/v6/accounts/10001/payment-networks")
                .param("bankIdType", "US_ABA_NUMBER").param("paymentNetworkTypes", "US_ACH")
                .param("identifierTypes", "ACCOUNT_NUMBER"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.paymentNetworks[0].type").value("US_ACH"))
                .andExpect(jsonPath("$.paymentNetworks[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$.paymentNetworks[0].bankIdType").value("US_ABA_NUMBER"))
                .andExpect(jsonPath("$.paymentNetworks[0].transferLimits.out.transaction.maxOccurrence").doesNotExist())
                .andExpect(jsonPath("$.paymentNetworks[0].transferLimits.out.transaction.remainingOccurrence").doesNotExist())
                .andExpect(jsonPath("$.paymentNetworks[0].accountId").doesNotExist());
        mvc.perform(request("/fdx/v6/accounts/10001/payment-networks").param("bankIdType", "BIC"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.paymentNetworks[0].type").value("SWIFT_WIRE"));
        mvc.perform(request("/fdx/v6/accounts/10001/payment-networks").param("paymentNetworkTypes", "US_ACH")
                .param("identifierTypes", "IBAN"))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("422"));
    }

    @Test
    void paymentNetworksExposeV65FieldsAndDefaultToDomesticBankIds() throws Exception {
        JsonNode body = json(mvc.perform(request("/fdx/v6/accounts/10001/payment-networks"))
                .andExpect(status().isOk()).andReturn());
        Set<String> types = new HashSet<>();
        for (JsonNode network : body.path("paymentNetworks")) {
            types.add(network.path("type").asText() + "/" + network.path("identifierType").asText());
            assertNotEquals("BIC", network.path("bankIdType").asText(), "omitted bankIdType defaults to domestic");
        }
        assertEquals(Set.of("US_ACH/ACCOUNT_NUMBER", "US_ACH/TOKENIZED_ACCOUNT_NUMBER",
                "US_RTP/TOKENIZED_ACCOUNT_NUMBER"), types);
        JsonNode ach = body.path("paymentNetworks").get(0);
        assertFalse(ach.has("supportsRequestForPayment"), "unset optional booleans must be omitted, not false");
        assertFalse(ach.path("transferLimits").path("out").path("month").has("maxOccurrence"),
                "unset optional numbers must be omitted, not 0");

        JsonNode tok = json(mvc.perform(request("/fdx/v6/accounts/10001/payment-networks/10001-tok"))
                .andExpect(status().isOk()).andReturn());
        assertEquals(2, tok.path("paymentNetworks").size());
        assertFalse(tok.has("page"));
        JsonNode rtp = tok.path("paymentNetworks").get(1);
        assertEquals("US_RTP", rtp.path("type").asText());
        assertTrue(rtp.path("supportsRequestForPayment").asBoolean());
        assertEquals(1000000, rtp.path("transferLimits").path("in").path("transaction").path("transferMaxAmount").asInt());

        JsonNode swift = json(mvc.perform(request("/fdx/v6/accounts/10001/payment-networks")
                .param("bankIdType", "BIC").param("identifierTypes", "IBAN")).andExpect(status().isOk()).andReturn());
        assertEquals("US64SVBKUS6S3300958879", swift.path("paymentNetworks").get(0).path("identifier").asText());

        mvc.perform(request("/fdx/v6/accounts/10001/payment-networks/unknown"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("1107"));
    }

    @Test
    void revokingPaymentNetworkIdentifierRecordsLifecycleEventAndRejectsRepeat() throws Exception {
        String path = "/fdx/v6/accounts/10001/payment-networks/10001-swift/revocation";
        mvc.perform(put(path).header("Authorization", AUTHORIZATION)
                .header("x-fapi-interaction-id", UUID.randomUUID().toString())
                .requestAttr("fdx.authorizedScopes", ALL_FDX_SCOPES).contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"OTHER\",\"initiator\":\"DATA_RECIPIENT\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("401"));
        mvc.perform(put(path).header("Authorization", AUTHORIZATION)
                .header("x-fapi-interaction-id", UUID.randomUUID().toString())
                .requestAttr("fdx.authorizedScopes", ALL_FDX_SCOPES).contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"SECURITY_EVENT\",\"initiator\":\"DATA_RECIPIENT\"}"))
                .andExpect(status().isNoContent()).andExpect(header().exists("x-fapi-interaction-id"));

        JsonNode events = json(mvc.perform(request(path)).andExpect(status().isOk()).andReturn());
        JsonNode event = events.path("events").get(0);
        assertEquals(1, events.path("events").size());
        assertEquals("REVOKED", event.path("status").asText());
        assertEquals("SECURITY_EVENT", event.path("reason").asText());
        assertEquals("DATA_RECIPIENT", event.path("initiator").asText());
        assertEquals("SWIFT_WIRE", event.path("paymentNetworkType").asText());
        assertTrue(event.path("updatedTime").asText().matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\.\\d{3}Z"),
                event.toString());
        assertFalse(event.has("accountId") || event.has("paymentNetworkId") || event.has("id"));

        mvc.perform(request("/fdx/v6/accounts/10001/payment-networks/10001-swift"))
                .andExpect(jsonPath("$.paymentNetworks[0].status").value("REVOKED"));
        mvc.perform(put(path).header("Authorization", AUTHORIZATION)
                .header("x-fapi-interaction-id", UUID.randomUUID().toString())
                .requestAttr("fdx.authorizedScopes", ALL_FDX_SCOPES).contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"USER_ACTION\",\"initiator\":\"INDIVIDUAL\"}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("409"));
    }

    @Test
    void everyRelatedEndpointConcealsUnconsentedAccountsWithStandard404() throws Exception {
        for (String suffix : new String[]{"", "/contact", "/transactions", "/statements", "/payment-networks"}) {
            mvc.perform(request("/fdx/v6/accounts/not-consented" + suffix))
                    .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("701"))
                    .andExpect(jsonPath("$.errorCode").doesNotExist());
        }
    }

    @Test
    void investmentTransactionsPreserveNumericSubtypeFieldsAndStringCategory() throws Exception {
        mvc.perform(request("/fdx/v6/accounts/3746272/transactions")).andExpect(status().isOk())
                .andExpect(jsonPath("$.transactions[0].accountCategory").value("INVESTMENT_ACCOUNT"))
                .andExpect(jsonPath("$.transactions[0].transactionType").value("PURCHASED"))
                .andExpect(jsonPath("$.transactions[0].units").value(10))
                .andExpect(jsonPath("$.transactions[1].category").value("Dividend"))
                .andExpect(jsonPath("$.transactions[1].transactionType").value("DIVIDENDREINVEST"));
    }
}
