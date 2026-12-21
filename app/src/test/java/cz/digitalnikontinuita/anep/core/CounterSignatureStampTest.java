package cz.digitalnikontinuita.anep.core;

import eu.europa.esig.dss.cades.CAdESSignatureParameters;
import eu.europa.esig.dss.cades.signature.CAdESCounterSignatureParameters;
import eu.europa.esig.dss.cades.signature.CAdESService;
import eu.europa.esig.dss.diagnostic.DiagnosticData;
import eu.europa.esig.dss.diagnostic.SignatureWrapper;
import eu.europa.esig.dss.diagnostic.TimestampWrapper;
import eu.europa.esig.dss.enumerations.DigestAlgorithm;
import eu.europa.esig.dss.enumerations.SignatureAlgorithm;
import eu.europa.esig.dss.enumerations.SignatureLevel;
import eu.europa.esig.dss.enumerations.SignaturePackaging;
import eu.europa.esig.dss.enumerations.TimestampType;
import eu.europa.esig.dss.model.DSSDocument;
import eu.europa.esig.dss.model.InMemoryDocument;
import eu.europa.esig.dss.model.SignatureValue;
import eu.europa.esig.dss.model.ToBeSigned;
import eu.europa.esig.dss.model.x509.CertificateToken;
import eu.europa.esig.dss.spi.validation.CommonCertificateVerifier;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.security.auth.x500.X500Principal;
import java.io.File;
import java.math.BigInteger;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Podpisové razítko kontrasignatury CAdES před uchováním.
 *
 * <p>Nález uživatele 21. 12. 2026: uchování odděleného CAdES s kontrasignaturou CAdES-B přidalo
 * archivní razítko hlavnímu podpisu, kontrasignatura ale zůstala B — DSS ji nerozšiřuje a jeho
 * archivní razítko jí při vyhodnocení nepřipíše. Co uchování s kontrasignaturou udělá teď, je
 * změřené na skutečném vzorku (horizont razítka místo konce platnosti certifikátu); tady se
 * hlídá struktura: razítko dostane právě kontrasignatura, otiskem její hodnoty podpisu,
 * a nic jiného se nezmění.
 *
 * <p>Přípravky se staví za běhu klíčem na jedno použití a razítkuje {@link ThrowawayTsa};
 * zkoumá se struktura, ne verdikt.
 */
class CounterSignatureStampTest {

    private static KeyPair kp;
    private static CertificateToken cert;
    private static final DSSDocument CONTENT =
            new InMemoryDocument("obsah".getBytes(), "obsah.txt");

    @TempDir
    Path tmp;

    @BeforeAll
    static void key() throws Exception {
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(2048);
        kp = kpg.generateKeyPair();
        X500Principal dn = new X500Principal("CN=AnEP test, O=AnEP, C=CZ");
        long now = System.currentTimeMillis();
        cert = new CertificateToken(new JcaX509CertificateConverter().getCertificate(
                new JcaX509v3CertificateBuilder(dn, BigInteger.ONE,
                        new Date(now - 86_400_000L), new Date(now + 3650L * 86_400_000L),
                        dn, kp.getPublic())
                        .build(new JcaContentSignerBuilder("SHA256withRSA")
                                .build(kp.getPrivate()))));
    }

    @Test
    @DisplayName("Kontrasignatura bez razítka dostane podpisové razítko, hlavní podpis se nezmění")
    void counterSignatureGetsItsOwnTimestamp() throws Exception {
        DSSDocument counterSigned = counterSigned();
        DiagnosticData before = diagnostic(counterSigned);
        var plan = SignatureExtensionService.CounterSignaturePlan.of(before, true);
        assertEquals(1, plan.toStamp().size(), "Kontrasignatura bez razítka se má razítkovat.");
        assertTrue(plan.unpreserved().isEmpty());

        File input = tmp.resolve("podpis.p7s").toFile();
        counterSigned.save(input.getPath());
        DSSDocument stamped = SignatureExtensionService.stampCounterSignatures(
                input, plan.toStamp(), new ThrowawayTsa(), DigestAlgorithm.SHA256);
        DiagnosticData after = diagnostic(stamped);

        SignatureWrapper parentBefore = parent(before);
        SignatureWrapper parent = parent(after);
        SignatureWrapper counter = counter(after);
        assertEquals(parentBefore.getId(), parent.getId(), "Hlavní podpis zůstává týž.");
        assertArrayEquals(parentBefore.getSignatureValue(), parent.getSignatureValue());
        assertTrue(parent.getTimestampListByType(TimestampType.SIGNATURE_TIMESTAMP).isEmpty(),
                "Hlavní podpis razítko nedostal.");
        List<TimestampWrapper> own = counter.getTimestampListByType(TimestampType.SIGNATURE_TIMESTAMP);
        assertEquals(1, own.size(), "Kontrasignatura nese právě jedno podpisové razítko.");
        assertTrue(own.get(0).isMessageImprintDataIntact(),
                "Razítko kryje hodnotu podpisu kontrasignatury.");
        assertEquals(counter(before).getId(), counter.getId(),
                "Kontrasignatura sama (hodnota podpisu) se nezměnila.");

        // Kdo razítko už má, ten se podruhé nerazítkuje.
        assertTrue(SignatureExtensionService.CounterSignaturePlan.of(after, true).toStamp().isEmpty());
    }

    @Test
    @DisplayName("V kontejneru se kontrasignatura nerazítkuje, ale ohlásí se jako neuchovaná")
    void containerCounterSignatureIsReported() {
        var plan = SignatureExtensionService.CounterSignaturePlan.of(diagnostic(counterSigned()), false);
        assertTrue(plan.toStamp().isEmpty());
        assertEquals(1, plan.unpreserved().size());
        var u = plan.unpreserved().get(0);
        assertEquals(cert.getNotAfter(), u.signingCertNotAfter(),
                "Ověřitelná zůstává do konce platnosti certifikátu kontrasignatury.");
        assertTrue(u.reason().contains("ASiC"), u.reason());
    }

    // ── stavba přípravků ────────────────────────────────────────────────────────────────

    private static DSSDocument counterSigned() {
        CAdESService service = new CAdESService(new CommonCertificateVerifier());
        CAdESSignatureParameters p = new CAdESSignatureParameters();
        p.setSigningCertificate(cert);
        p.setCertificateChain(cert);
        p.setSignatureLevel(SignatureLevel.CAdES_BASELINE_B);
        p.setSignaturePackaging(SignaturePackaging.DETACHED);
        p.setDigestAlgorithm(DigestAlgorithm.SHA256);
        DSSDocument once = service.signDocument(CONTENT, p, sign(service.getDataToSign(CONTENT, p)));

        CAdESCounterSignatureParameters c = new CAdESCounterSignatureParameters();
        c.setSigningCertificate(cert);
        c.setCertificateChain(cert);
        c.setSignatureLevel(SignatureLevel.CAdES_BASELINE_B);
        c.setDigestAlgorithm(DigestAlgorithm.SHA256);
        c.setSignatureIdToCounterSign(parent(diagnostic(once)).getId());
        return service.counterSignSignature(once, c, sign(service.getDataToBeCounterSigned(once, c)));
    }

    private static SignatureValue sign(ToBeSigned tbs) {
        try {
            Signature s = Signature.getInstance("SHA256withRSA");
            s.initSign(kp.getPrivate());
            s.update(tbs.getBytes());
            return new SignatureValue(SignatureAlgorithm.RSA_SHA256, s.sign());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static DiagnosticData diagnostic(DSSDocument signature) {
        return new ValidatorFactory(new AppSettings())
                .validate(signature, CONTENT, new CommonCertificateVerifier(), null)
                .reports().getDiagnosticData();
    }

    private static SignatureWrapper parent(DiagnosticData dd) {
        return dd.getSignatures().stream().filter(s -> !s.isCounterSignature())
                .findFirst().orElseThrow();
    }

    private static SignatureWrapper counter(DiagnosticData dd) {
        return dd.getSignatures().stream().filter(SignatureWrapper::isCounterSignature)
                .findFirst().orElseThrow();
    }
}
