package me.aap.fermata.ui.fragment;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class DashboardGridPolicyTest {
	@Test
	public void phoneHasTwoColumnsAndCarFourOfEqualTiles() {
		for (int columns : new int[]{2, 4}) {
			int spans = DashboardGridPolicy.gridSpans(columns);
			assertEquals(columns, spans);
			assertEquals(spans, columns * DashboardGridPolicy.itemSpan(false, false, spans));
		}
	}

	@Test
	public void narrowAndEditLayoutsUseWholeColumns() {
		for (int columns : new int[]{1, 2}) {
			int spans = DashboardGridPolicy.gridSpans(columns);
			assertEquals(columns, spans);
			assertEquals(1, DashboardGridPolicy.itemSpan(true, false, spans));
			assertEquals(1, DashboardGridPolicy.itemSpan(false, false, spans));
		}
	}

	@Test
	public void shelfAndPlaybackPanelsAlwaysSpanTheFullRow() {
		for (int columns = 1; columns <= 3; columns++) {
			int spans = DashboardGridPolicy.gridSpans(columns);
			assertEquals(spans, DashboardGridPolicy.itemSpan(false, true, spans));
		}
	}

	@Test
	public void everyCardFitsEvenWhenTheUserMixesLargeAndSmallCards() {
		for (int columns = 1; columns <= 3; columns++) {
			int spans = DashboardGridPolicy.gridSpans(columns);
			for (boolean featured : new boolean[]{true, false}) {
				int width = DashboardGridPolicy.itemSpan(featured, false, spans);
				assertTrue(width > 0 && width <= spans);
			}
		}
	}

	@Test
	public void splitTileTakesTwoColumnsOrTheWholeRow() {
		assertEquals(1, DashboardGridPolicy.splitSpan(1));
		assertEquals(2, DashboardGridPolicy.splitSpan(2));
		assertEquals(2, DashboardGridPolicy.splitSpan(4));
	}
}
