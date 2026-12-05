package me.aap.fermata.action;

import static android.view.KeyEvent.KEYCODE_MEDIA_NEXT;
import static android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS;
import static android.view.KeyEvent.KEYCODE_UNKNOWN;
import static android.view.KeyEvent.KEYCODE_VOICE_ASSIST;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class VoiceTriggerKeysTest {
	@Test
	public void capturedAndTickedKeysTrigger() {
		assertTrue(VoiceTriggerKeys.isTrigger(KEYCODE_MEDIA_NEXT, KEYCODE_MEDIA_NEXT, c -> false));
		assertTrue(VoiceTriggerKeys.isTrigger(KEYCODE_MEDIA_PREVIOUS, KEYCODE_MEDIA_NEXT,
				c -> c == KEYCODE_MEDIA_PREVIOUS));
		assertFalse(VoiceTriggerKeys.isTrigger(KEYCODE_MEDIA_PREVIOUS, KEYCODE_UNKNOWN, c -> false));
	}

	@Test
	public void unknownAndAssistantKeysNeverTrigger() {
		assertFalse(VoiceTriggerKeys.isTrigger(KEYCODE_UNKNOWN, KEYCODE_UNKNOWN, c -> true));
		assertFalse(VoiceTriggerKeys.isTrigger(KEYCODE_VOICE_ASSIST, KEYCODE_UNKNOWN, c -> true));
	}

	@Test
	public void everySelectableKeyCanAlsoBeCaptured() {
		for (int i = 0; i < VoiceTriggerKeys.count(); i++) {
			assertTrue(VoiceTriggerController.isSupportedKeyCode(VoiceTriggerKeys.code(i)));
		}
	}
}
