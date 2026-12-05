package me.aap.fermata.drive;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PhoneInputPolicyTest {
	@Test
	public void allowsOnlyAWatchedUncoveredParkedScreen() {
		assertTrue(PhoneInputPolicy.allows(true, false, true, false));
		assertFalse(PhoneInputPolicy.allows(false, false, true, false));
		assertFalse(PhoneInputPolicy.allows(true, true, true, false));
		assertFalse(PhoneInputPolicy.allows(true, false, false, false));
		assertFalse(PhoneInputPolicy.allows(true, false, true, true));
	}
}
