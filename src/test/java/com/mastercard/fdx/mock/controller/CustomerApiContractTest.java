package com.mastercard.fdx.mock.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Real controllers, service, seeded database and Jackson serialization; token signatures are covered elsewhere.
@SpringBootTest(properties = {"intercept.res.server.included.urls=/signature-tested-separately",
        "spring.jpa.show-sql=false", "spring.jpa.properties.hibernate.format_sql=false"})
@AutoConfigureMockMvc
class CustomerApiContractTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    private static final Set<String> ALL_CUSTOMER_SCOPES = Set.of("fdx:customercontact:read",
            "fdx:customerpersonal:read", "fdx:socialsecurity:read");

    private static String token(String subject, String... accounts) {
        String claims = (subject == null ? "{" : "{\"sub\":\"" + subject + "\",") + "\"account_id\":[\""
                + String.join("\",\"", accounts) + "\"]}";
        return "Bearer eyJhbGciOiJub25lIn0." + Base64.getUrlEncoder().withoutPadding()
                .encodeToString(claims.getBytes(StandardCharsets.UTF_8)) + ".signature";
    }

    private static final String FDXUSER = token("fdxuser", "10001", "20001", "3746272", "5326884");

    private MockHttpServletRequestBuilder request(String path, String authorization, Set<String> scopes) {
        return get(path).header("Authorization", authorization)
                .header("x-fapi-interaction-id", UUID.randomUUID().toString())
                .requestAttr("fdx.authorizedScopes", scopes);
    }

    private JsonNode json(MockHttpServletRequestBuilder request) throws Exception {
        return mapper.readTree(mvc.perform(request).andExpect(status().isOk())
                .andExpect(header().exists("x-fapi-interaction-id")).andReturn().getResponse().getContentAsString());
    }

    @Test
    void customersAreTheHoldersOfConsentedAccountsGroupedByCustomerId() throws Exception {
        JsonNode body = json(request("/fdx/v6/customers", FDXUSER, ALL_CUSTOMER_SCOPES));
        assertEquals(2, body.path("page").path("totalElements").asInt());
        List<String> ids = new ArrayList<>();
        body.path("customers").forEach(customer -> ids.add(customer.path("customerId").asText()));
        assertEquals(List.of("customer0000001", "customer0000002"), ids);

        JsonNode maya = body.path("customers").get(1);
        assertEquals("CONSUMER", maya.path("type").asText());
        assertEquals("Angelou", maya.path("name").path("last").asText());
        List<String> accounts = new ArrayList<>();
        maya.path("accounts").forEach(account -> accounts.add(account.path("accountId").asText()
                + "/" + account.path("relationship").asText()));
        assertEquals(List.of("10001/PRIMARY_JOINT", "20001/SOLE_OWNER", "3746272/SOLE_OWNER", "5326884/SOLE_OWNER"),
                accounts);
        assertEquals("/fdx/v6/accounts/10001", maya.path("accounts").get(0).path("links").get(0).path("href").asText());
    }

    @Test
    void customerByIdReturnsPersonAndContactFields() throws Exception {
        JsonNode maya = json(request("/fdx/v6/customers/customer0000002", FDXUSER, ALL_CUSTOMER_SCOPES));
        assertEquals("1978-04-04", maya.path("dateOfBirth").asText());
        assertEquals("2015-06-01", maya.path("customerStartDate").asText());
        assertEquals("000-00-0002", maya.path("taxId").asText());
        assertEquals("maya.angelou@domain.tld", maya.path("emails").get(0).asText());
        assertEquals("CELLULAR", maya.path("telephones").get(0).path("network").asText());
        assertTrue(maya.path("addresses").get(0).path("primary").asBoolean());
    }

    @Test
    void customersOutsideTheConsentOrUnknownAreNotFound() throws Exception {
        for (String id : List.of("customer0000006", "unknown")) {
            mvc.perform(request("/fdx/v6/customers/" + id, FDXUSER, ALL_CUSTOMER_SCOPES))
                    .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("601"))
                    .andExpect(jsonPath("$.message").value("Customer not found"));
        }
        JsonNode onlyLoan = json(request("/fdx/v6/customers", token("fdxuser", "20001"), ALL_CUSTOMER_SCOPES));
        assertEquals(1, onlyLoan.path("customers").size());
        assertEquals("customer0000002", onlyLoan.path("customers").get(0).path("customerId").asText());
        assertEquals(1, onlyLoan.path("customers").get(0).path("accounts").size(),
                "accounts outside the consent must not be listed");
        mvc.perform(request("/fdx/v6/customers/customer0000001", token("fdxuser", "20001"), ALL_CUSTOMER_SCOPES))
                .andExpect(status().isNotFound());
    }

    @Test
    void currentCustomerFollowsTheTokenSubject() throws Exception {
        assertEquals("customer0000002", json(request("/fdx/v6/customers/current", FDXUSER, ALL_CUSTOMER_SCOPES))
                .path("customerId").asText());
        assertEquals("customer0000006", json(request("/fdx/v6/customers/current",
                token("fdxuser1", "6468990", "4568922", "500011"), ALL_CUSTOMER_SCOPES)).path("customerId").asText());
        for (String authorization : List.of(token("fdxuser3", "450022"), token(null, "10001"),
                token("unknown-user", "10001"))) {
            mvc.perform(request("/fdx/v6/customers/current", authorization, ALL_CUSTOMER_SCOPES))
                    .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("601"));
        }
    }

    @Test
    void customerFieldsAreRedactedByScope() throws Exception {
        JsonNode contactOnly = json(request("/fdx/v6/customers/customer0000002", FDXUSER,
                Set.of("fdx:customercontact:read")));
        assertTrue(contactOnly.has("emails") && contactOnly.has("telephones") && contactOnly.has("addresses"));
        for (String hidden : List.of("name", "dateOfBirth", "customerStartDate", "taxId", "taxIdCountry")) {
            assertFalse(contactOnly.has(hidden), hidden);
        }
        JsonNode personal = json(request("/fdx/v6/customers", FDXUSER, Set.of("fdx:customerpersonal:read")))
                .path("customers").get(1);
        assertTrue(personal.has("name") && personal.has("dateOfBirth"));
        assertFalse(personal.has("emails") || personal.has("taxId"));
        JsonNode failClosed = mapper.readTree(mvc.perform(get("/fdx/v6/customers/current")
                .header("Authorization", FDXUSER).header("x-fapi-interaction-id", UUID.randomUUID().toString()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertFalse(failClosed.has("name") || failClosed.has("emails") || failClosed.has("taxId"),
                "unresolved scopes must fail closed");
        assertEquals("customer0000002", failClosed.path("customerId").asText());
    }

    @Test
    void customerListIsPaginated() throws Exception {
        JsonNode first = json(request("/fdx/v6/customers", FDXUSER, ALL_CUSTOMER_SCOPES).param("limit", "1"));
        assertEquals(1, first.path("customers").size());
        String next = first.path("page").path("nextPageKey").asText();
        assertFalse(next.isEmpty());
        JsonNode second = json(request("/fdx/v6/customers", FDXUSER, ALL_CUSTOMER_SCOPES)
                .param("limit", "1").param("pageKey", next));
        assertEquals("customer0000002", second.path("customers").get(0).path("customerId").asText());
    }
}
