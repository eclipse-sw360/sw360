/*
 * Copyright Siemens AG, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.rest.resourceserver.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.eclipse.sw360.datahandler.common.CommonUtils;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

/**
 * Central manager for SW360 API response caching.
 * Supports per-variant (per-role) caching. Each UserGroup gets its own cache file.
 */
@Service
public class ApiResponseCacheManager {

    private static final Logger log = LogManager.getLogger(ApiResponseCacheManager.class);

    /** Default variant when no per-role caching is needed. */
    public static final String DEFAULT_VARIANT = "default";

    /** Separator for composite cache keys (endpoint_variant). */
    private static final String VARIANT_SEPARATOR = "_";

    private static final String SW360_PROPERTIES_FILE_PATH = "/sw360.properties";
    private static final String CONFIG_GLOBAL_ENABLED = "rest.cache.enabled";
    private static final String CONFIG_GLOBAL_DIRECTORY = "rest.cache.directory";
    private static final String DEFAULT_CACHE_DIRECTORY = "/var/cache/sw360";
    private static final long DEFAULT_TTL_SECONDS = 86400;
    private static final long DEFAULT_MAX_STALE_SECONDS = 300;

    /** Composite key: "ENDPOINT_variant" → cache instance. Created lazily per variant. */
    private final Map<String, ResponseCache<?>> caches = new ConcurrentHashMap<>();

    /** Per-endpoint config (shared across variants). */
    private final Map<CachedEndpoint, CacheConfiguration> configs = new EnumMap<>(CachedEndpoint.class);

    private final ObjectMapper objectMapper;
    private final AtomicBoolean initialized = new AtomicBoolean(false);

    private Properties cacheProperties;
    private boolean globalCacheEnabled;
    private String cacheDirectory;

    public ApiResponseCacheManager() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.findAndRegisterModules();
    }

    private void ensureInitialized() {
        if (initialized.compareAndSet(false, true)) {
            cacheProperties = CommonUtils.loadProperties(
                    ApiResponseCacheManager.class, SW360_PROPERTIES_FILE_PATH, true);

            this.globalCacheEnabled = Boolean.parseBoolean(
                    cacheProperties.getProperty(CONFIG_GLOBAL_ENABLED, "false").trim());
            this.cacheDirectory = cacheProperties.getProperty(CONFIG_GLOBAL_DIRECTORY, DEFAULT_CACHE_DIRECTORY);

            if (CommonUtils.isNullEmptyOrWhitespace(this.cacheDirectory)) {
                this.cacheDirectory = DEFAULT_CACHE_DIRECTORY;
            }

            if (!globalCacheEnabled) {
                log.info("API Response Cache disabled (set {}=true to enable)", CONFIG_GLOBAL_ENABLED);
                return;
            }

            log.info("Initializing API Response Cache (directory: {})", cacheDirectory);

            for (CachedEndpoint endpoint : CachedEndpoint.values()) {
                CacheConfiguration config = loadConfiguration(endpoint);
                configs.put(endpoint, config);
                log.info("Cache {} initialized (enabled={}, ttl={}s)",
                        endpoint, config.isEnabled(), config.getTtlSeconds());
            }
        }
    }

    private CacheConfiguration loadConfiguration(CachedEndpoint endpoint) {
        String prefix = endpoint.getPropertyPrefix() + ".";

        boolean enabled = globalCacheEnabled &&
                Boolean.parseBoolean(cacheProperties.getProperty(prefix + "enabled", "false"));

        // Per-role caching: defaults to enum value, can be overridden via properties
        boolean perRoleCaching = Boolean.parseBoolean(
                cacheProperties.getProperty(prefix + "per.role.caching",
                        String.valueOf(endpoint.isPerRoleCaching())));

        long ttlSeconds = Long.parseLong(
                cacheProperties.getProperty(prefix + "ttl.seconds", String.valueOf(DEFAULT_TTL_SECONDS)));
        long maxStaleSeconds = Long.parseLong(
                cacheProperties.getProperty(prefix + "max.stale.seconds", String.valueOf(DEFAULT_MAX_STALE_SECONDS)));

        return CacheConfiguration.builder()
                .endpoint(endpoint)
                .enabled(enabled)
                .perRoleCaching(perRoleCaching)
                .ttlSeconds(ttlSeconds)
                .maxStaleSeconds(maxStaleSeconds)
                .cacheDirectory(Paths.get(cacheDirectory))
                .build();
    }


    /**
     * Get cache for endpoint with a specific variant (e.g. user role).
     * Cache instances are created lazily per variant.
     */
    @SuppressWarnings("unchecked")
    public <T> ResponseCache<T> getCache(CachedEndpoint endpoint, String variant) {
        ensureInitialized();

        CacheConfiguration config = configs.get(endpoint);
        if (config == null || !config.isEnabled()) {
            CacheConfiguration disabledConfig = CacheConfiguration.builder()
                    .endpoint(endpoint).enabled(false)
                    .cacheDirectory(Paths.get(DEFAULT_CACHE_DIRECTORY))
                    .build();
            return new FileBasedResponseCache<>(endpoint, disabledConfig, objectMapper, variant);
        }

        String compositeKey = compositeKey(endpoint, variant);
        return (ResponseCache<T>) caches.computeIfAbsent(compositeKey, k -> {
            log.info("Creating cache instance for {} variant={}", endpoint, variant);
            return new FileBasedResponseCache<>(endpoint, config, objectMapper, variant);
        });
    }

    public boolean isEndpointEnabled(CachedEndpoint endpoint) {
        ensureInitialized();
        CacheConfiguration config = configs.get(endpoint);
        return config != null && config.isEnabled();
    }

    /**
     * Check if per-role caching is enabled for this endpoint.
     * Reads from configuration (property override or enum default).
     */
    public boolean isPerRoleCachingEnabled(CachedEndpoint endpoint) {
        ensureInitialized();
        CacheConfiguration config = configs.get(endpoint);
        return config != null && config.isPerRoleCaching();
    }

    /**
     * Get statistics for all variants of all endpoints by scanning disk.
     */
    public List<CacheStatistics> getAllVariantStatistics() {
        ensureInitialized();
        List<CacheStatistics> allStats = new ArrayList<>();
        for (CachedEndpoint endpoint : CachedEndpoint.values()) {
            allStats.addAll(getEndpointVariantStatistics(endpoint));
        }
        return allStats;
    }

    /**
     * Get statistics for all variants of a specific endpoint by scanning disk.
     * Returns stats even if cache is disabled (for admin visibility of orphan files).
     */
    public List<CacheStatistics> getEndpointVariantStatistics(CachedEndpoint endpoint) {
        ensureInitialized();

        CacheConfiguration config = configs.get(endpoint);
        // Use endpoint config if available, otherwise create a minimal config for scanning
        if (config == null) {
            config = CacheConfiguration.builder()
                    .endpoint(endpoint)
                    .enabled(false)
                    .cacheDirectory(Paths.get(cacheDirectory))
                    .build();
        }

        return scanCacheFilesForEndpoint(endpoint, config);
    }


    /**
     * Scan cache directory for files matching endpoint's cacheKey pattern.
     * Returns stats for each variant found on disk.
     */
    private List<CacheStatistics> scanCacheFilesForEndpoint(CachedEndpoint endpoint, CacheConfiguration config) {
        List<CacheStatistics> variantStats = new ArrayList<>();
        Path cacheDir = config.getCacheDirectory();

        if (!java.nio.file.Files.exists(cacheDir)) {
            return variantStats;
        }

        String cacheKeyPrefix = endpoint.getCacheKey() + "-";

        try (var stream = java.nio.file.Files.list(cacheDir)) {
            stream.filter(p -> p.getFileName().toString().startsWith(cacheKeyPrefix))
                    .filter(p -> p.getFileName().toString().endsWith(".json"))
                    .forEach(cacheFile -> {
                        // Extract variant from filename: "releases-all-details-ADMIN.json" → "ADMIN"
                        String fileName = cacheFile.getFileName().toString();
                        String variant = fileName
                                .substring(cacheKeyPrefix.length(), fileName.length() - 5); // remove ".json"

                        // Get or create cache instance for this variant
                        ResponseCache<?> cache = getCache(endpoint, variant);
                        variantStats.add(cache.getStatistics());
                    });
        } catch (Exception e) {
            log.error("Failed to scan cache files for {}: {}", endpoint, e.getMessage(), e);
        }

        return variantStats;
    }


    /**
     * Invalidate ALL variants of all endpoints.
     * Scans disk for cache files to ensure all variants are invalidated,
     * including those not currently loaded in memory.
     * Also deletes files even if cache is currently disabled (files may exist from previous config).
     */
    public void invalidateAll() {
        ensureInitialized();

        // First, invalidate any in-memory cache instances
        caches.values().forEach(ResponseCache::invalidate);
        int inMemoryCount = caches.size();

        // Also scan disk for cache files that may not be in memory
        int diskFilesDeleted = 0;
        Path cacheDir = Paths.get(cacheDirectory);
        for (CachedEndpoint endpoint : CachedEndpoint.values()) {
            diskFilesDeleted += invalidateCacheFilesOnDisk(endpoint, cacheDir);
        }

        log.info("All API response caches invalidated ({} in-memory variants, {} files on disk)",
                inMemoryCount, diskFilesDeleted);
    }

    /**
     * Invalidate ALL variants of a specific endpoint.
     * Scans disk for cache files to ensure all variants are invalidated,
     * including those not currently loaded in memory.
     * Also deletes files even if cache is currently disabled (files may exist from previous config).
     */
    public void invalidate(CachedEndpoint endpoint) {
        ensureInitialized();

        // First, invalidate any in-memory cache instances
        String prefix = endpoint.name() + VARIANT_SEPARATOR;
        List<Map.Entry<String, ResponseCache<?>>> entriesToInvalidate = caches.entrySet().stream()
                .filter(e -> e.getKey().startsWith(prefix))
                .collect(Collectors.toList());

        entriesToInvalidate.forEach(e -> e.getValue().invalidate());

        // Also scan disk for cache files that may not be in memory
        // Use config if available, otherwise use default directory
        CacheConfiguration config = configs.get(endpoint);
        Path cacheDir = (config != null) ? config.getCacheDirectory() : Paths.get(cacheDirectory);
        int diskFilesDeleted = invalidateCacheFilesOnDisk(endpoint, cacheDir);

        log.info("Cache invalidated for {} ({} in-memory variants, {} files on disk)",
                endpoint, entriesToInvalidate.size(), diskFilesDeleted);
    }

    /**
     * Scan disk and delete all cache files for a specific endpoint.
     * This ensures cache files are deleted even if they weren't loaded in memory.
     *
     * @return number of cache file pairs (json+meta) deleted
     */
    private int invalidateCacheFilesOnDisk(CachedEndpoint endpoint, Path cacheDir) {
        if (!java.nio.file.Files.exists(cacheDir)) {
            return 0;
        }

        String cacheKeyPrefix = endpoint.getCacheKey() + "-";
        int deletedCount = 0;

        try (var stream = java.nio.file.Files.list(cacheDir)) {
            List<Path> filesToDelete = stream
                    .filter(p -> {
                        String fileName = p.getFileName().toString();
                        return fileName.startsWith(cacheKeyPrefix) &&
                                (fileName.endsWith(".json") || fileName.endsWith(".meta") || fileName.endsWith(".json.tmp"));
                    })
                    .collect(Collectors.toList());

            for (Path file : filesToDelete) {
                try {
                    java.nio.file.Files.deleteIfExists(file);
                    if (file.toString().endsWith(".json")) {
                        deletedCount++;
                    }
                    log.debug("Deleted cache file: {}", file);
                } catch (Exception e) {
                    log.warn("Failed to delete cache file {}: {}", file, e.getMessage());
                }
            }
        } catch (Exception e) {
            log.error("Failed to scan cache directory for {}: {}", endpoint, e.getMessage(), e);
        }

        return deletedCount;
    }

    /**
     * Invalidate a specific variant of an endpoint.
     * Deletes cache files from disk even if not loaded in memory or cache is disabled.
     */
    public void invalidate(CachedEndpoint endpoint, String variant) {
        ensureInitialized();
        String compositeKey = compositeKey(endpoint, variant);
        ResponseCache<?> cache = caches.get(compositeKey);
        if (cache != null) {
            cache.invalidate();
            log.info("Cache invalidated for {} variant={}", endpoint, variant);
        } else {
            // Cache not in memory, but may exist on disk - delete files directly
            deleteVariantCacheFiles(endpoint, variant);
            log.info("Cache files deleted for {} variant={} (not in memory)", endpoint, variant);
        }
    }

    /**
     * Delete cache files for a specific variant of an endpoint.
     */
    private void deleteVariantCacheFiles(CachedEndpoint endpoint, String variant) {
        Path cacheDir = Paths.get(cacheDirectory);
        String baseName = endpoint.getCacheKey() + "-" + variant;

        try {
            Files.deleteIfExists(cacheDir.resolve(baseName + ".json"));
            Files.deleteIfExists(cacheDir.resolve(baseName + ".meta"));
            Files.deleteIfExists(cacheDir.resolve(baseName + ".json.tmp"));
        } catch (Exception e) {
            log.warn("Failed to delete cache files for {} variant={}: {}", endpoint, variant, e.getMessage());
        }
    }

    /**
     * Invalidate all component-related API response caches.
     *
     * @param reason The operation that triggered cache invalidation (for logging/tracking)
     */
    public void invalidateComponentCaches(String reason) {
        log.info("Invalidating component caches. Reason: {}", reason);
        invalidate(CachedEndpoint.COMPONENTS_ALL_DETAILS);
        invalidate(CachedEndpoint.COMPONENTS_WITHOUT_DETAILS);
    }

    /**
     * Invalidate all release-related API response caches.
     *
     * @param reason The operation that triggered cache invalidation (for logging/tracking)
     */
    public void invalidateReleaseCaches(String reason) {
        log.info("Invalidating release caches. Reason: {}", reason);
        invalidate(CachedEndpoint.RELEASES_ALL_DETAILS);
        invalidate(CachedEndpoint.RELEASES_WITHOUT_DETAILS);
    }

    public boolean isEnabled() {
        ensureInitialized();
        return globalCacheEnabled;
    }

    private static String compositeKey(CachedEndpoint endpoint, String variant) {
        return endpoint.name() + VARIANT_SEPARATOR + variant;
    }
}
