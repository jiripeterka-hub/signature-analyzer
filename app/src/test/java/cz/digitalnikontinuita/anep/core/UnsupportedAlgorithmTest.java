package cz.digitalnikontinuita.anep.core;

import eu.europa.esig.dss.model.InMemoryDocument;
import eu.europa.esig.dss.spi.validation.CommonCertificateVerifier;
import org.bouncycastle.asn1.ASN1ObjectIdentifier;
import org.bouncycastle.asn1.DERSet;
import org.bouncycastle.asn1.cms.CMSObjectIdentifiers;
import org.bouncycastle.asn1.cms.ContentInfo;
import org.bouncycastle.asn1.cms.SignedData;
import org.bouncycastle.asn1.cms.SignerInfo;
import org.bouncycastle.asn1.x509.AlgorithmIdentifier;
import org.bouncycastle.cert.X509CertificateHolder;
import org.bouncycastle.cert.jcajce.JcaCertStore;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.cms.CMSProcessableByteArray;
import org.bouncycastle.cms.CMSSignedDataGenerator;
import org.bouncycastle.cms.jcajce.JcaSignerInfoGeneratorBuilder;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.bouncycastle.operator.jcajce.JcaDigestCalculatorProviderBuilder;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.security.auth.x500.X500Principal;
import java.math.BigInteger;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Podpisový algoritmus, který DSS nezná — situace 59, důvod 37 (nález uživatele 23. 12. 2026
 * nad PDF s podpisy ML-DSA a SLH-DSA).
 *
 * <p>Zkouší se na smyšleném algoritmu, ne na ML-DSA: ten bude DSS od verze 6.6 znát a test by
 * s přechodem na ni přestal zkoušet, co má.
 */
class UnsupportedAlgorithmTest {

    /** Smyšlený identifikátor z větve 2.999 vyhrazené pro příklady. */
    private static final String UNKNOWN = "2.999.37";

    @Test
    @DisplayName("Postkvantové algoritmy NIST se jmenují jménem z normy, ostatní identifikátorem")
    void names() {
        assertEquals("ML-DSA-65", UnsupportedAlgorithm.label("2.16.840.1.101.3.4.3.18"));
        assertEquals("SLH-DSA-SHA2-192s", UnsupportedAlgorithm.label("2.16.840.1.101.3.4.3.22"));
        assertEquals("SLH-DSA-SHAKE-256f", UnsupportedAlgorithm.label("2.16.840.1.101.3.4.3.31"));
        // Změřeno na certifikátu HashSLH-DSA-SHA2-192s-with-SHA512 vytvořeném Bouncy Castle.
        assertEquals("HashSLH-DSA-SHA2-192s", UnsupportedAlgorithm.label("2.16.840.1.101.3.4.3.37"));
        assertEquals("2.16.840.1.101.3.4.3.99", UnsupportedAlgorithm.label("2.16.840.1.101.3.4.3.99"));
        assertEquals("2.16.840.1.101.3.4.3.18.1",
                UnsupportedAlgorithm.label("2.16.840.1.101.3.4.3.18.1"));
        assertEquals(UNKNOWN, UnsupportedAlgorithm.label(UNKNOWN));
    }

    @Test
    @DisplayName("Podpis s neznámým algoritmem se pozná, s RSA ne")
    void found() throws Exception {
        assertEquals(List.of(UNKNOWN), List.copyOf(algorithms(UNKNOWN).values()));
        assertTrue(algorithms(null).isEmpty(), "RSA DSS zná");
    }

    @Test
    @DisplayName("Z formátu zbude rodina; bez neznámého algoritmu a u baseline se nemění")
    void format() {
        assertEquals("PAdES", UnsupportedAlgorithm.format("PAdES-BES", "ML-DSA-65"));
        assertEquals("CAdES", UnsupportedAlgorithm.format("CAdES-BES", "ML-DSA-65"));
        assertEquals("PAdES-BES", UnsupportedAlgorithm.format("PAdES-BES", null));
        assertEquals("XAdES-BASELINE-T", UnsupportedAlgorithm.format("XAdES-BASELINE-T", "x"));
        assertEquals("PDF-NOT-ETSI", UnsupportedAlgorithm.format("PDF-NOT-ETSI", "x"));
    }

    @Test
    @DisplayName("Důvod 37 umlčí rady o revokaci; změněný obsah má přednost před ním")
    void reason() {
        assertEquals(List.of(37), ReportMapper.detectReasons(List.of(59), new AppSettings()));
        assertEquals(List.of(37), ReportMapper.detectReasons(List.of(9, 59), new AppSettings()));
        assertEquals(List.of(7), ReportMapper.detectReasons(List.of(1, 59), new AppSettings()));
    }

    private static Map<String, String> algorithms(String oid) throws Exception {
        return new ValidatorFactory(new AppSettings())
                .validate(new InMemoryDocument(cms(oid), "podpis.p7m"), null,
                        new CommonCertificateVerifier(), null)
                .unsupportedAlgorithms();
    }

    /** Obalující CMS podepsaný RSA; je-li zadán {@code oid}, tvrdí o sobě tenhle algoritmus. */
    private static byte[] cms(String oid) throws Exception {
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(2048);
        KeyPair kp = kpg.generateKeyPair();
        X500Principal dn = new X500Principal("CN=AnEP test, O=AnEP, C=CZ");
        long now = System.currentTimeMillis();
        ContentSigner rsa = new JcaContentSignerBuilder("SHA256withRSA").build(kp.getPrivate());
        X509CertificateHolder cert = new JcaX509v3CertificateBuilder(dn, BigInteger.ONE,
                new Date(now - 86_400_000L), new Date(now + 365L * 86_400_000L),
                dn, kp.getPublic()).build(rsa);
        CMSSignedDataGenerator gen = new CMSSignedDataGenerator();
        gen.addSignerInfoGenerator(new JcaSignerInfoGeneratorBuilder(
                new JcaDigestCalculatorProviderBuilder().build())
                .build(rsa, cert));
        gen.addCertificates(new JcaCertStore(List.of(cert)));
        byte[] signed = gen.generate(new CMSProcessableByteArray("obsah".getBytes()), true)
                .getEncoded();
        return oid == null ? signed : withAlgorithm(signed, oid);
    }

    /** Vymění identifikátor v hotovém CMS: Bouncy Castle neznámým algoritmem podepsat odmítne. */
    private static byte[] withAlgorithm(byte[] cms, String oid) throws Exception {
        SignedData sd = SignedData.getInstance(ContentInfo.getInstance(cms).getContent());
        SignerInfo si = SignerInfo.getInstance(sd.getSignerInfos().getObjectAt(0));
        SignerInfo claimed = new SignerInfo(si.getSID(), si.getDigestAlgorithm(),
                si.getAuthenticatedAttributes(), new AlgorithmIdentifier(new ASN1ObjectIdentifier(oid)),
                si.getEncryptedDigest(), si.getUnauthenticatedAttributes());
        return new ContentInfo(CMSObjectIdentifiers.signedData, new SignedData(
                sd.getDigestAlgorithms(), sd.getEncapContentInfo(), sd.getCertificates(),
                sd.getCRLs(), new DERSet(claimed))).getEncoded("DER");
    }
}
