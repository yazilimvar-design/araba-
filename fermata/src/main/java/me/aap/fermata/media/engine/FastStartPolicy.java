package me.aap.fermata.media.engine;

import static me.aap.fermata.media.pref.MediaPrefs.MEDIA_ENG_EXO;

/**
 * Live radio and TV start noticeably sooner with ExoPlayer. If it cannot play the stream, the
 * regular engine fallback tries VLC next.
 */
final class FastStartPolicy {
	private FastStartPolicy() {
	}

	static int choose(int preferred, boolean enabled, boolean liveStream, boolean chosenByUser,
			boolean exoCanPlay) {
		return (enabled && liveStream && !chosenByUser && exoCanPlay) ? MEDIA_ENG_EXO : preferred;
	}
}
