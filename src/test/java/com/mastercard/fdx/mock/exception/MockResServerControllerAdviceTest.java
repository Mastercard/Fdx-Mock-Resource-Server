package com.mastercard.fdx.mock.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.bind.MissingRequestHeaderException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MockResServerControllerAdviceTest {

	@InjectMocks
	private MockResServerControllerAdvice mockResServerControllerAdvice;

	@Test
	void testHandleUnknownExceptions(){
		ResponseEntity<?> res = mockResServerControllerAdvice.handleUnknownExceptions(null, new HttpServerErrorException(HttpStatus.INTERNAL_SERVER_ERROR));
		assertNotNull(res);
		assertEquals(500, res.getStatusCode().value());
	}

	@Test
	void testHandleSecurityException(){
		ResponseEntity<?> res = mockResServerControllerAdvice.handleSecurityExceptions(null, new SecurityException(""));
		assertNotNull(res);
		assertEquals(401, res.getStatusCode().value());
		assertEquals(ErrorResponse.class, res.getBody().getClass());
	}

	@Test
	void testFdxSecurityExceptionUsesFdxErrorShape() {
		HttpServletRequest request = mock(HttpServletRequest.class);
		when(request.getRequestURI()).thenReturn("/fdx/v6/accounts");

		ResponseEntity<?> res = mockResServerControllerAdvice.handleSecurityExceptions(request,
				new SecurityException("Invalid token"));

		assertEquals(HttpStatus.UNAUTHORIZED, res.getStatusCode());
		assertEquals("UNAUTHORIZED", ((FdxApiError) res.getBody()).getCode());
		assertEquals("Invalid or expired access token", ((FdxApiError) res.getBody()).getMessage());
	}

	@Test
	void testMissingFdxAuthorizationUsesUnauthorizedFdxError() {
		HttpServletRequest request = mock(HttpServletRequest.class);
		when(request.getRequestURI()).thenReturn("/fdx/v6/accounts");
		MissingRequestHeaderException exception = mock(MissingRequestHeaderException.class);
		when(exception.getHeaderName()).thenReturn("Authorization");
		when(exception.getStackTrace()).thenReturn(new StackTraceElement[0]);

		ResponseEntity<?> res = mockResServerControllerAdvice.handleMissingHeader(request, exception);

		assertEquals(HttpStatus.UNAUTHORIZED, res.getStatusCode());
		assertEquals("UNAUTHORIZED", ((FdxApiError) res.getBody()).getCode());
	}

	@Test
	void invalidFdxQueryUsesStandardErrorShapeAndStatus() {
		ResponseEntity<FdxApiError> response = mockResServerControllerAdvice
				.handleInvalidFdxQuery(new InvalidFdxQueryException("703", "Invalid date range"));

		assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
		assertEquals("703", response.getBody().getCode());
		assertEquals("Invalid date range", response.getBody().getMessage());
	}

}
