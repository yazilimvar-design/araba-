package me.aap.fermata.drive;

/**
 * Rules of the "Harita + TV" screen: the phone map picture on one side, live TV on the other.
 * The speed lock is not changed and not narrowed: the map pane is a phone image and the TV side is
 * video, so both are covered together under the same verdict as the full mirror and the TV screen.
 */
public final class SplitScreenPolicy {
	/** Narrower screens (a phone held upright) have no room for two panes. */
	public static final int MIN_WIDTH_DP = 600;

	private SplitScreenPolicy() {
	}

	/**
	 * The tile exists only on a car screen (the map is the phone's own screen mirrored to the car;
	 * a phone or tablet cannot mirror itself), in landscape and wide enough for two panes.
	 */
	public static boolean tileVisible(boolean carScreen, boolean landscape, int widthDp) {
		return carScreen && landscape && (widthDp >= MIN_WIDTH_DP);
	}

	/** The split screen needs a live stream that was played before, so TV has a pane to fill. */
	public static boolean canStartTv(boolean hasLastItem, boolean video, boolean stream) {
		return hasLastItem && video && stream;
	}

	/** The map pane lives only next to the TV pane; without the side by side body it closes. */
	public static boolean mapPaneStays(boolean tvAndListBody) {
		return tvAndListBody;
	}
}
