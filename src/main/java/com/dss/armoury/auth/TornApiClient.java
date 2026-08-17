package com.dss.armoury.auth;

import com.dss.armoury.config.ArmouryProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Resolves a member's public Torn API key to {id, name, factionId} via the Torn
 * API, and caches the result. The Torn API is effectively our identity provider.
 *
 * Raw keys are never stored: the cache is keyed by a SHA-256 of the key, and the
 * key itself is only held for the duration of the outbound call.
 */
@Component
public class TornApiClient {

    private static final Logger log = LoggerFactory.getLogger(TornApiClient.class);

    private final ArmouryProperties props;
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    private record CacheEntry(Optional<TornIdentity> identity, Instant at) {}

    private final ConcurrentHashMap<String, CacheEntry> cache = new ConcurrentHashMap<>();

    public TornApiClient(ArmouryProperties props) {
        this.props = props;
    }

    public Optional<TornIdentity> resolve(String tornKey) {
        if (tornKey == null || tornKey.isBlank()) return Optional.empty();

        final String cacheKey = sha256(tornKey);
        final CacheEntry cached = cache.get(cacheKey);
        final long ttlMs = Math.max(1, props.getIdentityCacheMinutes()) * 60_000L;
        if (cached != null && (Instant.now().toEpochMilli() - cached.at().toEpochMilli()) < ttlMs) {
            return cached.identity();
        }

        Optional<TornIdentity> result = fetch(tornKey);
        // Negative results are cached too (shorter conceptual value, same TTL is
        // acceptable) so a bad/expired key doesn't hammer the Torn API on every
        // request during a page scan.
        cache.put(cacheKey, new CacheEntry(result, Instant.now()));
        return result;
    }

    private Optional<TornIdentity> fetch(String tornKey) {
        try {
            // 'profile' returns player_id, name and faction in a single public-key call.
            URI uri = URI.create(props.getTornApiBase()
                    + "/user/?selections=profile&key=" + tornKey);

            HttpRequest req = HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(10))
                    .header("Accept", "application/json")
                    .GET()
                    .build();

            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                log.debug("Torn API HTTP {} resolving identity", resp.statusCode());
                return Optional.empty();
            }

            JsonNode root = mapper.readTree(resp.body());
            if (root.has("error")) {
                // e.g. code 2 (incorrect key), 5 (rate limited), 13 (owner inactive).
                log.debug("Torn API error resolving identity: {}", root.get("error"));
                return Optional.empty();
            }

            long userId = root.path("player_id").asLong(0);
            String name = root.path("name").asText(null);
            if (userId <= 0 || name == null) return Optional.empty();

            long factionId = root.path("faction").path("faction_id").asLong(0);
            Long faction = factionId > 0 ? factionId : null;

            return Optional.of(new TornIdentity(userId, name, faction));
        } catch (Exception e) {
            log.debug("Torn API call failed: {}", e.toString());
            return Optional.empty();
        }
    }

    private static String sha256(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            // Fall back to identity — worst case the cache is keyed by the raw key.
            return s;
        }
    }
}
