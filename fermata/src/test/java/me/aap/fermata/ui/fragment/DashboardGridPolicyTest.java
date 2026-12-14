package me.aap.fermata.ui.fragment;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class DashboardGridPolicyTest {
	@Test
	public void phoneHasTwoColumnsOfEqualTiles() {
		int spans = DashboardGridPolicy.gridSpans(2);
		assertEquals(2, spans);
		assertEquals(1, DashboardGridPolicy.itemSpan(false, false, spans));
		assertEquals(1, DashboardGridPolicy.itemSpan(true, false, spans));
	}

	@Test
	public void wideScreenRowHoldsFourLargeOrSevenSmallTiles() {
		int spans = DashboardGridPolicy.gridSpans(4);
		assertEquals(spans, 4 * DashboardGridPolicy.itemSpan(false, false, spans));
		assertEquals(spans, 7 * DashboardGridPolicy.itemSpan(true, false, spans));
	}

	@Test
	public void shelfAndPlaybackPanelsAlwaysSpanTheFullRow() {
		for (int columns = 1; columns <= 4; columns++) {
			int spans = DashboardGridPolicy.gridSpans(columns);
			assertEquals(spans, DashboardGridPolicy.itemSpan(false, true, spans));
		}
	}
}
