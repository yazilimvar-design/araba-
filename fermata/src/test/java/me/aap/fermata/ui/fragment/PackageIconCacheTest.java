package me.aap.fermata.ui.fragment;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class PackageIconCacheTest {
	private final List<Runnable> backgroundQueue = new ArrayList<>();
	private final List<Runnable> mainQueue = new ArrayList<>();
	private final Executor background = backgroundQueue::add;
	private final Executor main = mainQueue::add;
	private final AtomicLong now = new AtomicLong(1000);
	private final AtomicInteger lookups = new AtomicInteger();
	private final Map<String, String> installed = new HashMap<>();

	private PackageIconCache<String> cache() {
		return new PackageIconCache<>(name -> {
			lookups.incrementAndGet();
			if (name.equals("boom")) throw new IllegalStateException("broken app");
			return installed.get(name);
		}, background, main, now::get);
	}

	private void drain() {
		while (!backgroundQueue.isEmpty() || !mainQueue.isEmpty()) {
			List<Runnable> b = new ArrayList<>(backgroundQueue);
			backgroundQueue.clear();
			b.forEach(Runnable::run);
			List<Runnable> m = new ArrayList<>(mainQueue);
			mainQueue.clear();
			m.forEach(Runnable::run);
		}
	}

	@Test
	public void installedAppIsLoadedOffTheCallerAndCached() {
		installed.put("com.netflix.mediaclient", "netflix-icon");
		PackageIconCache<String> c = cache();
		List<String> got = new ArrayList<>();
		c.load("com.netflix.mediaclient", got::add);
		assertEquals(0, lookups.get());
		assertEquals(0, got.size());
		drain();
		assertEquals(List.of("netflix-icon"), got);
		assertEquals("netflix-icon", c.cached("com.netflix.mediaclient"));
		c.load("com.netflix.mediaclient", got::add);
		drain();
		assertEquals(1, lookups.get());
		assertEquals(2, got.size());
	}

	@Test
	public void missingAppGivesNullAndIsNotAskedAgainRightAway() {
		PackageIconCache<String> c = cache();
		List<String> got = new ArrayList<>();
		c.load("com.spotify.music", got::add);
		drain();
		assertNull(got.get(0));
		c.load("com.spotify.music", got::add);
		drain();
		assertEquals(1, lookups.get());
		now.addAndGet(PackageIconCache.MISSING_TTL_MILLIS + 1);
		installed.put("com.spotify.music", "spotify-icon");
		c.load("com.spotify.music", got::add);
		drain();
		assertEquals("spotify-icon", got.get(2));
	}

	@Test
	public void failingLookupNeverThrows() {
		PackageIconCache<String> c = cache();
		List<String> got = new ArrayList<>();
		c.load("boom", got::add);
		drain();
		assertEquals(1, got.size());
		assertNull(got.get(0));
	}

	@Test
	public void concurrentRequestsShareOneLookup() {
		installed.put("a", "icon");
		PackageIconCache<String> c = cache();
		List<String> got = new ArrayList<>();
		c.load("a", got::add);
		c.load("a", got::add);
		drain();
		assertEquals(1, lookups.get());
		assertEquals(List.of("icon", "icon"), got);
	}
}
