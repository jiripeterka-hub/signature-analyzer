package cz.digitalnikontinuita.anep.core;

import eu.europa.esig.dss.asic.common.ZipUtils;
import eu.europa.esig.dss.model.InMemoryDocument;
import eu.europa.esig.dss.spi.exception.IllegalInputException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Rozpoznání kontejneru, který DSS 6.5.2 odmítne pro nejednoznačný obsah (27. 12. 2026).
 *
 * <p>Ptá se skutečné knihovny, ne napodobené výjimky: změní-li se s novější DSS znění věty,
 * podle které se odmítnutí pozná, má to říct tento test.
 */
class AmbiguousContainerTest {

    /** Archiv se dvěma soubory; {@code ZipOutputStream} dvě stejná jména nedovolí. */
    private static byte[] zip(String first, String second) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            for (String name : new String[] {first, second}) {
                zip.putNextEntry(new ZipEntry(name));
                zip.write(name.getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return out.toByteArray();
    }

    /** Přepíše jméno v hlavičkách (lokální i v Central Directory), od {@code from}-tého výskytu. */
    private static byte[] rename(byte[] zip, String old, String replacement, int from) {
        String raw = new String(zip, StandardCharsets.ISO_8859_1);
        int at = -1;
        for (int i = 0; ; i++) {
            at = raw.indexOf(old, at + 1);
            if (at < 0) return raw.getBytes(StandardCharsets.ISO_8859_1);
            if (i >= from) raw = raw.substring(0, at) + replacement + raw.substring(at + old.length());
        }
    }

    private static Throwable rejection(byte[] zip) {
        return assertThrows(IllegalInputException.class, () ->
                ZipUtils.getInstance().extractContainerContent(new InMemoryDocument(zip, "a.asice")));
    }

    @Test
    @DisplayName("dvě položky téhož jména")
    void duplicateEntry() throws Exception {
        assertTrue(AmbiguousContainer.isCause(
                new RuntimeException(rejection(rename(zip("aa.txt", "bb.txt"), "bb.txt", "aa.txt", 0)))));
    }

    @Test
    @DisplayName("jméno v hlavičce souboru se liší od soupisu na konci archivu")
    void headersDisagree() throws Exception {
        // výskyty: 0 lokální hlavička, 1 Central Directory (obsah je zkomprimovaný)
        assertTrue(AmbiguousContainer.isCause(
                rejection(rename(zip("aa.txt", "bb.txt"), "bb.txt", "cc.txt", 1))));
    }

    @Test
    @DisplayName("obyčejný archiv projde a jiná chyba se za nejednoznačný obsah nevydává")
    void othersAreNot() throws Exception {
        assertEquals(2, ZipUtils.getInstance().extractContainerContent(
                new InMemoryDocument(zip("aa.txt", "bb.txt"), "a.asice")).size());
        assertFalse(AmbiguousContainer.isCause(new IllegalInputException("Zip Bomb detected")));
        assertFalse(AmbiguousContainer.isCause(new RuntimeException("Central Directory")));
        assertFalse(AmbiguousContainer.isCause(null));
    }
}
