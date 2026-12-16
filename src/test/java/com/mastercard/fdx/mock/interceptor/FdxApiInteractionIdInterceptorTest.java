package com.mastercard.fdx.mock.interceptor;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FdxApiInteractionIdInterceptorTest {

    private final FdxApiInteractionIdInterceptor interceptor =
            new FdxApiInteractionIdInterceptor(new ObjectMapper());

    @Test
    void rejectsMissingInteractionId() throws Exception {
        MockHttpServletRequest request = request();
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(request, response, new Object());

        assertFalse(allowed);
        assertEquals(400, response.getStatus());
        JsonNode body = new ObjectMapper().readTree(response.getContentAsString());
        assertEquals("INVALID_INTERACTION_ID", body.get("code").asText());
    }

    @Test
    void rejectsMalformedInteractionId() throws Exception {
        MockHttpServletRequest request = request();
        request.addHeader(FdxApiInteractionIdInterceptor.INTERACTION_ID_HEADER, "not-a-uuid");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(request, response, new Object());

        assertFalse(allowed);
        assertEquals(400, response.getStatus());
    }

    @Test
    void echoesValidInteractionId() throws Exception {
        String interactionId = "c770aef3-6784-41f7-8e0e-ff5f97bddb3a";
        MockHttpServletRequest request = request();
        request.addHeader(FdxApiInteractionIdInterceptor.INTERACTION_ID_HEADER, interactionId);
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(request, response, new Object());

        assertTrue(allowed);
        assertEquals(interactionId, response.getHeader(FdxApiInteractionIdInterceptor.INTERACTION_ID_HEADER));
    }

    private static MockHttpServletRequest request() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/fdx/v6/accounts");
        return request;
    }
}
