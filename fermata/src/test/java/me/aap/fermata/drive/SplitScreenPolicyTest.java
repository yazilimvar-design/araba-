package me.aap.fermata.drive;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SplitScreenPolicyTest {
	@Test
	public void tileOnlyOnWideLandscapeCarScreens() {
		assertTrue(SplitScreenPolicy.tileVisible(true, true, 1280));
		assertTrue(SplitScreenPolicy.tileVisible(true, true, SplitScreenPolicy.MIN_WIDTH_DP));
		assertFalse(SplitScreenPolicy.tileVisible(true, true, SplitScreenPolicy.MIN_WIDTH_DP - 1));
		assertFalse(SplitScreenPolicy.tileVisible(true, false, 1280));
		assertFalse(SplitScreenPolicy.tileVisible(false, true, 1280));
	}

	@Test
	public void tvStartsOnlyFromAPlayedLiveVideo() {
		assertTrue(SplitScreenPolicy.canStartTv(true, true, true));
		assertFalse(SplitScreenPolicy.canStartTv(false, true, true));
		assertFalse(SplitScreenPolicy.canStartTv(true, false, true));
		assertFalse(SplitScreenPolicy.canStartTv(true, true, false));
	}

	@Test
	public void mapPaneClosesWhenTheSideBySideBodyIsGone() {
		assertTrue(SplitScreenPolicy.mapPaneStays(true));
		assertFalse(SplitScreenPolicy.mapPaneStays(false));
	}
}
