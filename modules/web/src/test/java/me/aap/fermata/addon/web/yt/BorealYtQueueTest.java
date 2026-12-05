package me.aap.fermata.addon.web.yt;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BorealYtQueueTest {
	@Test
	public void keepsOrderAcrossStorageAndRejectsDuplicatesAndBadIds() {
		BorealYtQueue q = new BorealYtQueue();
		assertTrue(q.add("aaaaaaaaaaa", "First\tvideo\nline - YouTube"));
		assertTrue(q.add("bbbbbbbbbbb", ""));
		assertFalse(q.add("aaaaaaaaaaa", "again"));
		assertFalse(q.add("bad id", "x"));
		assertFalse(q.add(null, "x"));
		BorealYtQueue copy = BorealYtQueue.decode(q.encode());
		assertEquals(2, copy.size());
		assertEquals("First video line", copy.entries().get(0).title());
		assertEquals("bbbbbbbbbbb", copy.entries().get(1).title());
		assertEquals("https://m.youtube.com/watch?v=aaaaaaaaaaa", copy.entries().get(0).url());
	}

	@Test
	public void pollSkipsTheFinishedVideo() {
		BorealYtQueue q = BorealYtQueue.decode("aaaaaaaaaaa\tA\nbbbbbbbbbbb\tB\n");
		assertEquals("bbbbbbbbbbb", q.poll("aaaaaaaaaaa").videoId());
		assertNull(q.poll("aaaaaaaaaaa"));
		assertTrue(q.isEmpty());
	}

	@Test
	public void isBoundedAndIgnoresBrokenStorage() {
		BorealYtQueue q = BorealYtQueue.decode("broken\n\t\n");
		assertTrue(q.isEmpty());
		for (int i = 0; i < BorealYtQueue.MAX_ENTRIES; i++) assertTrue(q.add("video-" + i, "t"));
		assertFalse(q.add("one-too-many", "t"));
		assertTrue(BorealYtQueue.decode(null).isEmpty());
	}
}
