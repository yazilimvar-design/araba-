package me.aap.fermata.privileged;

import androidx.annotation.Nullable;

/**
 * Turns a finger on the car picture into one command for the phone. The mirrored phone screen is
 * scaled to fit the car view and centred, with black bars around it.
 */
public final class TouchGesture {
	static final long LONG_PRESS_MILLIS = 500;
	static final long MAX_MILLIS = 1500;

	private TouchGesture() {
	}

	/**
	 * @return the phone pixel under a view point, or null when it is on a black bar and clamping
	 * is off.
	 */
	@Nullable
	static int[] toPhone(float x, float y, int viewWidth, int viewHeight, int phoneWidth,
			int phoneHeight, boolean clamp) {
		if ((viewWidth <= 0) || (viewHeight <= 0) || (phoneWidth <= 0) || (phoneHeight <= 0)) {
			return null;
		}
		float scale = Math.min((float) viewWidth / phoneWidth, (float) viewHeight / phoneHeight);
		float px = (x - (viewWidth - phoneWidth * scale) / 2f) / scale;
		float py = (y - (viewHeight - phoneHeight * scale) / 2f) / scale;
		if (!clamp && ((px < 0) || (py < 0) || (px >= phoneWidth) || (py >= phoneHeight))) {
			return null;
		}
		return new int[]{(int) Math.max(0, Math.min(phoneWidth - 1, px)),
				(int) Math.max(0, Math.min(phoneHeight - 1, py))};
	}

	/** @return a tap, long press or swipe; null when the finger went down outside the picture. */
	@Nullable
	public static ShellCommand command(float downX, float downY, float upX, float upY,
			long millis, float slop, int viewWidth, int viewHeight, int phoneWidth, int phoneHeight) {
		int[] from = toPhone(downX, downY, viewWidth, viewHeight, phoneWidth, phoneHeight, false);
		if (from == null) return null;
		boolean still = Math.hypot(upX - downX, upY - downY) <= slop;
		if (still && (millis < LONG_PRESS_MILLIS)) {
			return ShellCommand.of(ShellCommand.Type.TAP, from[0], from[1]);
		}
		int[] to = still ? from :
				toPhone(upX, upY, viewWidth, viewHeight, phoneWidth, phoneHeight, true);
		long duration = Math.max(still ? LONG_PRESS_MILLIS : 50, Math.min(MAX_MILLIS, millis));
		return ShellCommand.of(ShellCommand.Type.SWIPE, from[0], from[1], to[0], to[1], duration);
	}
}
