package me.aap.fermata.media.engine;

import static me.aap.fermata.media.pref.MediaPrefs.MEDIA_ENG_EXO;
import static me.aap.fermata.media.pref.MediaPrefs.MEDIA_ENG_VLC;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class FastStartPolicyTest {
	@Test
	public void liveStreamStartsWithExoPlayer() {
		assertEquals(MEDIA_ENG_EXO, FastStartPolicy.choose(MEDIA_ENG_VLC, true, true, false, true));
	}

	@Test
	public void otherwiseThePreferredEngineStays() {
		assertEquals(MEDIA_ENG_VLC, FastStartPolicy.choose(MEDIA_ENG_VLC, false, true, false, true));
		assertEquals(MEDIA_ENG_VLC, FastStartPolicy.choose(MEDIA_ENG_VLC, true, false, false, true));
		assertEquals(MEDIA_ENG_VLC, FastStartPolicy.choose(MEDIA_ENG_VLC, true, true, true, true));
		assertEquals(MEDIA_ENG_VLC, FastStartPolicy.choose(MEDIA_ENG_VLC, true, true, false, false));
	}
}
