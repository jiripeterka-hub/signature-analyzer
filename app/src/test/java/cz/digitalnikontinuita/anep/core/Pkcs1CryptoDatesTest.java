package cz.digitalnikontinuita.anep.core;

import eu.europa.esig.dss.enumerations.Context;
import eu.europa.esig.dss.enumerations.DigestAlgorithm;
import eu.europa.esig.dss.enumerations.SignatureAlgorithm;
import eu.europa.esig.dss.model.policy.CryptographicSuite;
import eu.europa.esig.dss.validation.policy.CryptographicSuiteUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@link Pkcs1SignatureValidator} má data konce spolehlivosti algoritmů opsaná z výchozí
 * politiky DSS, protože podpis {@code adbe.x509.rsa_sha1} DSS vůbec nezpracuje. Opis se
 * s politikou rozejde mlčky: DSS 6.5.2 posunula RSA pod 3 000 bitů z 1. 1. 2027 na 1. 1. 2029
 * a bez opravy by AnEP od ledna 2027 tyto podpisy odmítal, ač ostatní formáty se stejným
 * klíčem uznává (27. 12. 2026). Test proto obojí porovnává.
 */
class Pkcs1CryptoDatesTest {

    @Test
    @DisplayName("opsaná data souhlasí s kryptografickou sadou výchozí politiky DSS")
    void datesMatchPolicy() throws Exception {
        CryptographicSuite suite = ValidationPolicyFactory.build(new AppSettings())
                .getSignatureCryptographicConstraint(Context.SIGNATURE);
        assertEquals(Pkcs1SignatureValidator.RSA_3000_EXPIRY, rsa(suite, 2048));
        assertEquals(Pkcs1SignatureValidator.RSA_1900_EXPIRY, rsa(suite, 1024));
        assertEquals(Pkcs1SignatureValidator.SHA1_EXPIRY, digest(suite, DigestAlgorithm.SHA1));
        assertEquals(Pkcs1SignatureValidator.MD5_EXPIRY, digest(suite, DigestAlgorithm.MD5));
    }

    private static Instant rsa(CryptographicSuite suite, int bits) {
        return CryptographicSuiteUtils
                .getExpirationDate(suite, SignatureAlgorithm.RSA_SHA256, bits).toInstant();
    }

    private static Instant digest(CryptographicSuite suite, DigestAlgorithm d) {
        return CryptographicSuiteUtils.getExpirationDate(suite, d).toInstant();
    }
}
