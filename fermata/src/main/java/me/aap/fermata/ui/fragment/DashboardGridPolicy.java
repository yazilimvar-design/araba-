package me.aap.fermata.ui.fragment;

/**
 * Home tiles: two columns on a phone. On a car or tablet screen the row is cut into 28 parts, so
 * that it holds four large tiles or seven small ones.
 */
final class DashboardGridPolicy {
	static final int WIDE_SPANS = 28;

	private DashboardGridPolicy() {
	}

	static int gridSpans(int columns) {
		return (columns >= 4) ? WIDE_SPANS : Math.max(1, columns);
	}

	/** Shelves and the playback panel take the whole row, tiles their share of it. */
	static int itemSpan(boolean small, boolean wide, int spans) {
		if (wide) return spans;
		if (spans != WIDE_SPANS) return 1;
		return small ? WIDE_SPANS / 7 : WIDE_SPANS / 4;
	}
}
