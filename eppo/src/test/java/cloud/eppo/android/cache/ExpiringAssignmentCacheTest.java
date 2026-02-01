package cloud.eppo.android.cache;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import cloud.eppo.cache.AssignmentCacheEntry;
import cloud.eppo.cache.AssignmentCacheKey;
import cloud.eppo.cache.BanditCacheValue;
import cloud.eppo.cache.VariationCacheValue;
import java.util.concurrent.TimeUnit;
import org.junit.Test;

public class ExpiringAssignmentCacheTest {

  private AssignmentCacheEntry createVariationEntry(
      String subjectKey, String flagKey, String allocationKey, String variationKey) {
    return new AssignmentCacheEntry(
        new AssignmentCacheKey(subjectKey, flagKey),
        new VariationCacheValue(allocationKey, variationKey));
  }

  private AssignmentCacheEntry createBanditEntry(
      String subjectKey, String flagKey, String banditKey, String actionKey) {
    return new AssignmentCacheEntry(
        new AssignmentCacheKey(subjectKey, flagKey), new BanditCacheValue(banditKey, actionKey));
  }

  @Test
  public void testBasicPutAndHasEntry() {
    ExpiringAssignmentCache cache = new ExpiringAssignmentCache(100, 1, TimeUnit.HOURS);

    AssignmentCacheEntry entry = createVariationEntry("subject1", "flag1", "allocation1", "variation1");

    assertFalse("Cache should not have entry before put", cache.hasEntry(entry));

    cache.put(entry);

    assertTrue("Cache should have entry after put", cache.hasEntry(entry));
  }

  @Test
  public void testPutIfAbsent() {
    ExpiringAssignmentCache cache = new ExpiringAssignmentCache(100, 1, TimeUnit.HOURS);

    AssignmentCacheEntry entry = createVariationEntry("subject1", "flag1", "allocation1", "variation1");

    // First put should return true (entry was absent)
    assertTrue("First putIfAbsent should return true", cache.putIfAbsent(entry));

    // Second put with same entry should return false (entry already exists)
    assertFalse("Second putIfAbsent should return false", cache.putIfAbsent(entry));
  }

  @Test
  public void testExpiration() throws InterruptedException {
    // Create a cache with 100ms TTL for testing
    ExpiringAssignmentCache cache = new ExpiringAssignmentCache(100, 100, TimeUnit.MILLISECONDS);

    AssignmentCacheEntry entry = createVariationEntry("subject1", "flag1", "allocation1", "variation1");

    cache.put(entry);
    assertTrue("Cache should have entry immediately after put", cache.hasEntry(entry));

    // Wait for expiration
    Thread.sleep(150);

    assertFalse("Cache should not have entry after expiration", cache.hasEntry(entry));
  }

  @Test
  public void testPutIfAbsentAfterExpiration() throws InterruptedException {
    // Create a cache with 100ms TTL for testing
    ExpiringAssignmentCache cache = new ExpiringAssignmentCache(100, 100, TimeUnit.MILLISECONDS);

    AssignmentCacheEntry entry = createVariationEntry("subject1", "flag1", "allocation1", "variation1");

    // First put
    assertTrue("First putIfAbsent should return true", cache.putIfAbsent(entry));
    assertFalse("Second putIfAbsent should return false", cache.putIfAbsent(entry));

    // Wait for expiration
    Thread.sleep(150);

    // After expiration, putIfAbsent should return true again
    assertTrue("putIfAbsent after expiration should return true", cache.putIfAbsent(entry));
  }

  @Test
  public void testLRUEviction() {
    // Create a cache with max size of 2
    ExpiringAssignmentCache cache = new ExpiringAssignmentCache(2, 1, TimeUnit.HOURS);

    AssignmentCacheEntry entry1 = createVariationEntry("subject1", "flag1", "allocation1", "variation1");
    AssignmentCacheEntry entry2 = createVariationEntry("subject2", "flag2", "allocation2", "variation2");
    AssignmentCacheEntry entry3 = createVariationEntry("subject3", "flag3", "allocation3", "variation3");

    cache.put(entry1);
    cache.put(entry2);

    assertTrue("Cache should have entry1", cache.hasEntry(entry1));
    assertTrue("Cache should have entry2", cache.hasEntry(entry2));

    // Adding a third entry should evict the least recently used (entry1)
    cache.put(entry3);

    assertFalse("Entry1 should be evicted", cache.hasEntry(entry1));
    assertTrue("Entry2 should still be present", cache.hasEntry(entry2));
    assertTrue("Entry3 should be present", cache.hasEntry(entry3));
  }

  @Test
  public void testBanditCacheEntry() {
    ExpiringAssignmentCache cache = new ExpiringAssignmentCache(100, 1, TimeUnit.HOURS);

    AssignmentCacheEntry entry = createBanditEntry("subject1", "flag1", "bandit1", "action1");

    assertFalse("Cache should not have bandit entry before put", cache.hasEntry(entry));

    cache.put(entry);

    assertTrue("Cache should have bandit entry after put", cache.hasEntry(entry));
  }

  @Test
  public void testDifferentValuesForSameKey() {
    ExpiringAssignmentCache cache = new ExpiringAssignmentCache(100, 1, TimeUnit.HOURS);

    AssignmentCacheEntry entry1 = createVariationEntry("subject1", "flag1", "allocation1", "variation1");
    AssignmentCacheEntry entry2 = createVariationEntry("subject1", "flag1", "allocation1", "variation2");

    cache.put(entry1);
    assertTrue("Cache should have entry1", cache.hasEntry(entry1));
    assertFalse("Cache should not have entry2 (different value)", cache.hasEntry(entry2));

    // Putting entry2 should succeed as it has a different value
    assertTrue("putIfAbsent for entry2 should return true", cache.putIfAbsent(entry2));

    // Now entry2 should be present, and entry1 should not (same key, different value)
    assertTrue("Cache should have entry2", cache.hasEntry(entry2));
    assertFalse("Cache should not have entry1 (replaced)", cache.hasEntry(entry1));
  }

  @Test
  public void testBanditActionChange() {
    ExpiringAssignmentCache cache = new ExpiringAssignmentCache(100, 1, TimeUnit.HOURS);

    AssignmentCacheEntry entry1 = createBanditEntry("subject1", "flag1", "bandit1", "action1");
    AssignmentCacheEntry entry2 = createBanditEntry("subject1", "flag1", "bandit1", "action2");

    cache.put(entry1);
    assertTrue("Cache should have entry1", cache.hasEntry(entry1));

    // Different action should be considered a new entry
    assertTrue("putIfAbsent for different action should return true", cache.putIfAbsent(entry2));
    assertTrue("Cache should have entry2", cache.hasEntry(entry2));
    assertFalse("Cache should not have entry1 (replaced by entry2)", cache.hasEntry(entry1));
  }
}
