package cloud.eppo.android.cache;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import cloud.eppo.api.AbstractAssignmentCache;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * An assignment cache that expires entries after a specified time-to-live (TTL). This is
 * particularly useful for bandit assignment caching, where a short TTL (e.g., 10 minutes) helps
 * ensure that bandit assignments are logged appropriately for each user session.
 *
 * <p>This implementation combines LRU eviction with time-based expiration, providing both memory
 * bounds and temporal freshness guarantees.
 */
public class ExpiringAssignmentCache extends AbstractAssignmentCache {

  /**
   * Creates a new ExpiringAssignmentCache.
   *
   * @param maxSize the maximum number of entries to store
   * @param ttl the time-to-live value
   * @param timeUnit the time unit for the TTL
   */
  public ExpiringAssignmentCache(int maxSize, long ttl, TimeUnit timeUnit) {
    super(new ExpiringCacheDelegate(maxSize, timeUnit.toMillis(ttl)));
  }

  private static class ExpiringCacheDelegate implements CacheDelegate {
    private final long ttlMillis;
    private final int maxSize;
    private final Map<String, CacheEntry> cache;

    ExpiringCacheDelegate(int maxSize, long ttlMillis) {
      this.maxSize = maxSize;
      this.ttlMillis = ttlMillis;
      // LinkedHashMap with access-order for LRU behavior
      this.cache =
          new LinkedHashMap<String, CacheEntry>(maxSize, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, CacheEntry> eldest) {
              return size() > ExpiringCacheDelegate.this.maxSize;
            }
          };
    }

    @Override
    public synchronized void put(String cacheKey, @NonNull String serializedEntry) {
      cleanupExpired();
      cache.put(cacheKey, new CacheEntry(serializedEntry, System.currentTimeMillis()));
    }

    @Nullable
    @Override
    public synchronized String get(String cacheKey) {
      cleanupExpired();
      CacheEntry entry = cache.get(cacheKey);
      if (entry == null || isExpired(entry)) {
        if (entry != null) {
          cache.remove(cacheKey);
        }
        return null;
      }
      return entry.value;
    }

    @Override
    public synchronized boolean putIfAbsent(String cacheKey, @NonNull String serializedEntry) {
      cleanupExpired();
      CacheEntry existing = cache.get(cacheKey);

      // If entry exists and is not expired and has the same value, don't log (return false)
      if (existing != null && !isExpired(existing) && existing.value.equals(serializedEntry)) {
        return false;
      }

      // Either no entry, expired entry, or different value - add/update and signal to log
      cache.put(cacheKey, new CacheEntry(serializedEntry, System.currentTimeMillis()));
      return true;
    }

    private boolean isExpired(CacheEntry entry) {
      return System.currentTimeMillis() - entry.timestamp > ttlMillis;
    }

    private void cleanupExpired() {
      Iterator<Map.Entry<String, CacheEntry>> it = cache.entrySet().iterator();
      long now = System.currentTimeMillis();
      while (it.hasNext()) {
        Map.Entry<String, CacheEntry> e = it.next();
        if (now - e.getValue().timestamp > ttlMillis) {
          it.remove();
        }
      }
    }

    private static class CacheEntry {
      final String value;
      final long timestamp;

      CacheEntry(String value, long timestamp) {
        this.value = value;
        this.timestamp = timestamp;
      }
    }
  }
}
