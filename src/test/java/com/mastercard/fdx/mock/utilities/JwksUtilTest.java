package com.mastercard.fdx.mock.utilities;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.ECKey;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.gen.ECKeyGenerator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwksUtilTest {

    @Test
    void generateRsaJwkDefault() throws Exception {
        JWK jwk = JwksUtil.generateRSAJwk();
        assertNotNull(jwk);
        assertNotNull(jwk.toRSAKey().toRSAPrivateKey());
    }

    @Test
    void generateRsaJwkWithParams() {
        JWK jwk = JwksUtil.generateRSAJwk("kid-1", KeyUse.SIGNATURE, JWSAlgorithm.PS256);
        assertNotNull(jwk);
        assertNotNull(jwk.getKeyID());
    }

    @Test
    void generateJwkRsaPath() throws Exception {
        JWK rsa = JwksUtil.generateRSAJwk("kid-rsa", KeyUse.SIGNATURE, JWSAlgorithm.PS256);
        JWK generated = JwksUtil.generateJwk(KeyUse.SIGNATURE, JWSAlgorithm.PS256, rsa);
        assertNotNull(generated);
        assertNotNull(generated.toRSAKey());
    }

    @Test
    void generateJwkEcPath() throws Exception {
        ECKey ec = new ECKeyGenerator(Curve.P_256).keyID("kid-ec").generate();
        JWK generated = JwksUtil.generateJwk(KeyUse.SIGNATURE, JWSAlgorithm.ES256, ec);
        assertNotNull(generated);
        assertNotNull(generated.toECKey());
    }

    @Test
    void signAndVerifyRoundTrip() {
        JWK jwk = JwksUtil.generateRSAJwk();
        String payload = "{\"iss\":\"test\"}";
        String jwt = JwksUtil.sign(jwk, payload);
        assertNotNull(jwt);
        assertTrue(JwksUtil.verify(jwk, jwt));
    }

    @Test
    void verifyRejectsTamperedToken() {
        JWK jwk = JwksUtil.generateRSAJwk();
        String jwt = JwksUtil.sign(jwk, "{\"iss\":\"test\"}");
        assertFalse(JwksUtil.verify(jwk, jwt + "tampered"));
    }
}
