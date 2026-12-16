package com.mastercard.fdx.mock.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mastercard.fdx.mock.exception.FdxApiError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.util.UUID;

@Component
public class FdxApiInteractionIdInterceptor implements HandlerInterceptor {

    public static final String INTERACTION_ID_HEADER = "x-fapi-interaction-id";

    private final ObjectMapper objectMapper;

    public FdxApiInteractionIdInterceptor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        String interactionId = request.getHeader(INTERACTION_ID_HEADER);
        if (!isUuid(interactionId)) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            objectMapper.writeValue(response.getOutputStream(),
                    new FdxApiError("INVALID_INTERACTION_ID",
                            "A valid x-fapi-interaction-id UUID is required", null));
            return false;
        }

        response.setHeader(INTERACTION_ID_HEADER, interactionId);
        return true;
    }

    // NOTE: This x-fapi-interaction-id UUID check is intentionally duplicated in the
    // auth server's FdxApiRequestValidationFilter. The two modules are separate
    // repositories with no shared library; keep both implementations in sync.
    private static boolean isUuid(String value) {
        if (value == null || value.length() != 36) {
            return false;
        }
        try {
            return UUID.fromString(value).toString().equalsIgnoreCase(value);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
