package com.core.kenny.demo.flashsaledemo.service;

import com.core.kenny.demo.flashsaledemo.entity.User;
import com.core.kenny.demo.flashsaledemo.exception.BusinessException;
import com.core.kenny.demo.flashsaledemo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * Service for managing user-related data with high-performance caching.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {
    private final UserRepository userRepository;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final String USER_CACHE_PREFIX = "user:identity:";
    private static final long CACHE_TTL = 10; // 10 minutes

    /**
     * Finds a user by email or phone with a Cache-Aside strategy.
     */
    public User findUserByIdentity(String identity) {
        String cacheKey = USER_CACHE_PREFIX + identity;

        // 1. Try to fetch from Redis Cache
        try {
            User cachedUser = (User) redisTemplate.opsForValue().get(cacheKey);
            if (cachedUser != null) {
                log.debug("Cache Hit for identity: {}", identity);
                return cachedUser;
            }
        } catch (Exception e) {
            log.error("Redis unreachable, falling back to Database", e);
        }

        // 2. Fetch from Database if Cache Miss
        log.info("Cache Miss. Querying database for identity: {}", identity);
        User user = userRepository.findByIdentity(identity)
                .orElseThrow(() -> new BusinessException("User not found with identity: " + identity));

        // 3. Store back to Redis for future requests (with a TTL)
        try {
            // We set a TTL (Time To Live) to prevent stale data and free up Redis memory
            redisTemplate.opsForValue().set(cacheKey, user, CACHE_TTL, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.error("Failed to update cache for identity: {}", identity);
        }

        return user;
    }

    /**
     * Finds a user by email or phone with a Cache-Aside strategy.
     */
    public User findUserById(Long userId) {
        String cacheKey = USER_CACHE_PREFIX + ":id:" + userId;

        // 1. Try to fetch from Redis Cache
        try {
            User cachedUser = (User) redisTemplate.opsForValue().get(cacheKey);
            if (cachedUser != null) {
                log.debug("Cache Hit for userId: {}", userId);
                return cachedUser;
            }
        } catch (Exception e) {
            log.error("Redis unreachable, falling back to Database", e);
        }

        // 2. Fetch from Database if Cache Miss
        log.info("Cache Miss. Querying database for userId: {}", userId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("User not found with userId: " + userId));

        // 3. Store back to Redis for future requests (with a TTL)
        try {
            // We set a TTL (Time To Live) to prevent stale data and free up Redis memory
            redisTemplate.opsForValue().set(cacheKey, user, CACHE_TTL, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.error("Failed to update cache for userId: {}", userId);
        }

        return user;
    }
}