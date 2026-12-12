package me.aap.fermata.drive;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import me.aap.fermata.drive.SplitScreenPolicy.CoverScope;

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
	public void nothingIsCoveredWhileTheLockAllows() {
		for (boolean phone : new boolean[]{false, true}) {
			for (boolean split : new boolean[]{false, true}) {
				for (boolean tv : new boolean[]{false, true}) {
					assertEquals(CoverScope.NONE, SplitScreenPolicy.coverScope(false, phone, split, tv));
				}
			}
		}
	}

	@Test
	public void blockedSplitScreenCoversOnlyTheTvSide() {
		assertEquals(CoverScope.TV_ONLY, SplitScreenPolicy.coverScope(true, false, true, true));
	}

	@Test
	public void everyOtherBlockedPictureKeepsTheFullCover() {
		assertEquals(CoverScope.FULL, SplitScreenPolicy.coverScope(true, false, false, true));
		assertEquals(CoverScope.FULL, SplitScreenPolicy.coverScope(true, true, false, false));
		// A full screen phone image next to a leftover map pane is still fully covered.
		assertEquals(CoverScope.FULL, SplitScreenPolicy.coverScope(true, true, true, true));
		// A map pane without a TV picture beside it never narrows the cover.
		assertEquals(CoverScope.FULL, SplitScreenPolicy.coverScope(true, false, true, false));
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
