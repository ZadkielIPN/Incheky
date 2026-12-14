package org.handel.incheki.service.impl;

import lombok.RequiredArgsConstructor;
import org.handel.incheki.config.JwtProperties;
import org.handel.incheki.exceptions.RateLimitExceededException;
import org.handel.incheki.service.AccountRateLimitService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class AccountRateLimitServiceImpl implements AccountRateLimitService {
    private static final String UPSERT_SQL = """
            insert into auth_rate_limit_windows (bucket_hash, window_start, request_count)
            values (?, ?, 1)
            on duplicate key update request_count = request_count + 1
            """;

    private final JdbcTemplate jdbcTemplate;
    private final JwtProperties jwtProperties;

    @Override
    public void assertAllowed(String action, String subject, String clientIp, int limit, Duration window) {
        Bucket bucket = bucket(action, subject, clientIp, window);
        Integer count = jdbcTemplate.query(
                "select request_count from auth_rate_limit_windows where bucket_hash = ? and window_start = ?",
                resultSet -> resultSet.next() ? resultSet.getInt(1) : 0,
                bucket.hash(),
                java.sql.Timestamp.from(bucket.start()));
        if (count >= limit) {
            throw exceeded(bucket.end());
        }
    }

    @Override
    public void consume(String action, String subject, String clientIp, int limit, Duration window) {
        Bucket bucket = bucket(action, subject, clientIp, window);
        int count = increment(bucket);
        if (count > limit) {
            throw exceeded(bucket.end());
        }
    }

    @Override
    public void recordFailure(String action, String subject, String clientIp, int limit, Duration window) {
        Bucket bucket = bucket(action, subject, clientIp, window);
        increment(bucket);
    }

    @Scheduled(fixedDelayString = "${security.account.rate-limit-cleanup-ms:3600000}")
    @Transactional
    public void removeExpiredWindows() {
        jdbcTemplate.update(
                "delete from auth_rate_limit_windows where window_start < ?",
                java.sql.Timestamp.from(Instant.now().minus(Duration.ofHours(25))));
    }

    private int increment(Bucket bucket) {
        jdbcTemplate.update(UPSERT_SQL, bucket.hash(), java.sql.Timestamp.from(bucket.start()));
        Integer count = jdbcTemplate.query(
                "select request_count from auth_rate_limit_windows where bucket_hash = ? and window_start = ?",
                resultSet -> resultSet.next() ? resultSet.getInt(1) : 0,
                bucket.hash(),
                java.sql.Timestamp.from(bucket.start()));
        return count;
    }

    private Bucket bucket(String action, String subject, String clientIp, Duration window) {
        long seconds = window.toSeconds();
        if (seconds <= 0) {
            throw new IllegalArgumentException("La ventana de límite debe ser positiva");
        }
        String normalizedIp = clientIp == null || clientIp.isBlank() ? "unknown" : clientIp.trim();
        String hash = hmac(action + "|" + subject + "|" + normalizedIp);
        long now = Instant.now().getEpochSecond();
        long startSeconds = Math.floorDiv(now, seconds) * seconds;
        Instant start = Instant.ofEpochSecond(startSeconds);
        return new Bucket(hash, start, start.plusSeconds(seconds));
    }

    private String hmac(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            byte[] key = MessageDigest.getInstance("SHA-256")
                    .digest(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8));
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo calcular la clave de límite de cuenta", ex);
        }
    }

    private RateLimitExceededException exceeded(Instant resetAt) {
        Duration remaining = Duration.between(Instant.now(), resetAt);
        return new RateLimitExceededException(remaining.isNegative() || remaining.isZero()
                ? Duration.ofSeconds(1)
                : remaining);
    }

    private record Bucket(String hash, Instant start, Instant end) {
    }
}
