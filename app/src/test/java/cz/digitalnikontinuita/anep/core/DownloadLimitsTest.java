package cz.digitalnikontinuita.anep.core;

import com.sun.net.httpserver.HttpServer;
import eu.europa.esig.dss.service.http.commons.CommonsDataLoader;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Meze stahování z DSS 6.5.2 (27. 12. 2026) — viz {@code TrustConfig.applyDownloadLimits}.
 */
class DownloadLimitsTest {

    @Test
    @DisplayName("seznam CRL nad 20 MB (výchozí mez DSS 6.5.2) se stáhne celý")
    void largeCrlIsDownloaded() throws Exception {
        int size = 22 * 1024 * 1024;
        HttpServer server = HttpServer.create(
                new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/velky.crl", ex -> {
            ex.sendResponseHeaders(200, size);
            try (var out = ex.getResponseBody()) {
                out.write(new byte[size]);
            }
        });
        server.start();
        try {
            byte[] got = TrustConfig.createDataLoader(false).get(
                    "http://127.0.0.1:" + server.getAddress().getPort() + "/velky.crl");
            assertEquals(size, got.length);
        } finally {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("všechny zavaděče sdílejí jednoho démonického hlídače časového limitu")
    void sharedDaemonExecutor() {
        List<CommonsDataLoader> loaders = List.of(TrustConfig.createDataLoader(),
                TrustConfig.createOcspDataLoader(), TrustConfig.createTimestampDataLoader());
        var executor = loaders.get(0).getRequestTimeoutExecutor();
        for (CommonsDataLoader l : loaders) assertSame(executor, l.getRequestTimeoutExecutor());
        assertTrue(executor.getThreadFactory().newThread(() -> { }).isDaemon());
    }
}
