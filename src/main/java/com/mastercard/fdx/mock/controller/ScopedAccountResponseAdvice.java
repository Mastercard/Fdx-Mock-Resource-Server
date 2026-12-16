package com.mastercard.fdx.mock.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.mastercard.fdx.mock.dto.Accounts;
import com.mastercard.fdx.mock.entity.AccountContact;
import com.mastercard.fdx.mock.dto.Customer;
import com.mastercard.fdx.mock.dto.Customers;
import com.mastercard.fdx.mock.entity.AccountDescriptor;
import com.mastercard.fdx.mock.service.FdxResourceService;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

import java.util.List;
import java.util.Map;
import java.util.Set;

@ControllerAdvice(assignableTypes = FdxResourceServerController.class)
public class ScopedAccountResponseAdvice implements ResponseBodyAdvice<Object> {
    private final ObjectMapper mapper;

    public ScopedAccountResponseAdvice(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public boolean supports(MethodParameter method, Class<? extends HttpMessageConverter<?>> converter) {
        return true;
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter method, MediaType mediaType,
            Class<? extends HttpMessageConverter<?>> converter, ServerHttpRequest request, ServerHttpResponse response) {
        if (!(request instanceof ServletServerHttpRequest servletRequest)) {
            return body;
        }
        var httpRequest = servletRequest.getServletRequest();
        Object attribute = httpRequest.getAttribute("fdx.authorizedScopes");
        Set<?> scopes;
        if (attribute instanceof Set<?> resolved) {
            scopes = resolved;
        } else if (httpRequest.getRequestURI() != null && httpRequest.getRequestURI().startsWith("/fdx/v6")) {
            // Fail-closed: the authorization interceptor did not resolve scopes for this /fdx/v6
            // response (e.g. the path is not covered by intercept.res.server.included.urls in this
            // environment). Redact every scope-gated field rather than silently returning full data.
            scopes = Set.of();
        } else {
            return body;
        }
        Map<?, ?> perAccountScopes = httpRequest.getAttribute("fdx.authorizedAccountScopes") instanceof Map<?, ?> map
                ? map : Map.of();
        if (body instanceof AccountDescriptor account) {
            return account(account, scopes);
        }
        if (body instanceof Accounts accounts) {
            ObjectNode json = mapper.valueToTree(accounts);
            var list = mapper.createArrayNode();
            for (Object account : accounts.getAccounts()) {
                if (account instanceof AccountDescriptor descriptor) {
                    // Redact each listed account by its own effective grant, falling back to the
                    // union scope set only when a per-account entry is unavailable. The business
                    // account id is institutionAccountId (serialized as "accountId"), not the
                    // auto-generated primary key.
                    Set<?> accountScopes = perAccountScopes.get(descriptor.getInstitutionAccountId()) instanceof Set<?> s
                            ? s : scopes;
                    list.add(account(descriptor, accountScopes));
                }
            }
            json.set("accounts", list);
            return json;
        }
        if (body instanceof AccountContact) {
            ObjectNode json = mapper.valueToTree(body);
            if (!scopes.contains("fdx:customercontact:read")) json.remove(List.of("emails", "addresses", "telephones"));
            for (var holder : json.path("holders")) {
                if (holder instanceof ObjectNode node) {
                    redactPerson(node, scopes);
                }
            }
            return json;
        }
        if (body instanceof Customer) {
            ObjectNode json = mapper.valueToTree(body);
            redactPerson(json, scopes);
            return json;
        }
        if (body instanceof Customers) {
            ObjectNode json = mapper.valueToTree(body);
            for (var customer : json.path("customers")) {
                if (customer instanceof ObjectNode node) {
                    redactPerson(node, scopes);
                }
            }
            return json;
        }
        return body;
    }

    /** Applies the FDX data-cluster rules to an account holder or customer. */
    private static void redactPerson(ObjectNode node, Set<?> scopes) {
        if (!scopes.contains("fdx:customercontact:read")) {
            node.remove(List.of("emails", "addresses", "telephones"));
        }
        if (!scopes.contains("fdx:customerpersonal:read")) {
            node.remove(List.of("name", "dateOfBirth", "customerStartDate", "lastActivityDate", "businessCustomer"));
        }
        if (!scopes.contains("fdx:socialsecurity:read")) {
            node.remove(List.of("taxId", "taxIdCountry", "governmentId"));
            if (node.path("businessCustomer") instanceof ObjectNode business) {
                business.remove("registeredId");
            }
        }
    }

    private ObjectNode account(AccountDescriptor account, Set<?> scopes) {
        ObjectNode json = mapper.valueToTree(scopes.contains("fdx:accountdetailed:read")
                ? account : FdxResourceService.descriptor(account));
        if (!scopes.contains("fdx:investments:read")) json.remove(List.of("holdings", "openOrders"));
        return json;
    }
}
