package cz.digitalnikontinuita.anep.core;

import eu.europa.esig.dss.cades.validation.CAdESSignature;
import eu.europa.esig.dss.jades.validation.JAdESSignature;
import eu.europa.esig.dss.spi.signature.AdvancedSignature;
import eu.europa.esig.dss.validation.SignedDocumentValidator;
import eu.europa.esig.dss.xades.validation.XAdESSignature;

import java.util.HashMap;
import java.util.Map;

/**
 * Podpisy, jejichž podpisový algoritmus knihovna DSS nezná (situace 59, důvod 37).
 *
 * <p>Nález uživatele 23. 12. 2026 nad PDF podepsanými postkvantovými algoritmy ML-DSA a SLH-DSA.
 * DSS 6.5.1 takový podpis neodmítne kvůli algoritmu: klíč z certifikátu nepřečte, certifikát tedy
 * vůbec nenabídne a skončí na INDETERMINATE/NO_SIGNING_CERTIFICATE_FOUND. Otisk obsahu přitom
 * souhlasí. Karta pak hlásila, že se příčinu nepodařilo pojmenovat, a Digitální kontinuita
 * slibovala, že podpis do konce platnosti certifikátu razítka ověří CzechPOINT.
 *
 * <p>V diagnostických datech po algoritmu zbude jen prázdné místo (a „?“ v textu hlášení), takže
 * se identifikátor čte přímo z podpisu: čtenáři je třeba říct, <i>který</i> algoritmus to je —
 * podle toho pozná, čím podpis ověřit. DSS 6.6 oba algoritmy umí; tam tahle situace u nich sama
 * přestane nastávat, protože se ptá DSS, ne vlastního seznamu.
 */
final class UnsupportedAlgorithm {

    private static final String DSIG = "http://www.w3.org/2000/09/xmldsig#";

    /** Větev NIST, ve které leží podpisové algoritmy (CSOR, sigAlgs). */
    private static final String NIST_SIG = "2.16.840.1.101.3.4.3.";

    private UnsupportedAlgorithm() { }

    /**
     * Identifikátor podpisu → jméno algoritmu pro čtenáře.
     *
     * <p>Volá se po {@code validateDocument()}, takže podpisy už má validátor načtené.
     */
    static Map<String, String> find(SignedDocumentValidator validator) {
        Map<String, String> out = new HashMap<>();
        try {
            for (AdvancedSignature signature : validator.getSignatures()) {
                String id = unknownIdentifier(signature);
                if (id != null && !id.isBlank()) out.put(signature.getId(), label(id));
            }
        } catch (Exception e) {
            // Nepovede-li se to, zůstane karta u obecné věty, že příčina nemá jméno.
        }
        return out;
    }

    /** Identifikátor algoritmu, jak stojí v podpisu, nebo {@code null}, když ho DSS zná. */
    private static String unknownIdentifier(AdvancedSignature signature) {
        if (signature.getEncryptionAlgorithm() != null) return null;
        if (signature instanceof CAdESSignature cades) {   // i PAdES
            return cades.getSignerInformation().getEncryptionAlgOID();
        }
        if (signature instanceof XAdESSignature xades) {
            var methods = xades.getSignatureElement().getElementsByTagNameNS(DSIG, "SignatureMethod");
            return methods.getLength() == 0 ? null
                    : ((org.w3c.dom.Element) methods.item(0)).getAttribute("Algorithm");
        }
        if (signature instanceof JAdESSignature jades) {
            return jades.getJws().getAlgorithmHeaderValue();
        }
        return null;
    }

    /**
     * Formát podpisu bez úrovně, kterou DSS u neznámého algoritmu určit nemohla.
     *
     * <p>Úroveň baseline DSS podmiňuje mimo jiné tím, že najde podpisový certifikát (EN 319 122-1,
     * požadavek a). Certifikát s klíčem neznámého algoritmu ale nepřečte, takže podpis spadne na
     * starší profil: PAdES B-T s ML-DSA hlásila jako PAdES-BES a karta z toho tvrdila, že nejde
     * o referenční formát (23. 12. 2026). Zbude proto jen rodina — ta certifikát nepotřebuje.
     * Hlásí-li DSS baseline i tak, nebo podpis do žádné rodiny AdES nepatří, údaj platí dál.
     */
    static String format(String dssFormat, String unsupportedAlgorithm) {
        if (unsupportedAlgorithm == null || dssFormat.contains("BASELINE")) return dssFormat;
        for (String family : new String[] {"PAdES", "CAdES", "XAdES", "JAdES", "CB-AdES"}) {
            if (dssFormat.startsWith(family + "-")) return family;
        }
        return dssFormat;
    }

    /**
     * Jméno, pod kterým algoritmus zná norma, jinak identifikátor z podpisu.
     *
     * <p>Čísla 17–19 a 20–31 jsou čisté ML-DSA (FIPS 204) a SLH-DSA (FIPS 205), 32–34 a 35–46
     * jejich podoby s předběžným hashem. Ty mají vlastní jméno schválně: RFC 9814 je pro CMS
     * nestanoví a Acrobat Reader podpis HashSLH-DSA odmítl, ačkoli čisté SLH-DSA ověřil.
     */
    static String label(String identifier) {
        if (!identifier.startsWith(NIST_SIG)) return identifier;
        int n;
        try {
            n = Integer.parseInt(identifier.substring(NIST_SIG.length()));
        } catch (NumberFormatException e) {
            return identifier;
        }
        String[] mlDsa = {"44", "65", "87"};
        String[] slhDsa = {"SHA2-128s", "SHA2-128f", "SHA2-192s", "SHA2-192f", "SHA2-256s",
                "SHA2-256f", "SHAKE-128s", "SHAKE-128f", "SHAKE-192s", "SHAKE-192f",
                "SHAKE-256s", "SHAKE-256f"};
        if (n >= 17 && n <= 19) return "ML-DSA-" + mlDsa[n - 17];
        if (n >= 20 && n <= 31) return "SLH-DSA-" + slhDsa[n - 20];
        if (n >= 32 && n <= 34) return "HashML-DSA-" + mlDsa[n - 32];
        if (n >= 35 && n <= 46) return "HashSLH-DSA-" + slhDsa[n - 35];
        return identifier;
    }
}
