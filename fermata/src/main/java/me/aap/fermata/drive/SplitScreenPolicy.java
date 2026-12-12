package me.aap.fermata.drive;

/**
 * Rules of the "Harita + TV" screen: the phone map picture on one side, live TV on the other.
 * The speed lock is not changed here: the TV picture is covered exactly as on the TV screen, the
 * map side stays visible because navigation is allowed.
 */
public final class SplitScreenPolicy {
	/** Narrower screens (a phone held upright) have no room for two panes. */
	public static final int MIN_WIDTH_DP = 600;

	private SplitScreenPolicy() {
	}

	/** Which part of the car screen the speed cover hides. */
	public enum CoverScope { NONE, FULL, TV_ONLY }

	/**
	 * The tile exists only on a car screen (the map is the phone's own screen mirrored to the car;
	 * a phone or tablet cannot mirror itself), in landscape and wide enough for two panes.
	 */
	public static boolean tileVisible(boolean carScreen, boolean landscape, int widthDp) {
		return carScreen && landscape && (widthDp >= MIN_WIDTH_DP);
	}

	/**
	 * @param blocked the speed lock hides pictures right now (and one is on screen)
	 * @param phoneImageShown the full screen phone mirror is up (it always has the full cover)
	 * @param splitMapShown the map pane of the split screen is up
	 * @param tvPictureShown the video side of the body is showing (side by side or full)
	 */
	public static CoverScope coverScope(boolean blocked, boolean phoneImageShown,
			boolean splitMapShown, boolean tvPictureShown) {
		if (!blocked) return CoverScope.NONE;
		if (!phoneImageShown && splitMapShown && tvPictureShown) return CoverScope.TV_ONLY;
		return CoverScope.FULL;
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
