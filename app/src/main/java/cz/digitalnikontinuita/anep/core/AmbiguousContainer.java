package cz.digitalnikontinuita.anep.core;

import eu.europa.esig.dss.spi.exception.IllegalInputException;

/**
 * Kontejner (archiv ZIP), jehož obsah není jednoznačný, a DSS ho proto odmítne ověřit.
 *
 * <p>Od DSS 6.5.2 (27. 12. 2026) se před ověřením porovnává seznam souborů na konci archivu
 * (Central Directory) s hlavičkami u souborů samých. Má-li archiv dvě položky téhož jména nebo
 * se oba výčty liší, může každý program z téhož archivu přečíst jiný soubor — podpis by pak
 * platil pro jiný obsah, než který čtenář vidí. DSS 6.5.1 takový kontejner bez upozornění
 * ověřila; 6.5.2 skončí výjimkou s anglickou větou, která čtenáři nic neřekne.
 */
public final class AmbiguousContainer {

    private AmbiguousContainer() { }

    /**
     * Odmítla DSS archiv kvůli nejednoznačnému obsahu?
     *
     * <p>Kromě typu se porovnává i znění: {@code IllegalInputException} vyhazuje DSS i z jiných
     * příčin (třeba u podezření na „ZIP bombu“) a ty se sem počítat nesmějí.
     */
    public static boolean isCause(Throwable ex) {
        for (Throwable t = ex; t != null; t = t.getCause()) {
            String message = t.getMessage();
            if (t instanceof IllegalInputException && message != null
                    && (message.contains("Central Directory")
                        || message.contains("ZIP entry in local file headers")
                        || message.contains("archive is malformed"))) {
                return true;
            }
        }
        return false;
    }

    /** Věta do stavového řádku. */
    public static String message(String fileName) {
        return "Soubor " + fileName + " nelze ověřit: obsah kontejneru není jednoznačný (dvě položky"
                + " téhož jména, nebo si soupisy souborů v archivu ZIP odporují), takže různé"
                + " programy z něj mohou přečíst různé soubory.";
    }
}
