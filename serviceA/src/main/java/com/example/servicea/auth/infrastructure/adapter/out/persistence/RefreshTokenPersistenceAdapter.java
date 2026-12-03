package com.example.servicea.auth.infrastructure.adapter.out.persistence;

import com.example.servicea.auth.application.port.out.RefreshTokenPersistencePort;
import com.example.servicea.auth.domain.RefreshToken;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Repository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Repository
@RequiredArgsConstructor
public class RefreshTokenPersistenceAdapter implements RefreshTokenPersistencePort {
    private static final String INDEX_KEY_PREFIX = "user:refresh_tokens:";
    private static final String TOKEN_KEY_PREFIX = "user:refresh_token:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public List<RefreshToken> findAllByUserIdAndValid(UUID userId) {
        if (userId == null) {
            return List.of();
        }
        String indexKey = indexKey(userId);
        long now = Instant.now().toEpochMilli();
        redisTemplate.opsForZSet().removeRangeByScore(indexKey, 0, now);

        Set<String> tokenIds = redisTemplate.opsForZSet().rangeByScore(indexKey, now, Double.POSITIVE_INFINITY);
        if (tokenIds == null || tokenIds.isEmpty()) {
            return List.of();
        }

        var validTokens = new ArrayList<RefreshToken>();
        var staleTokenIds = new ArrayList<String>();
        for (String tokenId : tokenIds) {
            String value = redisTemplate.opsForValue().get(tokenKey(userId, tokenId));
            if (value == null) {
                staleTokenIds.add(tokenId);
                continue;
            }

            RefreshToken token = deserialize(value);
            if (token.isValid()) {
                validTokens.add(token);
            } else if (token.isExpired()) {
                staleTokenIds.add(tokenId);
            }
        }

        removeFromIndex(indexKey, staleTokenIds);
        refreshIndexExpiry(indexKey);
        return List.copyOf(validTokens);
    }

    @Override
    public RefreshToken create(RefreshToken refreshToken) {
        if (refreshToken == null) {
            return null;
        }
        Duration ttl = refreshToken.getCurrentDuration();
        redisTemplate.opsForValue().setIfAbsent(
                tokenKey(
                        refreshToken.userId(),
                        refreshToken.id().toString()),
                serialize(refreshToken),
                ttl);
        String indexKey = indexKey(refreshToken.userId());
        redisTemplate.opsForZSet().add(indexKey,
                refreshToken.id().toString(), refreshToken.expireAt().toEpochMilli());
        refreshIndexExpiry(indexKey);
        return refreshToken;
    }

    @Override
    public RefreshToken update(RefreshToken refreshToken) {
        if (refreshToken == null) {
            return null;
        }

        var duration = refreshToken.getCurrentDuration();

        String tokenKey = tokenKey(refreshToken.userId(), refreshToken.id().toString());
        if (!Boolean.TRUE.equals(redisTemplate.hasKey(tokenKey))) {
            return refreshToken;
        }

        String serialized = serialize(refreshToken);
        redisTemplate.opsForValue().set(tokenKey, serialized, duration);
        return refreshToken;
    }

    @Override
    public Optional<RefreshToken> delete(RefreshToken refreshToken) {
        if (refreshToken == null) {
            return Optional.empty();
        }
        String tokenKey = tokenKey(refreshToken.userId(), refreshToken.id().toString());
        return Optional.ofNullable(redisTemplate.opsForValue().getAndDelete(tokenKey)).map(this::deserialize);
    }

    private String indexKey(UUID userId) {
        return INDEX_KEY_PREFIX + userId.toString();
    }

    private String tokenKey(UUID userId, String tokenId) {
        return TOKEN_KEY_PREFIX + userId.toString() + ":" + tokenId;
    }

    private void removeFromIndex(String indexKey, List<String> tokenIds) {
        if (!tokenIds.isEmpty()) {
            redisTemplate.opsForZSet().remove(indexKey, tokenIds.toArray());
        }
    }

    private void refreshIndexExpiry(String indexKey) {
        Set<ZSetOperations.TypedTuple<String>> lastToken =
                redisTemplate.opsForZSet().reverseRangeWithScores(indexKey, 0, 0);
        if (lastToken == null || lastToken.isEmpty()) {
            redisTemplate.delete(indexKey);
            return;
        }

        double latestExpiry = lastToken.iterator().next().getScore();
        long ttlMillis = (long) latestExpiry - Instant.now().toEpochMilli();
        if (ttlMillis <= 0) {
            redisTemplate.delete(indexKey);
            return;
        }
        redisTemplate.expire(indexKey, ttlMillis, TimeUnit.MILLISECONDS);
    }

    private String serialize(RefreshToken refreshToken) {
        try {
            return objectMapper.writeValueAsString(refreshToken);
        } catch (JacksonException exception) {
            throw new IllegalStateException("Failed to serialize refresh token.", exception);
        }
    }

    private RefreshToken deserialize(String value) {
        try {
            return objectMapper.readValue(value, RefreshToken.class);
        } catch (JacksonException exception) {
            throw new IllegalStateException("Failed to deserialize refresh token.", exception);
        }
    }
}
