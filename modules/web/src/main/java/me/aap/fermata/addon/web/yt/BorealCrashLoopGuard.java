package me.aap.fermata.addon.web.yt;

/**
 * Notices a page that keeps killing the WebView renderer, so that recovery goes to the YouTube
 * home page instead of reopening the same page for ever.
 */
final class BorealCrashLoopGuard {
	static final int LIMIT = 3;
	static final long WINDOW_MILLIS = 120_000L;

	private final long[] crashes = new long[LIMIT];
	private int count;

	/** Records one renderer loss; true when this is the third one within the window. */
	synchronized boolean recordCrash(long nowMillis) {
		crashes[count % LIMIT] = nowMillis;
		count++;
		if (count < LIMIT) return false;
		long oldest = crashes[count % LIMIT];
		if (nowMillis - oldest > WINDOW_MILLIS) return false;
		count = 0;
		return true;
	}
}
