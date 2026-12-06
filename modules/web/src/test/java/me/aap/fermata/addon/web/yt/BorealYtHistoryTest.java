package me.aap.fermata.addon.web.yt;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BorealYtHistoryTest {
	private static final String A = "aaaaaaaaaaa", B = "bbbbbbbbbbb", C = "ccccccccccc";

	@Test
	public void previousGoesBackOneVideoAtATime() {
		BorealYtHistory h = new BorealYtHistory();
		h.visit(A);
		h.visit(B);
		h.visit(B);
		h.visit(C);
		assertTrue(h.hasPrevious(C));
		assertEquals(B, h.previous(C));
		h.visit(B);
		assertEquals(A, h.previous(B));
		h.visit(A);
		assertNull(h.previous(A));
		assertFalse(h.hasPrevious(A));
	}

	@Test
	public void ignoresBadIdsAndKeepsAtMostThirty() {
		BorealYtHistory h = new BorealYtHistory();
		h.visit(null);
		h.visit("bad id");
		assertNull(h.previous(null));
		for (int i = 0; i < 40; i++) h.visit(String.format("video%06d", i));
		int count = 0;
		String cur = "video000039";
		for (String id = h.previous(cur); id != null; id = h.previous(id)) count++;
		assertEquals(29, count);
	}
}
