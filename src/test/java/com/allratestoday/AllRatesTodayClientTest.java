package com.allratestoday;

import static org.junit.jupiter.api.Assertions.*;

import com.sun.net.httpserver.HttpServer;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

class AllRatesTodayClientTest {
    private HttpServer server;
    private String seenPath;
    private String seenAuth;
    private int status = 200;
    private String body = "[]";

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", x -> {
            seenPath = x.getRequestURI().toString();
            seenAuth = x.getRequestHeaders().getFirst("Authorization");
            byte[] b = body.getBytes(StandardCharsets.UTF_8);
            x.sendResponseHeaders(status, b.length);
            x.getResponseBody().write(b);
            x.close();
        });
        server.start();
    }

    @AfterEach
    void stop() { server.stop(0); }

    private AllRatesTodayClient client(String key) {
        return new AllRatesTodayClient(key, HttpClient.newHttpClient(), "http://127.0.0.1:" + server.getAddress().getPort());
    }

    @Test
    void rate() throws Exception {
        body = "[{\"rate\":0.91234567,\"source\":\"USD\",\"target\":\"EUR\",\"time\":\"2026-12-29T14:00:00+0000\"}]";
        MarketRate r = client("k").getRate("usd", " eur ");
        assertEquals(new BigDecimal("0.91234567"), r.getRate());
        assertEquals(14, r.getTime().getHour());
        assertEquals("/api/v1/rates?source=USD&target=EUR", seenPath);
        assertEquals("Bearer k", seenAuth);
    }

    @Test
    void timeFormats() {
        for (String t : new String[] {"2026-12-29T14:00:00Z", "2026-12-29T14:00:00.123Z", "2026-12-29T14:00:00+00:00", "2026-12-29T14:00:00+0000"}) {
            assertEquals(14, AllRatesTodayClient.parseTime(t).getHour(), t);
        }
    }

    @Test
    void allTargets() throws Exception {
        assertTrue(client("k").getRates("USD").isEmpty());
        assertEquals("/api/v1/rates?source=USD", seenPath);
    }

    @Test
    void officialPaths() throws Exception {
        body = "{\"bank\":\"hmrc\",\"rate_date\":\"2026-12-01\",\"rates\":[]}";
        client("k").getOfficialRates("HMRC");
        assertEquals("/api/v1/central-bank/hmrc/latest", seenPath);
        client(null).getOfficialRates("hmrc");
        assertEquals("/api/open/central-bank/hmrc", seenPath);
        assertNull(seenAuth);
    }

    @Test
    void errors() {
        status = 502;
        body = "<html>";
        AllRatesTodayException e = assertThrows(AllRatesTodayException.class, () -> client("k").getRate("USD", "EUR"));
        assertEquals(502, e.getStatusCode());
        assertEquals("HTTP 502", e.getMessage());
        status = 429;
        body = "{\"error\":\"Too many requests\"}";
        assertEquals("Too many requests", assertThrows(AllRatesTodayException.class, () -> client("k").getRate("USD", "EUR")).getMessage());
        status = 200;
        body = "[]";
        assertThrows(AllRatesTodayException.class, () -> client("k").getRate("USD", "EUR"));
        body = "<html>";
        assertThrows(AllRatesTodayException.class, () -> client("k").getRate("USD", "EUR"));
    }

    @Test
    void badInput() {
        assertThrows(IllegalStateException.class, () -> client(null).getRate("USD", "EUR"));
        assertThrows(IllegalArgumentException.class, () -> client("k").getRate("US", "EUR"));
        assertThrows(IllegalArgumentException.class, () -> client(null).getOfficialRates(" "));
    }

    @Test
    @Tag("live")
    void live() throws Exception {
        OfficialTable t = new AllRatesTodayClient().getOfficialRates("ecb");
        assertTrue(t.find("USD").orElseThrow().getValue().signum() > 0);
        assertNotNull(t.getRateDate());
        assertEquals(401, assertThrows(AllRatesTodayException.class,
                () -> new AllRatesTodayClient("invalid").getRate("USD", "EUR")).getStatusCode());
    }
}
