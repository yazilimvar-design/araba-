package me.aap.fermata.addon.web.yt;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BorealCrashLoopGuardTest {
	@Test
	public void thirdCrashWithinTheWindowIsALoop() {
		BorealCrashLoopGuard guard = new BorealCrashLoopGuard();
		assertFalse(guard.recordCrash(1_000L));
		assertFalse(guard.recordCrash(2_000L));
		assertTrue(guard.recordCrash(3_000L));
		assertFalse(guard.recordCrash(4_000L));
	}

	@Test
	public void spreadOutCrashesAreNotALoop() {
		BorealCrashLoopGuard guard = new BorealCrashLoopGuard();
		long step = BorealCrashLoopGuard.WINDOW_MILLIS;
		for (int i = 0; i < 10; i++) assertFalse(guard.recordCrash(i * step));
	}
}
