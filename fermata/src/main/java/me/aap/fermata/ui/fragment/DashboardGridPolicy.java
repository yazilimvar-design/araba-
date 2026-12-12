package me.aap.fermata.ui.fragment;

/** Big home tiles: two columns on a phone, four on a car or tablet screen. */
final class DashboardGridPolicy {
	private DashboardGridPolicy() {
	}

	static int gridSpans(int columns) {
		return Math.max(1, columns);
	}

	/** The map + TV tile is two columns wide (the whole row if there are fewer). */
	static int splitSpan(int spans) {
		return Math.min(2, Math.max(1, spans));
	}

	/** Tiles take one column; shelves and the playback panel take the whole row. */
	static int itemSpan(boolean featured, boolean wide, int spans) {
		return wide ? spans : 1;
	}
}
