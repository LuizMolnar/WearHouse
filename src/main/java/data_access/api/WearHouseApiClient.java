package data_access.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Shared HTTP plumbing for the Wear House API: base URL, optional API key, timeouts,
 * error mapping and JSON parsing. The three adapters build on top of it.
 *
 * <p>Errors: a 4xx answer (except 401) becomes an {@link IllegalArgumentException} carrying the
 * server's message, which the app shows to the user. Everything else (401, 5xx, timeouts,
 * connection failures, malformed answers) becomes an {@link IllegalStateException}.
 */
public final class WearHouseApiClient {
    static final String INVALID_RESPONSE = "The Wear House API sent an invalid response.";
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration DEFAULT_REQUEST_TIMEOUT = Duration.ofSeconds(30);

    private final String baseUrl;
    private final String apiKey;
    private final Duration requestTimeout;
    private final HttpClient http;

    /**
     * @param baseUrl e.g. "http://localhost:8000"
     * @param apiKey  sent as X-Api-Key; null or blank sends no key
     */
    public WearHouseApiClient(String baseUrl, String apiKey) {
        this(baseUrl, apiKey, DEFAULT_REQUEST_TIMEOUT);
    }

    public WearHouseApiClient(String baseUrl, String apiKey, Duration requestTimeout) {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalArgumentException("The Wear House API URL is missing.");
        }
        String trimmed = baseUrl.trim();
        this.baseUrl = trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
        this.apiKey = apiKey == null || apiKey.isBlank() ? null : apiKey.trim();
        this.requestTimeout = requestTimeout;
        this.http = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build();
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    /** GET /v1/info: which models the server runs. */
    public ApiInfo info() {
        JsonObject json = parseObject(send(request("/v1/info").GET()));
        return new ApiInfo(
                optionalString(json, "apiVersion"),
                requireString(json, "embeddingModel"),
                requireInt(json, "embeddingDimension"),
                optionalString(json, "backgroundModel"));
    }

    /** POST raw image bytes; returns the raw response body (e.g. a PNG). */
    public byte[] postImage(String path, byte[] image, String contentType) {
        return send(request(path)
                .header("Content-Type", contentType)
                .POST(HttpRequest.BodyPublishers.ofByteArray(image)));
    }

    /** POST raw image bytes; returns the JSON object the server answered with. */
    public JsonObject postImageForJson(String path, byte[] image, String contentType) {
        return parseObject(postImage(path, image, contentType));
    }

    /** POST a JSON object; returns the JSON object the server answered with. */
    public JsonObject postJson(String path, JsonObject body) {
        byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
        return parseObject(send(request(path)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofByteArray(bytes))));
    }

    private HttpRequest.Builder request(String path) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(requestTimeout);
        if (apiKey != null) {
            builder.header("X-Api-Key", apiKey);
        }
        return builder;
    }

    private byte[] send(HttpRequest.Builder builder) {
        HttpResponse<byte[]> response;
        try {
            response = http.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray());
        } catch (IOException ex) {
            throw new IllegalStateException("The Wear House API could not be reached at " + baseUrl + ".", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("The request to the Wear House API was interrupted.", ex);
        }
        int status = response.statusCode();
        if (status == 200) {
            return response.body();
        }
        String message = errorMessage(response.body());
        if (status >= 400 && status < 500 && status != 401) {
            throw new IllegalArgumentException(message != null ? message
                    : "The Wear House API rejected the request (HTTP " + status + ").");
        }
        throw new IllegalStateException("Wear House API error (HTTP " + status + ")"
                + (message != null ? ": " + message : "."));
    }

    /** Reads {"error":{"message":...}} if present; null otherwise. */
    private static String errorMessage(byte[] body) {
        try {
            JsonObject json = JsonParser.parseString(new String(body, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonElement message = json.getAsJsonObject("error").get("message");
            return message != null && message.isJsonPrimitive() ? message.getAsString() : null;
        } catch (JsonParseException | IllegalStateException | ClassCastException | NullPointerException ex) {
            return null;
        }
    }

    // ---------- JSON helpers shared by the adapters ----------

    static JsonObject parseObject(byte[] body) {
        try {
            JsonElement element = JsonParser.parseString(new String(body, StandardCharsets.UTF_8));
            if (!element.isJsonObject()) {
                throw new IllegalStateException(INVALID_RESPONSE);
            }
            return element.getAsJsonObject();
        } catch (JsonParseException ex) {
            throw new IllegalStateException(INVALID_RESPONSE, ex);
        }
    }

    static String requireString(JsonObject json, String name) {
        JsonElement value = json.get(name);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
            throw new IllegalStateException(INVALID_RESPONSE + " Missing \"" + name + "\".");
        }
        return value.getAsString();
    }

    static JsonArray requireArray(JsonObject json, String name) {
        JsonElement value = json.get(name);
        if (value == null || !value.isJsonArray()) {
            throw new IllegalStateException(INVALID_RESPONSE + " Missing \"" + name + "\".");
        }
        return value.getAsJsonArray();
    }

    static double requireNumber(JsonElement value, String name) {
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
            throw new IllegalStateException(INVALID_RESPONSE + " \"" + name + "\" is not a number.");
        }
        return value.getAsDouble();
    }

    private static int requireInt(JsonObject json, String name) {
        double number = requireNumber(json.get(name), name);
        if (number != Math.rint(number) || number <= 0) {
            throw new IllegalStateException(INVALID_RESPONSE + " \"" + name + "\" must be a positive integer.");
        }
        return (int) number;
    }

    private static String optionalString(JsonObject json, String name) {
        JsonElement value = json.get(name);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
    }
}
