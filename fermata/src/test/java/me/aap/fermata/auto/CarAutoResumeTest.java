package me.aap.fermata.auto;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CarAutoResumeTest {
	@Test
	public void resumesAudioOnly() {
		assertTrue(CarAutoResume.mayResume(false, false));
		assertFalse(CarAutoResume.mayResume(true, false));
		assertFalse(CarAutoResume.mayResume(false, true));
	}
}
