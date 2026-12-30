package com.allratestoday;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Client for the AllRatesToday exchange rate API. Instances are thread safe. */
public final class AllRatesTodayClient {
    private static final String DEFAULT_BASE_URL = "https://allratestoday.com";
    private static final Gson GSON = new Gson();
    private static final Type RATE_LIST = new TypeToken<List<MarketRate>>() {}.getType();
    private static final DateTimeFormatter TIME = new DateTimeFormatterBuilder()
            .append(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
            .optionalStart().appendOffset("+HH:MM", "Z").optionalEnd()
            .optionalStart().appendOffset("+HHMM", "Z").optionalEnd()
            .toFormatter(Locale.ROOT);

    private final HttpClient http;
    private final String baseUrl;
    private final String apiKey;

    /** Creates a client without an API key, for the official sources that are open. */
    public AllRatesTodayClient() {
        this(null);
    }

    /**
     * Creates a client.
     *
     * @param apiKey API key; needed for mid-market rates and for some official sources
     */
    public AllRatesTodayClient(String apiKey) {
        this(apiKey, HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build());
    }

    /**
     * Creates a client with your own HttpClient, for example one with a proxy.
     *
     * @param apiKey API key, or null
     * @param httpClient the HTTP client to use
     */
    public AllRatesTodayClient(String apiKey, HttpClient httpClient) {
        this(apiKey, httpClient, DEFAULT_BASE_URL);
    }

    AllRatesTodayClient(String apiKey, HttpClient httpClient, String baseUrl) {
        this.apiKey = apiKey == null || apiKey.isBlank() ? null : apiKey.trim();
        this.http = httpClient;
        this.baseUrl = baseUrl;
    }

    /**
     * Gets the latest official table of a central bank or tax authority.
     *
     * @param bank source code, for example "ecb"
     * @return the table
     * @throws IOException on a network or API error
     * @throws InterruptedException when the thread is interrupted
     */
    public OfficialTable getOfficialRates(String bank) throws IOException, InterruptedException {
        if (bank == null || bank.isBlank()) throw new IllegalArgumentException("Bank code is required.");
        String code = URLEncoder.encode(bank.trim().toLowerCase(Locale.ROOT), StandardCharsets.UTF_8);
        return apiKey == null
                ? get("/api/open/central-bank/" + code, OfficialTable.class)
                : get("/api/v1/central-bank/" + code + "/latest", OfficialTable.class);
    }

    /**
     * Gets mid-market rates.
     *
     * @param source source currency code
     * @param targets target currency codes; none means all currencies
     * @return the rates
     * @throws IOException on a network or API error
     * @throws InterruptedException when the thread is interrupted
     */
    public List<MarketRate> getRates(String source, String... targets) throws IOException, InterruptedException {
        String path = "/api/v1/rates?source=" + code(source);
        if (targets.length > 0) {
            path += "&target=" + Stream.of(targets).map(AllRatesTodayClient::code).collect(Collectors.joining(","));
        }
        if (apiKey == null) {
            throw new IllegalStateException(
                    "Mid-market rates need an API key. Get a free API key at https://allratestoday.com/register");
        }
        return get(path, RATE_LIST);
    }

    /**
     * Gets one mid-market rate.
     *
     * @param source source currency code
     * @param target target currency code
     * @return the rate
     * @throws IOException on a network or API error
     * @throws InterruptedException when the thread is interrupted
     */
    public MarketRate getRate(String source, String target) throws IOException, InterruptedException {
        List<MarketRate> rates = getRates(source, target);
        if (rates.isEmpty()) {
            throw new AllRatesTodayException(200, "No rate returned for " + source + "/" + target + ".");
        }
        return rates.get(0);
    }

    static OffsetDateTime parseTime(String value) {
        return OffsetDateTime.parse(value, TIME);
    }

    private static String code(String value) {
        String code = value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
        if (!code.matches("[A-Z]{3}")) throw new IllegalArgumentException("Use a 3-letter currency code.");
        return code;
    }

    private <T> T get(String path, Type type) throws IOException, InterruptedException {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(30))
                .header("Accept", "application/json");
        if (apiKey != null) request.header("Authorization", "Bearer " + apiKey);
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        int status = response.statusCode();
        if (status < 200 || status > 299) throw new AllRatesTodayException(status, errorText(response.body(), status));
        T result;
        try {
            result = GSON.fromJson(response.body(), type);
        } catch (JsonParseException e) {
            throw new AllRatesTodayException(status, "The response is not valid JSON.");
        }
        if (result == null) throw new AllRatesTodayException(status, "Empty response.");
        return result;
    }

    private static String errorText(String body, int status) {
        try {
            JsonElement root = JsonParser.parseString(body);
            if (root.isJsonObject()) {
                JsonObject object = root.getAsJsonObject();
                for (String name : new String[] {"message", "error"}) {
                    JsonElement value = object.get(name);
                    if (value != null && value.isJsonPrimitive()) return value.getAsString();
                }
            }
        } catch (JsonParseException ignored) {
            // not JSON, for example an HTML error page
        }
        return "HTTP " + status;
    }
}
