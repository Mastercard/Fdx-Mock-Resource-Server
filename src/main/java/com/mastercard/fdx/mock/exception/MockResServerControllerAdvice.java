package com.mastercard.fdx.mock.exception;

import com.mastercard.fdx.mock.utilities.CommonUtilities;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.HttpMediaTypeNotAcceptableException;

@Slf4j
@ControllerAdvice
public class MockResServerControllerAdvice {

    @ExceptionHandler(Exception.class)
    public final ResponseEntity<?> handleUnknownExceptions(HttpServletRequest request, final Exception ex) {
        logGenericException(ex);
        if (isFdxApiRequest(request)) {
            return fdxError(HttpStatus.INTERNAL_SERVER_ERROR, "500", "Internal server error");
        }
        return getError(HttpStatus.INTERNAL_SERVER_ERROR, "We have encountered some internal error in processing your request.", ex.getMessage());
    }

    @ExceptionHandler(SecurityException.class)
    public final ResponseEntity<?> handleSecurityExceptions(HttpServletRequest request, final SecurityException ex) {
        logGenericException(ex);
        if (isFdxApiRequest(request)) {
            return fdxError(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Invalid or expired access token");
        }
        return getError(HttpStatus.UNAUTHORIZED, "We have encountered some internal error in processing your request.", ex.getMessage());
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<?> handleMissingHeader(HttpServletRequest request, MissingRequestHeaderException ex) {
        logGenericException(ex);
        if (isFdxApiRequest(request) && "Authorization".equalsIgnoreCase(ex.getHeaderName())) {
            return fdxError(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "A valid Authorization header is required");
        }
        return getError(HttpStatus.BAD_REQUEST, "Missing Required Header", ex.getHeaderName());
    }

    @ExceptionHandler(InvalidFdxQueryException.class)
    public ResponseEntity<FdxApiError> handleInvalidFdxQuery(InvalidFdxQueryException ex) {
        return fdxError(HttpStatus.BAD_REQUEST, ex.getCode(), ex.getMessage());
    }

    @ExceptionHandler(FdxResourceException.class)
    public ResponseEntity<FdxApiError> handleResourceError(FdxResourceException ex) {
        return fdxError(ex.getStatus(), ex.getCode(), ex.getMessage());
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<?> handleApiError(HttpServletRequest request, ApiException ex) {
        if (isFdxApiRequest(request)) {
            return ResponseEntity.status(ex.getCode()).contentType(MediaType.APPLICATION_JSON)
                    .body(new FdxApiError(String.valueOf(ex.getErrorPojo().getErrorCode()), ex.getMessage(), null));
        }
        return ResponseEntity.status(ex.getCode()).body(ex.getErrorPojo());
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<FdxApiError> handleUnsupportedMedia(HttpMediaTypeNotAcceptableException ex) {
        return fdxError(HttpStatus.NOT_ACCEPTABLE, "1203", "Content Type not Supported");
    }

    private static ResponseEntity<FdxApiError> fdxError(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON)
                .body(new FdxApiError(code, message, null));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<?> handleInvalidParameter(HttpServletRequest request,
                                                     MethodArgumentTypeMismatchException ex) {
        if (isFdxApiRequest(request)) {
            return fdxError(HttpStatus.BAD_REQUEST, "400", "Invalid query parameter: " + ex.getName());
        }
        return getError(HttpStatus.BAD_REQUEST, "Invalid request parameter", ex.getName());
    }

    private static boolean isFdxApiRequest(HttpServletRequest request) {
        return request != null && request.getRequestURI().startsWith("/fdx/v6/");
    }

    private void logGenericException(Exception ex) {
        log.error("Error name: {}, Error Message: {}, Stack trace: {}!",
                ex.getClass().getSimpleName(), ex.getMessage(),
                CommonUtilities.getStringOfStackTrace(ex.getStackTrace()));
    }

    private ResponseEntity<ErrorResponse> getError(HttpStatus status, String errMsg, String errDesc) {
        ErrorResponse error = new ErrorResponse(status.value(), errMsg, errDesc);
        return new ResponseEntity<>(error, status);
    }

}
