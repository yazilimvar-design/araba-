package me.aap.fermata.ui.fragment;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CrashOfferTest {
	@Test
	public void offersEachCrashOnce() {
		assertFalse(SettingsDiagnosticsManager.shouldOffer(0, 0));
		assertTrue(SettingsDiagnosticsManager.shouldOffer(100, 0));
		assertFalse(SettingsDiagnosticsManager.shouldOffer(100, 100));
		assertTrue(SettingsDiagnosticsManager.shouldOffer(200, 100));
	}
}
