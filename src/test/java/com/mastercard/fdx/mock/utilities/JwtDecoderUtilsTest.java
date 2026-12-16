package com.mastercard.fdx.mock.utilities;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class JwtDecoderUtilsTest {

	private static String token(String claims) {
		return "Bearer h." + Base64.getUrlEncoder().withoutPadding()
				.encodeToString(claims.getBytes(StandardCharsets.UTF_8)) + ".s";
	}

	@Test
	void subjectIsReadFromTheTokenBody() {
		assertEquals("fdxuser", JwtDecoderUtils.getSubjectFromToken(token("{\"sub\":\"fdxuser\"}")));
		assertNull(JwtDecoderUtils.getSubjectFromToken(token("{\"account_id\":[\"1\"]}")));
		assertNull(JwtDecoderUtils.getSubjectFromToken("not-a-jwt"));
	}
}
