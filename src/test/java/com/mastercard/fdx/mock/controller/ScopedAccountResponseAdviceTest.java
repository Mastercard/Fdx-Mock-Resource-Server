package com.mastercard.fdx.mock.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.mastercard.fdx.mock.dto.BusinessCustomer;
import com.mastercard.fdx.mock.dto.DeliveryAddress;
import com.mastercard.fdx.mock.dto.TelephoneNumber;
import com.mastercard.fdx.mock.entity.AccountContact;
import com.mastercard.fdx.mock.entity.AccountHolders;
import com.mastercard.fdx.mock.entity.DepositAccount;
import com.mastercard.fdx.mock.entity.InvestmentAccount;
import com.mastercard.fdx.mock.entity.Holding;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.mock.web.MockHttpServletRequest;
import java.util.List;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class ScopedAccountResponseAdviceTest {
    private final ScopedAccountResponseAdvice advice = new ScopedAccountResponseAdvice(new ObjectMapper());

    private ObjectNode filter(Object body, Set<String> scopes) {
        var request = new MockHttpServletRequest();
        request.setAttribute("fdx.authorizedScopes", scopes);
        return (ObjectNode) advice.beforeBodyWrite(body, null, MediaType.APPLICATION_JSON, null,
                new ServletServerHttpRequest(request), null);
    }

    @Test
    void basicScopePreservesDescriptorWithoutDetailedBalances() {
        var account = new DepositAccount();
        account.setInstitutionAccountId("10001");
        account.setNickname("Checking");
        account.setCurrentBalance(42.0);
        var json = filter(account, Set.of("fdx:accountbasic:read"));
        assertEquals("10001", json.path("accountId").asText());
        assertEquals("Checking", json.path("nickname").asText());
        assertFalse(json.has("currentBalance"));
        assertEquals(42.0, filter(account, Set.of("fdx:accountdetailed:read")).path("currentBalance").asDouble());
    }

    @Test
    void investmentPositionsRequireInvestmentScopeWithoutMutatingEntity() {
        var account = new InvestmentAccount();
        account.setHoldings(List.of(new Holding()));
        assertFalse(filter(account, Set.of("fdx:accountdetailed:read")).has("holdings"));
        assertTrue(filter(account, Set.of("fdx:accountdetailed:read", "fdx:investments:read")).has("holdings"));
        assertEquals(1, account.getHoldings().size());
    }

    @Test
    void contactScopesDoNotLeakPersonalOrIdentityFields() {
        var contact = new AccountContact();
        contact.setEmails(List.of("customer@example.com"));
        var holder = new AccountHolders();
        holder.setDateOfBirth("2000-01-01");
        holder.setTaxId("synthetic-id");
        contact.setHolders(List.of(holder));
        var contactOnly = filter(contact, Set.of("fdx:customercontact:read"));
        assertTrue(contactOnly.has("emails"));
        assertFalse(contactOnly.path("holders").get(0).has("dateOfBirth"));
        assertFalse(contactOnly.path("holders").get(0).has("taxId"));
        var personalOnly = filter(contact, Set.of("fdx:customerpersonal:read"));
        assertFalse(personalOnly.has("emails"));
        assertTrue(personalOnly.path("holders").get(0).has("dateOfBirth"));
        assertFalse(personalOnly.path("holders").get(0).has("taxId"));
        assertNotNull(holder.getTaxId());
    }

    @Test
    void holderLevelContactsAndBusinessDetailsFollowTheirScopes() {
        var contact = new AccountContact();
        var holder = new AccountHolders();
        holder.setEmails(List.of("holder@example.com"));
        var phone = new TelephoneNumber();
        phone.setNumber("3125550100");
        holder.setTelephones(List.of(phone));
        holder.setAddresses(List.of(new DeliveryAddress()));
        var business = new BusinessCustomer();
        business.setName("Synthetic LLC");
        business.setRegisteredId("synthetic-tin");
        holder.setBusinessCustomer(business);
        contact.setHolders(List.of(holder));

        var none = filter(contact, Set.of()).path("holders").get(0);
        for (String field : List.of("emails", "addresses", "telephones", "businessCustomer")) {
            assertFalse(none.has(field), field);
        }

        var contactOnly = filter(contact, Set.of("fdx:customercontact:read")).path("holders").get(0);
        assertEquals("holder@example.com", contactOnly.path("emails").get(0).asText());
        assertTrue(contactOnly.has("telephones"));
        assertTrue(contactOnly.has("addresses"));
        assertFalse(contactOnly.has("businessCustomer"));

        var personal = filter(contact, Set.of("fdx:customerpersonal:read")).path("holders").get(0);
        assertEquals("Synthetic LLC", personal.path("businessCustomer").path("name").asText());
        assertFalse(personal.path("businessCustomer").has("registeredId"));
        assertFalse(personal.has("emails"));

        var withTaxId = filter(contact, Set.of("fdx:customerpersonal:read", "fdx:socialsecurity:read"));
        assertEquals("synthetic-tin",
                withTaxId.path("holders").get(0).path("businessCustomer").path("registeredId").asText());
        assertEquals("synthetic-tin", business.getRegisteredId());
    }
}
