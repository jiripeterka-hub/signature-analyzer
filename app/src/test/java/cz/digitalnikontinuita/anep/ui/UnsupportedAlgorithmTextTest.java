package cz.digitalnikontinuita.anep.ui;

import cz.digitalnikontinuita.anep.model.SignatureSummary;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Co se o podpisu s algoritmem, který DSS nezná, dočte čtenář (situace 59, důvod 37). */
class UnsupportedAlgorithmTextTest {


    @Test
    @DisplayName("Důvod algoritmus jmenuje; bez jména zůstane věta z katalogu")
    void reasonNamesTheAlgorithm() {
        var entry = ResultView.REASONS.get(37);
        String named = AdvisorView.reasonProblem(SigFixture.sig().situations(59).reasons(37)
                .unsupportedAlgorithm("ML-DSA-65").build(), 37, entry);
        assertTrue(named.contains("ML-DSA-65"), named);
        assertFalse(named.contains("{"), named);
        String plain = AdvisorView.reasonProblem(
                SigFixture.sig().situations(59).reasons(37).build(), 37, entry);
        assertEquals(entry.problem(), plain);
        assertFalse(plain.contains("{"), plain);
    }

    @Test
    @DisplayName("Neurčená úroveň se nevydává za nereferenční formát ani za starší profil")
    void levelIsUnknownNotWrong() {
        SignatureSummary sig = SigFixture.sig().format("PAdES").situations(59).reasons(37)
                .unsupportedAlgorithm("ML-DSA-65").build();
        assertEquals("PAdES (úroveň se nepodařilo určit)", ExtendedView.formatSignatureLabel("PAdES"));
        assertTrue(AdvisorView.unknownLevelText(sig).contains("ML-DSA-65"));
        assertTrue(ContinuityFacts.paragraphs(sig).get(0).contains("úroveň se nepodařilo určit"));
        assertTrue(AdvisorView.isPdfSignature("PAdES"));
        assertFalse(AdvisorView.isLevelUnknown("PAdES-BES"));
    }

    @Test
    @DisplayName("Ověření jinde se neslibuje: ani datum pro CzechPOINT, ani nabídka v Analýze")
    void nothingIsPromisedElsewhere() {
        SignatureSummary sig = SigFixture.sig().indication("INDETERMINATE").situations(59)
                .reasons(37).unsupportedAlgorithm("ML-DSA-65").build();
        assertEquals(ContinuityHorizon.Kind.LOST,
                ContinuityHorizon.tolerant(sig, "INDETERMINATE").kind());
        assertFalse(AdvisorView.shouldOfferOtherValidators(sig));
    }
}
